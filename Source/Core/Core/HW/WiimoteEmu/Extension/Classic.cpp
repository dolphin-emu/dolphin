// Copyright 2010 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "Core/HW/WiimoteEmu/Extension/Classic.h"

#include <array>

#include "Common/Common.h"
#include "Common/CommonTypes.h"

#include "Core/HW/WiimoteEmu/Extension/DesiredExtensionState.h"
#include "Core/HW/WiimoteEmu/WiimoteEmu.h"

#include "InputCommon/ControllerEmu/ControlGroup/AnalogStick.h"
#include "InputCommon/ControllerEmu/ControlGroup/Buttons.h"
#include "InputCommon/ControllerEmu/ControlGroup/ControlGroup.h"
#include "InputCommon/ControllerEmu/ControlGroup/MixedTriggers.h"

namespace WiimoteEmu
{
constexpr std::array<u8, 6> classic_id{{0x00, 0x00, 0xa4, 0x20, 0x01, 0x01}};

constexpr std::array<u16, 9> classic_button_bitmasks{{
    Classic::BUTTON_A,
    Classic::BUTTON_B,
    Classic::BUTTON_X,
    Classic::BUTTON_Y,

    Classic::BUTTON_ZL,
    Classic::BUTTON_ZR,

    Classic::BUTTON_MINUS,
    Classic::BUTTON_PLUS,

    Classic::BUTTON_HOME,
}};

constexpr std::array<u16, 2> classic_trigger_bitmasks{{
    Classic::TRIGGER_L,
    Classic::TRIGGER_R,
}};

constexpr std::array<u16, 4> classic_dpad_bitmasks{{
    Classic::PAD_UP,
    Classic::PAD_DOWN,
    Classic::PAD_LEFT,
    Classic::PAD_RIGHT,
}};

Classic::Classic() : Extension1stParty("Classic", _trans("Classic Controller"))
{
  using Translatability = ControllerEmu::Translatability;

  // buttons
  groups.emplace_back(m_buttons = new ControllerEmu::Buttons(BUTTONS_GROUP));
  for (auto& button_name :
       {A_BUTTON, B_BUTTON, X_BUTTON, Y_BUTTON, ZL_BUTTON, ZR_BUTTON, MINUS_BUTTON, PLUS_BUTTON})
  {
    m_buttons->AddInput(Translatability::DoNotTranslate, button_name);
  }
  m_buttons->AddInput(Translatability::DoNotTranslate, HOME_BUTTON, "HOME");

  // sticks
  constexpr auto gate_radius = ControlState(STICK_GATE_RADIUS) / CAL_STICK_RADIUS;
  groups.emplace_back(m_left_stick =
                          new ControllerEmu::OctagonAnalogStick(LEFT_STICK_GROUP, gate_radius));
  groups.emplace_back(m_right_stick =
                          new ControllerEmu::OctagonAnalogStick(RIGHT_STICK_GROUP, gate_radius));

  // triggers
  groups.emplace_back(m_triggers = new ControllerEmu::MixedTriggers(TRIGGERS_GROUP));
  for (const char* trigger_name : {L_DIGITAL, R_DIGITAL, L_ANALOG, R_ANALOG})
  {
    m_triggers->AddInput(Translatability::Translate, trigger_name);
  }

  // dpad
  groups.emplace_back(m_dpad = new ControllerEmu::Buttons(DPAD_GROUP));
  for (const char* named_direction : named_directions)
  {
    m_dpad->AddInput(Translatability::Translate, named_direction);
  }
}

void Classic::BuildDesiredExtensionState(DesiredExtensionState* target_state)
{
  using ControllerEmu::MapFloat;

  DataFormat02 cc_data{};

  // left stick
  {
    constexpr u16 STICK_MAX = DataFormat02::LeftStickRawValue::MAX;
    constexpr u16 STICK_CENTER = STICK_MAX / 2 + 1;

    const ControllerEmu::AnalogStick::StateData left_stick_state =
        m_left_stick->GetState(m_input_override_function);

    const auto x = MapFloat<u16>(left_stick_state.x, STICK_CENTER, 0, STICK_MAX);
    const auto y = MapFloat<u16>(left_stick_state.y, STICK_CENTER, 0, STICK_MAX);

    cc_data.SetLeftStick({x, y});
  }

  // right stick
  {
    constexpr u16 STICK_MAX = DataFormat02::RightStickRawValue::MAX;
    constexpr u16 STICK_CENTER = STICK_MAX / 2 + 1;

    const ControllerEmu::AnalogStick::StateData right_stick_data =
        m_right_stick->GetState(m_input_override_function);

    const auto x = MapFloat<u16>(right_stick_data.x, STICK_CENTER, 0, STICK_MAX);
    const auto y = MapFloat<u16>(right_stick_data.y, STICK_CENTER, 0, STICK_MAX);

    cc_data.SetRightStick({x, y});
  }

  u16 buttons = 0;

  // triggers
  {
    constexpr u8 TRIGGER_MAX = DataFormat02::TriggerRawValue::MAX;

    ControlState triggers[2] = {0, 0};
    m_triggers->GetState(&buttons, classic_trigger_bitmasks.data(), triggers,
                         m_input_override_function);

    cc_data.lt = MapFloat<u8>(triggers[0], 0, 0, TRIGGER_MAX);
    cc_data.rt = MapFloat<u8>(triggers[1], 0, 0, TRIGGER_MAX);
  }

  // buttons and dpad
  m_buttons->GetState(&buttons, classic_button_bitmasks.data(), m_input_override_function);
  m_dpad->GetState(&buttons, classic_dpad_bitmasks.data(), m_input_override_function);

  cc_data.SetButtons(buttons);

  target_state->data = cc_data;
}

void Classic::Update(const DesiredExtensionState& target_state)
{
  const u8 data_format = m_reg.identifier[4];

  // Typical format used by retail games.
  if (data_format == 0x01) [[likely]]
  {
    DataFormat01 cc_data{};

    if (std::holds_alternative<DataFormat02>(target_state.data))
    {
      const auto& state = std::get<DataFormat02>(target_state.data);

      static constexpr size_t LEFT_STICK_DROP_BITS =
          CHAR_BIT - DataFormat01::LeftStickRawValue::BITS_OF_PRECISION;
      cc_data.SetLeftStick(DataFormat01::StickType(state.lx2 >> LEFT_STICK_DROP_BITS,
                                                   state.ly2 >> LEFT_STICK_DROP_BITS));

      static constexpr size_t RIGHT_STICK_DROP_BITS =
          CHAR_BIT - DataFormat01::RightStickRawValue::BITS_OF_PRECISION;
      cc_data.SetRightStick(DataFormat01::StickType(state.rx2 >> RIGHT_STICK_DROP_BITS,
                                                    state.ry2 >> RIGHT_STICK_DROP_BITS));

      static constexpr size_t TRIGGER_DROP_BITS =
          CHAR_BIT - DataFormat01::TriggerRawValue::BITS_OF_PRECISION;
      cc_data.SetLeftTrigger(state.lt >> TRIGGER_DROP_BITS);
      cc_data.SetRightTrigger(state.rt >> TRIGGER_DROP_BITS);

      cc_data.bt = state.bt;
    }

    std::ranges::copy(Common::AsU8Span(cc_data), m_reg.controller_data);
    return;
  }

  if (data_format == 0x02)
  {
    DefaultExtensionUpdate<DataFormat02>(&m_reg, target_state);
    return;
  }

  // Brawl can make use of this foramt with a Gecko Code.
  if (data_format == 0x03)
  {
    DataFormat03 cc_data{};

    if (std::holds_alternative<DataFormat02>(target_state.data))
    {
      const auto& state = std::get<DataFormat02>(target_state.data);

      cc_data.lx = state.lx2;
      cc_data.rx = state.rx2;
      cc_data.ly = state.ly2;
      cc_data.ry = state.ry2;
      // Data format 0x03 is just format 0x02 without extra bits of stick precision here.
      cc_data.lt = state.lt;
      cc_data.rt = state.rt;
      cc_data.bt = state.bt;
    }

    std::ranges::copy(Common::AsU8Span(cc_data), m_reg.controller_data);
    return;
  }

  WARN_LOG_FMT(WIIMOTE, "Unknown data format: {:02x}", data_format);
}

void Classic::Reset()
{
  EncryptedExtension::Reset();

  m_reg.identifier = classic_id;

  // Build calibration data:
  // All values are to 8 bits of precision.
  m_reg.calibration = {{
      // Left Stick X max,min,center:
      CAL_STICK_CENTER + STICK_GATE_RADIUS,
      CAL_STICK_CENTER - STICK_GATE_RADIUS,
      CAL_STICK_CENTER,
      // Left Stick Y max,min,center:
      CAL_STICK_CENTER + STICK_GATE_RADIUS,
      CAL_STICK_CENTER - STICK_GATE_RADIUS,
      CAL_STICK_CENTER,
      // Right Stick X max,min,center:
      CAL_STICK_CENTER + STICK_GATE_RADIUS,
      CAL_STICK_CENTER - STICK_GATE_RADIUS,
      CAL_STICK_CENTER,
      // Right Stick Y max,min,center:
      CAL_STICK_CENTER + STICK_GATE_RADIUS,
      CAL_STICK_CENTER - STICK_GATE_RADIUS,
      CAL_STICK_CENTER,
      // Left/Right trigger neutrals.
      0,
      0,
      // 2 checksum bytes calculated below:
      0x00,
      0x00,
  }};

  UpdateCalibrationDataChecksum(m_reg.calibration, CALIBRATION_CHECKSUM_BYTES);
}

ControllerEmu::ControlGroup* Classic::GetGroup(ClassicGroup group)
{
  switch (group)
  {
  case ClassicGroup::Buttons:
    return m_buttons;
  case ClassicGroup::Triggers:
    return m_triggers;
  case ClassicGroup::DPad:
    return m_dpad;
  case ClassicGroup::LeftStick:
    return m_left_stick;
  case ClassicGroup::RightStick:
    return m_right_stick;
  default:
    ASSERT(false);
    return nullptr;
  }
}
}  // namespace WiimoteEmu
