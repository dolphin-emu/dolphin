// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "DolphinQt/GameListGamepadState.h"

#include <gtest/gtest.h>

TEST(GameListGamepadStateTest, HoldsDirectionThroughSuppressionUntilReleased)
{
  using namespace std::chrono_literals;
  using Clock = GameListGamepadState::Clock;

  GameListGamepadState state;
  const auto start = Clock::time_point{};

  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, false}, start).direction);
  EXPECT_EQ(state.Update(GameListGamepadState::Input{1, false}, start + 1ms).direction, 1);
  EXPECT_FALSE(state.Update(std::nullopt, start + 2ms).direction);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{1, false}, start + 3ms).direction);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{1, false}, start + 503ms).direction);

  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, false}, start + 504ms).direction);
  EXPECT_EQ(state.Update(GameListGamepadState::Input{1, false}, start + 505ms).direction, 1);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{1, false}, start + 804ms).direction);
  EXPECT_EQ(state.Update(GameListGamepadState::Input{1, false}, start + 805ms).direction, 1);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{1, false}, start + 954ms).direction);
  EXPECT_EQ(state.Update(GameListGamepadState::Input{1, false}, start + 955ms).direction, 1);
}

TEST(GameListGamepadStateTest, HoldsAThroughSuppressionUntilReleased)
{
  using namespace std::chrono_literals;
  using Clock = GameListGamepadState::Clock;

  GameListGamepadState state;
  const auto start = Clock::time_point{};

  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, false}, start).activate);
  EXPECT_TRUE(state.Update(GameListGamepadState::Input{0, true}, start + 1ms).activate);
  EXPECT_FALSE(state.Update(std::nullopt, start + 2ms).activate);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, true}, start + 3ms).activate);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, true}, start + 503ms).activate);
  EXPECT_FALSE(state.Update(GameListGamepadState::Input{0, false}, start + 504ms).activate);
  EXPECT_TRUE(state.Update(GameListGamepadState::Input{0, true}, start + 505ms).activate);
}
