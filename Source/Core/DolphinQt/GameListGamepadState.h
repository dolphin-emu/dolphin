// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include <chrono>
#include <optional>

class GameListGamepadState
{
public:
  struct Input
  {
    int direction;
    bool a;
  };

  struct Actions
  {
    std::optional<int> direction;
    bool activate = false;
  };

  using Clock = std::chrono::steady_clock;

  Actions Update(std::optional<Input> input, Clock::time_point now)
  {
    if (!input)
    {
      m_input.reset();
      return {};
    }

    if (!m_input)
    {
      m_input = input;
      m_repeat_time = Clock::time_point::max();
      return {};
    }

    Actions actions;
    if (input->a && !m_input->a)
      actions.activate = true;

    if (input->direction != 0 && input->direction != m_input->direction)
    {
      actions.direction = input->direction;
      m_repeat_time = now + REPEAT_DELAY;
    }
    else if (input->direction != 0 && now >= m_repeat_time)
    {
      actions.direction = input->direction;
      m_repeat_time = now + REPEAT_INTERVAL;
    }

    m_input = input;
    return actions;
  }

private:
  static constexpr auto REPEAT_DELAY = std::chrono::milliseconds(300);
  static constexpr auto REPEAT_INTERVAL = std::chrono::milliseconds(150);

  std::optional<Input> m_input;
  Clock::time_point m_repeat_time = Clock::time_point::max();
};
