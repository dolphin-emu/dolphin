// Copyright 2008 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "Core/PowerPC/Interpreter/Interpreter.h"

#include <type_traits>

#include "Common/Assert.h"
#include "Common/CommonTypes.h"
#include "Common/Logging/Log.h"
#include "Common/MsgHandler.h"
#include "Common/Swap.h"
#include "Common/TypeUtils.h"

#include "Core/Config/MainSettings.h"
#include "Core/PowerPC/Interpreter/ExceptionUtils.h"
#include "Core/PowerPC/Interpreter/Interpreter_FPUtils.h"
#include "Core/PowerPC/JitInterface.h"
#include "Core/PowerPC/MMU.h"
#include "Core/PowerPC/PowerPC.h"
#include "Core/System.h"

template <Interpreter::AddressMode mode>
u32 Interpreter::Helper_Get_EA(const PowerPC::PowerPCState& ppc_state, UGeckoInstruction inst)
{
  if constexpr (mode == AddressMode::D)
    return inst.RA ? (ppc_state.gpr[inst.RA] + u32(inst.SIMM_16)) : u32(inst.SIMM_16);
  else if constexpr (mode == AddressMode::U)
    return ppc_state.gpr[inst.RA] + u32(inst.SIMM_16);
  else if constexpr (mode == AddressMode::X)
    return inst.RA ? (ppc_state.gpr[inst.RA] + ppc_state.gpr[inst.RB]) : ppc_state.gpr[inst.RB];
  else
    return ppc_state.gpr[inst.RA] + ppc_state.gpr[inst.RB];
}

void Interpreter::lbz(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u8, AddressMode::D>(interpreter, inst);
}

void Interpreter::lbzu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u8, AddressMode::U>(interpreter, inst);
}

void Interpreter::lfd(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadDouble<AddressMode::D>(interpreter, inst);
}

void Interpreter::lfdu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadDouble<AddressMode::U>(interpreter, inst);
}

void Interpreter::lfdux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadDouble<AddressMode::UX>(interpreter, inst);
}

void Interpreter::lfdx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadDouble<AddressMode::X>(interpreter, inst);
}

void Interpreter::lfs(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadSingle<AddressMode::D>(interpreter, inst);
}

void Interpreter::lfsu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadSingle<AddressMode::U>(interpreter, inst);
}

void Interpreter::lfsux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadSingle<AddressMode::UX>(interpreter, inst);
}

void Interpreter::lfsx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadSingle<AddressMode::X>(interpreter, inst);
}

void Interpreter::lha(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<s16, AddressMode::D>(interpreter, inst);
}

void Interpreter::lhau(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<s16, AddressMode::U>(interpreter, inst);
}

void Interpreter::lhz(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u16, AddressMode::D>(interpreter, inst);
}

void Interpreter::lhzu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u16, AddressMode::U>(interpreter, inst);
}

// FIXME: lmw should do a total rollback if a DSI occurs
void Interpreter::lmw(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  u32 address = Helper_Get_EA<AddressMode::D>(ppc_state, inst);

  if ((address & 0b11) != 0 || ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, address);
    return;
  }

  for (u32 i = inst.RD; i <= 31; i++, address += 4)
  {
    const u32 temp_reg = interpreter.m_mmu.Read<u32>(address);

    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
    {
      PanicAlertFmt("DSI exception in lmw");
      NOTICE_LOG_FMT(POWERPC, "DSI exception in lmw");
      return;
    }
    else
    {
      ppc_state.gpr[i] = temp_reg;
    }
  }
}

// FIXME: stmw should do a total rollback if a DSI occurs
void Interpreter::stmw(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  u32 address = Helper_Get_EA<AddressMode::D>(ppc_state, inst);

  if ((address & 0b11) != 0 || ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, address);
    return;
  }

  for (u32 i = inst.RS; i <= 31; i++, address += 4)
  {
    interpreter.m_mmu.Write<u32>(ppc_state.gpr[i], address);
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
    {
      PanicAlertFmt("DSI exception in stmw");
      NOTICE_LOG_FMT(POWERPC, "DSI exception in stmw");
      return;
    }
  }
}

void Interpreter::lwz(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u32, AddressMode::D>(interpreter, inst);
}

void Interpreter::lwzu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u32, AddressMode::U>(interpreter, inst);
}

void Interpreter::stb(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u8, AddressMode::D>(interpreter, inst);
}

void Interpreter::stbu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u8, AddressMode::U>(interpreter, inst);
}

void Interpreter::stfd(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreDouble<AddressMode::D>(interpreter, inst);
}

void Interpreter::stfdu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreDouble<AddressMode::U>(interpreter, inst);
}

void Interpreter::stfs(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreSingle<AddressMode::D>(interpreter, inst);
}

void Interpreter::stfsu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreSingle<AddressMode::U>(interpreter, inst);
}

void Interpreter::sth(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u16, AddressMode::D>(interpreter, inst);
}

void Interpreter::sthu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u16, AddressMode::U>(interpreter, inst);
}

void Interpreter::stw(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u32, AddressMode::D>(interpreter, inst);
}

void Interpreter::stwu(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u32, AddressMode::U>(interpreter, inst);
}

void Interpreter::dcba(Interpreter& interpreter, UGeckoInstruction inst)
{
  ASSERT_MSG(POWERPC, 0, "dcba - Not implemented - not a Gekko instruction");
}

void Interpreter::dcbf(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);
  if (!ppc_state.m_enable_dcache)
  {
    // Some games do not use `icbi` properly, and the JIT does not emulate the ICache accurately.
    // Therefore, we use this instruction as an heuristic for invalidating the block cache. This is
    // known to solve a crash after loading an area in games developed by Artificial Mind and
    // Movement (Monster House, Scooby-Doo! Mystery Mayhem, Scooby-Doo! Unmasked).
    // Note that this could cause unnecessary invalidation that would result in lengthy stutters. In
    // the past `dcbi` and `dcbst` invalidated the block cache as well, and games like NBA Live
    // 2005/06 or Harry Potter and the Prisoner of Azkaban are known to have suffered because of
    // that (some games like The Last Story were fixed by making `dcbst` do nothing if it was
    // preceded by `dcbt`/`dcbtst`).
    // No games are known to be negatively affected with just `dcbf`, but if some were found, then
    // this behavior would probably need to become an option.

    interpreter.m_system.GetJitInterface().InvalidateICacheLine(address);
    return;
  }

  interpreter.m_mmu.FlushDCacheLine(address);
}

void Interpreter::dcbi(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  if (ppc_state.msr.PR)
  {
    GenerateProgramException(ppc_state, ProgramExceptionCause::PrivilegedInstruction);
    return;
  }

  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);
  interpreter.m_mmu.InvalidateDCacheLine(address);
}

void Interpreter::dcbst(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);
  interpreter.m_mmu.StoreDCacheLine(address);
}

// These instructions hint that it might be optimal to prefetch the specified cache line into the
// data cache. But the CPU is never guaranteed to do this fetch, and in practice it's not more
// performant to emulate it.

void Interpreter::dcbt(Interpreter& interpreter, UGeckoInstruction inst)
{
}

void Interpreter::dcbtst(Interpreter& interpreter, UGeckoInstruction inst)
{
}

void Interpreter::dcbz(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 dcbz_addr = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if (!HID0(ppc_state).DCE)
  {
    GenerateAlignmentException(ppc_state, dcbz_addr);
    return;
  }

  if (!ppc_state.m_enable_dcache)
  {
    // Hack to stop dcbz/dcbi over low MEM1 trashing memory. This is not needed if data cache
    // emulation is enabled.
    if ((dcbz_addr < 0x80008000) && (dcbz_addr >= 0x80000000) &&
        Config::Get(Config::MAIN_LOW_DCBZ_HACK))
    {
      return;
    }
  }

  interpreter.m_mmu.ClearDCacheLine(dcbz_addr & (~31));
}

void Interpreter::dcbz_l(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  if (!HID2(ppc_state).LCE)
  {
    GenerateProgramException(ppc_state, ProgramExceptionCause::IllegalInstruction);
    return;
  }

  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if (!HID0(ppc_state).DCE)
  {
    GenerateAlignmentException(ppc_state, address);
    return;
  }

  interpreter.m_mmu.ClearDCacheLine(address & (~31));
}

// eciwx/ecowx technically should access the specified device
// We just do it instantly from ppc...and hey, it works! :D
void Interpreter::eciwx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 EA = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if ((ppc_state.spr[SPR_EAR] & 0x80000000) == 0)
  {
    GenerateDSIException(ppc_state, EA);
    return;
  }

  if ((EA & 0b11) != 0)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  ppc_state.gpr[inst.RD] = interpreter.m_mmu.Read<u32>(EA);
}

void Interpreter::ecowx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 EA = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if ((ppc_state.spr[SPR_EAR] & 0x80000000) == 0)
  {
    GenerateDSIException(ppc_state, EA);
    return;
  }

  if ((EA & 0b11) != 0)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  interpreter.m_mmu.Write<u32>(ppc_state.gpr[inst.RS], EA);
}

void Interpreter::eieio(Interpreter& interpreter, UGeckoInstruction inst)
{
  // Basically ensures that loads/stores before this instruction
  // have completed (in order) before executing the next op.
  // Prevents real ppc from "smartly" reordering loads/stores
  // But (at least in interpreter) we do everything realtime anyways.
}

void Interpreter::icbi(Interpreter& interpreter, UGeckoInstruction inst)
{
  // TODO: Raise DSI if translation fails (except for direct-store segments).
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);
  auto& memory = interpreter.m_system.GetMemory();
  auto& jit_interface = interpreter.m_system.GetJitInterface();
  ppc_state.iCache.Invalidate(memory, jit_interface, address);
}

void Interpreter::lbzux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u8, AddressMode::UX>(interpreter, inst);
}

void Interpreter::lbzx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u8, AddressMode::X>(interpreter, inst);
}

void Interpreter::lhaux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<s16, AddressMode::UX>(interpreter, inst);
}

void Interpreter::lhax(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<s16, AddressMode::X>(interpreter, inst);
}

void Interpreter::lhbrx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  Helper_Load<u16, AddressMode::X, false>(
      interpreter, inst, [&](u16 value) { ppc_state.gpr[inst.RD] = Common::swap16(value); });
}

void Interpreter::lhzux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u16, AddressMode::UX>(interpreter, inst);
}

void Interpreter::lhzx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u16, AddressMode::X>(interpreter, inst);
}

// FIXME: Should rollback if a DSI occurs
void Interpreter::lswx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  u32 EA = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if (ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  // Confirmed by hardware test that the zero case doesn't zero gpr[r]
  for (u32 n = 0; n < static_cast<u8>(ppc_state.xer_stringctrl); n++)
  {
    const u32 reg = (inst.RD + (n >> 2)) & 0x1f;
    const u32 offset = (n & 3) << 3;

    if ((n & 0b11) == 0)
      ppc_state.gpr[reg] = 0;

    const u32 temp_value = interpreter.m_mmu.Read<u8>(EA) << (24 - offset);
    // Not64 (Homebrew N64 Emulator for Wii) triggers the following case.
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
    {
      NOTICE_LOG_FMT(POWERPC, "DSI exception in lswx");
      return;
    }
    ppc_state.gpr[reg] |= temp_value;

    EA++;
  }
}

void Interpreter::lwbrx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  Helper_Load<u32, AddressMode::X, false>(
      interpreter, inst, [&](u32 value) { ppc_state.gpr[inst.RD] = Common::swap32(value); });
}

void Interpreter::lwzux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u32, AddressMode::UX>(interpreter, inst);
}

void Interpreter::lwzx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_LoadGPR<u32, AddressMode::X>(interpreter, inst);
}

void Interpreter::stbux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u8, AddressMode::UX>(interpreter, inst);
}

void Interpreter::stbx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u8, AddressMode::X>(interpreter, inst);
}

void Interpreter::stfdux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreDouble<AddressMode::UX>(interpreter, inst);
}

void Interpreter::stfdx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreDouble<AddressMode::X>(interpreter, inst);
}

// Stores Floating points into Integers indeXed
void Interpreter::stfiwx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_Store<u32, AddressMode::X, true>(interpreter, inst,
                                          interpreter.m_ppc_state.ps[inst.FS].PS0AsU32());
}

void Interpreter::stfsux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreSingle<AddressMode::UX>(interpreter, inst);
}

void Interpreter::stfsx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreSingle<AddressMode::X>(interpreter, inst);
}

void Interpreter::sthbrx(Interpreter& interpreter, UGeckoInstruction inst)
{
  const u32 value = interpreter.m_ppc_state.gpr[inst.RS];
  Helper_Store<u16, AddressMode::X, false>(interpreter, inst,
                                           (value & 0xFFFF0000) | Common::swap16(u16(value)));
}

void Interpreter::sthux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u16, AddressMode::UX>(interpreter, inst);
}

void Interpreter::sthx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u16, AddressMode::X>(interpreter, inst);
}

// lswi - bizarro string instruction
// FIXME: Should rollback if a DSI occurs
void Interpreter::lswi(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  u32 EA = 0;
  if (inst.RA != 0)
    EA = ppc_state.gpr[inst.RA];

  if (ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  u32 n = 32;
  if (inst.NB != 0)
    n = inst.NB;

  u32 r = u32{inst.RD} - 1;
  u32 i = 0;
  while (n > 0)
  {
    if (i == 0)
    {
      r++;
      r &= 31;
      ppc_state.gpr[r] = 0;
    }

    const u32 temp_value = interpreter.m_mmu.Read<u8>(EA) << (24 - i);
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
    {
      PanicAlertFmt("DSI exception in lsw.");
      return;
    }

    ppc_state.gpr[r] |= temp_value;

    i += 8;
    if (i == 32)
      i = 0;
    EA++;
    n--;
  }
}

void Interpreter::stswi(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  u32 EA = 0;
  if (inst.RA != 0)
    EA = ppc_state.gpr[inst.RA];

  if (ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  Helper_StoreString(interpreter, EA, inst.NB == 0 ? 32 : inst.NB, inst.RS);
}

void Interpreter::stswx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 EA = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if (ppc_state.msr.LE)
  {
    GenerateAlignmentException(ppc_state, EA);
    return;
  }

  Helper_StoreString(interpreter, EA, u8(ppc_state.xer_stringctrl), inst.RS);
}

void Interpreter::Helper_StoreString(Interpreter& interpreter, const u32 EA, u32 n, u32 r)
{
  // Helper for stswi/stswx, the oddball store string instructions.
  //
  // If we ask the MMU code to write to uncached memory and the start or end address isn't divisible
  // by 4, it results in surrounding bytes getting overwritten. stswi/stswx should never trigger
  // this behavior, so we need to be careful to only use 32-bit writes with proper alignment here.
  //
  // TODO: How should DSI exceptions in the middle of the instruction be handled?

  auto& ppc_state = interpreter.m_ppc_state;

  const u32 misalignment_bytes = EA & 3;
  const u32 misalignment_bits = misalignment_bytes * 8;

  u32 current_address = EA & ~3;
  u64 current_value = 0;
  if (misalignment_bytes != 0)
  {
    // Handle misalignment at start
    current_value = interpreter.m_mmu.Read<u32>(current_address);
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
      return;
    current_value <<= misalignment_bits;
    current_value &= 0xFFFF'FFFF'0000'0000;
    n += misalignment_bytes;
  }

  while (n >= 4)
  {
    current_value |= ppc_state.gpr[r];
    interpreter.m_mmu.Write<u32>(static_cast<u32>(current_value >> misalignment_bits),
                                 current_address);
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
      return;

    current_value <<= 32;
    current_address += 4;
    n -= 4;
    r = (r + 1) & 0x1f;  // wrap
  }

  if (n != 0)
  {
    // Handle misalignment at end
    if (n > misalignment_bytes)
    {
      current_value |= ppc_state.gpr[r];
      current_value <<= (n - misalignment_bytes) * 8;
    }
    else
    {
      current_value >>= (misalignment_bytes - n) * 8;
    }
    current_value &= 0xFFFF'FFFF'0000'0000;
    current_value |= (interpreter.m_mmu.Read<u32>(current_address) << (n * 8)) & 0xFFFF'FFFF;
    if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
      return;
    interpreter.m_mmu.Write<u32>(static_cast<u32>(current_value >> (n * 8)), current_address);
  }
}

void Interpreter::stwbrx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_Store<u32, AddressMode::X, false>(interpreter, inst,
                                           Common::swap32(interpreter.m_ppc_state.gpr[inst.RS]));
}

// The following two instructions are for SMP communications. On a single
// CPU, they cannot fail unless an interrupt happens in between.

void Interpreter::lwarx(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if ((address & 0b11) != 0)
  {
    GenerateAlignmentException(ppc_state, address);
    return;
  }

  const u32 temp = interpreter.m_mmu.Read<u32>(address);

  if (!(ppc_state.Exceptions & EXCEPTION_DSI))
  {
    ppc_state.gpr[inst.RD] = temp;
    ppc_state.reserve = true;
    ppc_state.reserve_address = address;
  }
}

// Stores Word Conditional indeXed
void Interpreter::stwcxd(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<AddressMode::X>(ppc_state, inst);

  if ((address & 0b11) != 0)
  {
    GenerateAlignmentException(ppc_state, address);
    return;
  }

  if (ppc_state.reserve)
  {
    if (address == ppc_state.reserve_address)
    {
      interpreter.m_mmu.Write<u32>(ppc_state.gpr[inst.RS], address);
      if (!(ppc_state.Exceptions & EXCEPTION_DSI))
      {
        ppc_state.reserve = false;
        ppc_state.cr.SetField(0, 2 | ppc_state.GetXER_SO());
        return;
      }
    }
  }

  ppc_state.cr.SetField(0, ppc_state.GetXER_SO());
}

void Interpreter::stwux(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u32, AddressMode::UX>(interpreter, inst);
}

void Interpreter::stwx(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_StoreGPR<u32, AddressMode::X>(interpreter, inst);
}

void Interpreter::sync(Interpreter& interpreter, UGeckoInstruction inst)
{
  // ignored
}

void Interpreter::tlbie(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  if (ppc_state.msr.PR)
  {
    GenerateProgramException(ppc_state, ProgramExceptionCause::PrivilegedInstruction);
    return;
  }

  // Invalidate TLB entry
  const u32 address = ppc_state.gpr[inst.RB];

  interpreter.m_mmu.InvalidateTLBEntry(address);
}

void Interpreter::tlbsync(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  if (ppc_state.msr.PR)
  {
    GenerateProgramException(ppc_state, ProgramExceptionCause::PrivilegedInstruction);
  }

  // Ignored
}

template <std::unsigned_integral T, Interpreter::AddressMode mode, bool word_aligned>
void Interpreter::Helper_Load(Interpreter& interpreter, UGeckoInstruction inst,
                              std::invocable<T> auto&& set_result)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<mode>(ppc_state, inst);

  if constexpr (word_aligned)
  {
    if ((address & 0b11) != 0)
    {
      GenerateAlignmentException(ppc_state, address);
      return;
    }
  }

  const T value = interpreter.m_mmu.Read<T>(address);

  if ((ppc_state.Exceptions & EXCEPTION_DSI) != 0)
    return;

  set_result(value);

  if constexpr (mode == AddressMode::U || mode == AddressMode::UX)
    ppc_state.gpr[inst.RA] = address;
}

template <std::unsigned_integral T, Interpreter::AddressMode mode, bool word_aligned>
void Interpreter::Helper_Store(Interpreter& interpreter, UGeckoInstruction inst,
                               Common::MakeAtLeastU32<T> value)
{
  auto& ppc_state = interpreter.m_ppc_state;
  const u32 address = Helper_Get_EA<mode>(ppc_state, inst);

  if constexpr (word_aligned)
  {
    if ((address & 0b11) != 0)
    {
      GenerateAlignmentException(ppc_state, address);
      return;
    }
  }

  interpreter.m_mmu.Write<T>(value, address);

  if constexpr (mode == AddressMode::U || mode == AddressMode::UX)
  {
    if ((ppc_state.Exceptions & EXCEPTION_DSI) == 0)
      ppc_state.gpr[inst.RA] = address;
  }
}

template <std::integral T, Interpreter::AddressMode mode>
void Interpreter::Helper_LoadGPR(Interpreter& interpreter, UGeckoInstruction inst)
{
  using U = std::make_unsigned_t<T>;
  auto& ppc_state = interpreter.m_ppc_state;
  Helper_Load<U, mode, false>(interpreter, inst, [&](U value) {
    ppc_state.gpr[inst.RD] = static_cast<u32>(static_cast<T>(value));
  });
}

template <std::unsigned_integral T, Interpreter::AddressMode mode>
void Interpreter::Helper_StoreGPR(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_Store<T, mode, false>(interpreter, inst, interpreter.m_ppc_state.gpr[inst.RS]);
}

template <Interpreter::AddressMode mode>
void Interpreter::Helper_LoadSingle(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  Helper_Load<u32, mode, true>(
      interpreter, inst, [&](u32 value) { ppc_state.ps[inst.FD].Fill(ConvertToDouble(value)); });
}

template <Interpreter::AddressMode mode>
void Interpreter::Helper_LoadDouble(Interpreter& interpreter, UGeckoInstruction inst)
{
  auto& ppc_state = interpreter.m_ppc_state;
  Helper_Load<u64, mode, true>(interpreter, inst,
                               [&](u64 value) { ppc_state.ps[inst.FD].SetPS0(value); });
}

template <Interpreter::AddressMode mode>
void Interpreter::Helper_StoreSingle(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_Store<u32, mode, true>(interpreter, inst,
                                ConvertToSingle(interpreter.m_ppc_state.ps[inst.FS].PS0AsU64()));
}

template <Interpreter::AddressMode mode>
void Interpreter::Helper_StoreDouble(Interpreter& interpreter, UGeckoInstruction inst)
{
  Helper_Store<u64, mode, true>(interpreter, inst, interpreter.m_ppc_state.ps[inst.FS].PS0AsU64());
}
