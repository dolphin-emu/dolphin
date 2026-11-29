// Copyright 2011 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include <atomic>
#include <mutex>
#include <stop_token>
#include <thread>

#include "Common/CommonTypes.h"
#include "Core/DSP/DSPCore.h"
#include "Core/DSPEmulator.h"

class PointerWrap;

namespace DSP::LLE
{
class DSPLLE : public DSPEmulator
{
public:
  DSPLLE();
  ~DSPLLE() override;

  bool Initialize(bool wii, bool dsp_thread) override;
  void Shutdown() override;
  bool IsLLE() const override { return true; }
  void DoState(PointerWrap& p) override;
  void PauseAndLock() override;
  void UnpauseAndUnlock() override;

  void DSP_WriteMailBoxHigh(bool cpu_mailbox, u16 value) override;
  void DSP_WriteMailBoxLow(bool cpu_mailbox, u16 value) override;
  u16 DSP_ReadMailBoxHigh(bool cpu_mailbox) override;
  u16 DSP_ReadMailBoxLow(bool cpu_mailbox) override;
  u16 DSP_ReadControlRegister() override;
  u16 DSP_WriteControlRegister(u16 value) override;
  void DSP_Update(int cycles) override;
  u32 DSP_UpdateRate() override;

private:
  void DSPThread(std::stop_token stoken);
  bool IsDSPOnThread() const { return m_dsp_thread.joinable(); }

  // Waits until the thread has finished previously scheduled cycles.
  void WaitForThread();
  void WaitForThreadAndScheduleCycles(int cycles);

  DSPCore m_dsp_core;

  // Used by PauseAndLock.
  std::mutex m_dsp_thread_mutex;

  std::atomic<u32> m_cycle_count{};

  bool m_request_disable_thread = false;

  std::jthread m_dsp_thread;
};
}  // namespace DSP::LLE
