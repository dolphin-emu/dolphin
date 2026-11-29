// Copyright 2008 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "Core/HW/DSPLLE/DSPLLE.h"

#include <functional>
#include <mutex>
#include <string>
#include <thread>

#include "Common/ChunkFile.h"
#include "Common/CommonPaths.h"
#include "Common/CommonTypes.h"
#include "Common/FileUtil.h"
#include "Common/Logging/Log.h"
#include "Common/Thread.h"
#include "Core/Config/MainSettings.h"
#include "Core/Core.h"
#include "Core/DSP/DSPAccelerator.h"
#include "Core/DSP/DSPCaptureLogger.h"
#include "Core/DSP/DSPCore.h"
#include "Core/DSP/DSPHost.h"
#include "Core/DSP/DSPTables.h"
#include "Core/DSP/Interpreter/DSPInterpreter.h"
#include "Core/DSP/Jit/DSPEmitterBase.h"
#include "Core/HW/Memmap.h"

namespace DSP::LLE
{
DSPLLE::DSPLLE() = default;

DSPLLE::~DSPLLE()
{
  Shutdown();
}

void DSPLLE::DoState(PointerWrap& p)
{
  bool is_hle = false;
  p.Do(is_hle);
  if (is_hle && p.IsReadMode())
  {
    Core::DisplayMessage("State is incompatible with current DSP engine. Aborting load state.",
                         3000);
    p.SetVerifyMode();
    return;
  }
  m_dsp_core.DoState(p);
  p.Do(m_cycle_count);
}

// Regular thread
void DSPLLE::DSPThread(std::stop_token stoken)
{
  Common::SetCurrentThreadName("DSP thread");

  // Our loop solely waits on the atomic to become non-zero.
  // We set the high bit to give it a kick on shutdown.
  static constexpr u32 SHUTDOWN_BIT{1u << 31};
  std::stop_callback cb{stoken, [this] {
                          m_cycle_count.fetch_or(SHUTDOWN_BIT, std::memory_order_relaxed);
                          m_cycle_count.notify_all();
                        }};
  while (true)
  {
    m_cycle_count.wait(0, std::memory_order_relaxed);
    const u32 cycles = m_cycle_count.load(std::memory_order_acquire) & ~SHUTDOWN_BIT;

    if (cycles == 0)
    {  // If we get here, the shutdown bit has been set and we've already finished our cycles.
      m_cycle_count.fetch_and(~SHUTDOWN_BIT, std::memory_order_relaxed);
      m_cycle_count.notify_all();
      break;
    }

    std::lock_guard l{m_dsp_thread_mutex};

    if (m_dsp_core.IsJITCreated())
    {
      m_dsp_core.RunCycles(static_cast<int>(cycles));
    }
    else
    {
      m_dsp_core.GetInterpreter().RunCyclesThread(static_cast<int>(cycles));
    }

    m_cycle_count.fetch_sub(cycles, std::memory_order_release);
    m_cycle_count.notify_all();
  }
}

void DSPLLE::WaitForThread()
{
  // Wait for the atomic cycle count to be zero.
  while (u32 cycle_count = m_cycle_count.load(std::memory_order_acquire))
    m_cycle_count.wait(cycle_count, std::memory_order_relaxed);
}

void DSPLLE::WaitForThreadAndScheduleCycles(int cycles)
{
  // Assign a new cycle count after our worker has set it back to zero.
  u32 expected = 0;
  while (!m_cycle_count.compare_exchange_weak(expected, cycles, std::memory_order_acq_rel,
                                              std::memory_order_relaxed))
  {
    if (expected == 0)
      continue;

    m_cycle_count.wait(expected, std::memory_order_relaxed);
    expected = 0;
  }

  m_cycle_count.notify_all();
}

static bool LoadDSPRom(u16* rom, const std::string& filename, u32 size_in_bytes)
{
  std::string bytes;
  if (!File::ReadFileToString(filename, bytes))
    return false;

  if (bytes.size() != size_in_bytes)
  {
    ERROR_LOG_FMT(DSPLLE, "{} has a wrong size ({}, expected {})", filename, bytes.size(),
                  size_in_bytes);
    return false;
  }

  const u16* words = reinterpret_cast<const u16*>(bytes.c_str());
  for (u32 i = 0; i < size_in_bytes / 2; ++i)
    rom[i] = Common::swap16(words[i]);

  return true;
}

static bool FillDSPInitOptions(DSPInitOptions* opts)
{
  std::string irom_file = File::GetUserPath(D_GCUSER_IDX) + DSP_IROM;
  std::string coef_file = File::GetUserPath(D_GCUSER_IDX) + DSP_COEF;

  if (!File::Exists(irom_file))
    irom_file = File::GetSysDirectory() + GC_SYS_DIR DIR_SEP DSP_IROM;
  if (!File::Exists(coef_file))
    coef_file = File::GetSysDirectory() + GC_SYS_DIR DIR_SEP DSP_COEF;

  if (!LoadDSPRom(opts->irom_contents.data(), irom_file, DSP_IROM_BYTE_SIZE))
    return false;
  if (!LoadDSPRom(opts->coef_contents.data(), coef_file, DSP_COEF_BYTE_SIZE))
    return false;

  opts->core_type = DSPInitOptions::CoreType::Interpreter;
#ifdef _M_X86_64
  if (Config::Get(Config::MAIN_DSP_JIT))
    opts->core_type = DSPInitOptions::CoreType::JIT64;
#endif

  if (Config::Get(Config::MAIN_DSP_CAPTURE_LOG))
  {
    const std::string pcap_path = File::GetUserPath(D_DUMPDSP_IDX) + "dsp.pcap";
    opts->capture_logger = new PCAPDSPCaptureLogger(pcap_path);
  }

  return true;
}

bool DSPLLE::Initialize(bool wii, bool dsp_thread)
{
  m_request_disable_thread = false;

  DSPInitOptions opts;
  if (!FillDSPInitOptions(&opts))
    return false;
  if (!m_dsp_core.Initialize(opts))
    return false;

  // needs to be after DSPCore_Init for the dspjit ptr
  if (Core::WantsDeterminism() || !m_dsp_core.IsJITCreated())
    dsp_thread = false;

  m_wii = wii;

  m_dsp_core.Reset();

  InitInstructionTable();

  if (dsp_thread)
  {
    m_dsp_thread = std::jthread(std::bind_front(&DSPLLE::DSPThread, this));
  }

  return true;
}

void DSPLLE::Shutdown()
{
  m_dsp_thread = {};
  m_dsp_core.Shutdown();
}

u16 DSPLLE::DSP_WriteControlRegister(u16 value)
{
  m_dsp_core.GetInterpreter().WriteControlRegister(value);

  if ((value & CR_EXTERNAL_INT) != 0)
  {
    if (IsDSPOnThread())
    {
      // External interrupt pending: this is the zelda ucode.
      // Disable the DSP thread because there is no performance gain.
      m_request_disable_thread = true;

      m_dsp_core.SetExternalInterrupt(true);
    }
    else
    {
      m_dsp_core.CheckExternalInterrupt();
      m_dsp_core.CheckExceptions();
    }
  }

  return DSP_ReadControlRegister();
}

u16 DSPLLE::DSP_ReadControlRegister()
{
  return m_dsp_core.GetInterpreter().ReadControlRegister();
}

u16 DSPLLE::DSP_ReadMailBoxHigh(bool cpu_mailbox)
{
  return m_dsp_core.ReadMailboxHigh(cpu_mailbox ? Mailbox::CPU : Mailbox::DSP);
}

u16 DSPLLE::DSP_ReadMailBoxLow(bool cpu_mailbox)
{
  return m_dsp_core.ReadMailboxLow(cpu_mailbox ? Mailbox::CPU : Mailbox::DSP);
}

void DSPLLE::DSP_WriteMailBoxHigh(bool cpu_mailbox, u16 value)
{
  if (cpu_mailbox)
  {
    if ((m_dsp_core.PeekMailbox(Mailbox::CPU) & 0x80000000) != 0)
    {
      // the DSP didn't read the previous value
      WARN_LOG_FMT(DSPLLE, "Mailbox isn't empty ... strange");
    }

    m_dsp_core.WriteMailboxHigh(Mailbox::CPU, value);
  }
  else
  {
    ERROR_LOG_FMT(DSPLLE, "CPU can't write to DSP mailbox");
  }
}

void DSPLLE::DSP_WriteMailBoxLow(bool cpu_mailbox, u16 value)
{
  if (cpu_mailbox)
  {
    m_dsp_core.WriteMailboxLow(Mailbox::CPU, value);
  }
  else
  {
    ERROR_LOG_FMT(DSPLLE, "CPU can't write to DSP mailbox");
  }
}

void DSPLLE::DSP_Update(int cycles)
{
  const int dsp_cycles = cycles / 6;

  if (dsp_cycles <= 0)
    return;

  if (IsDSPOnThread())
  {
    if (m_request_disable_thread || Core::WantsDeterminism())
    {
      m_dsp_thread = {};
      m_request_disable_thread = false;
      Config::SetBaseOrCurrent(Config::MAIN_DSP_THREAD, false);
    }
  }

  // If we're not on a thread, run cycles here.
  if (!IsDSPOnThread())
  {
    // ~1/6th as many cycles as the period PPC-side.
    m_dsp_core.RunCycles(dsp_cycles);
  }
  else
  {
    WaitForThreadAndScheduleCycles(dsp_cycles);
  }
}

u32 DSPLLE::DSP_UpdateRate()
{
  return 12600;  // TO BE TWEAKED
}

void DSPLLE::PauseAndLock()
{
  m_dsp_thread_mutex.lock();
}

void DSPLLE::UnpauseAndUnlock()
{
  m_dsp_thread_mutex.unlock();
}
}  // namespace DSP::LLE
