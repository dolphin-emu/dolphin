// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include <gtest/gtest.h>

#include "Core/HW/WiimoteEmu/Dynamics.h"

namespace
{
constexpr float TIME_STEP = 1.f / 200;

class SwingTest : public testing::Test
{
protected:
  void Step(int count = 1)
  {
    for (int i = 0; i < count; ++i)
      WiimoteEmu::EmulateSwing(&state, &swing, TIME_STEP);
  }

  ControllerEmu::Force swing{"Swing"};
  WiimoteEmu::MotionState state;
};

TEST_F(SwingTest, SmallAbsoluteMovements)
{
  swing.SetControlExpression(3, "0.001");
  Step();
  const float acceleration = state.acceleration.x;
  EXPECT_LT(acceleration, 0);

  state = {};
  swing.SetControlExpression(3, "0.002");
  Step();
  EXPECT_NEAR(state.acceleration.x, 2 * acceleration, 0.001f);
}

TEST_F(SwingTest, AbsoluteTarget)
{
  swing.SetControlExpression(0, "0.5");
  swing.SetControlExpression(4, "0.25");
  Step(100);
  EXPECT_NEAR(state.angle.x, -swing.GetTwistAngle() / 2, 1e-5);
  EXPECT_GT(state.position.z, 0);
  EXPECT_NEAR(state.velocity.Length(), 0, 1e-5);

  swing.SetControlExpression(0, "");
  swing.SetControlExpression(4, "");
  Step(100);
  EXPECT_NEAR(state.position.Length(), 0, 1e-5);
  EXPECT_NEAR(state.angular_velocity.Length(), 0, 1e-5);
}

TEST_F(SwingTest, RelativeTravel)
{
  swing.SetRelativeInput(true);
  swing.SetControlExpression(3, "5");
  Step(20);
  swing.SetControlExpression(3, "");
  Step(100);
  EXPECT_NEAR(state.angle.z, -MathUtil::DegreesToRadians(20.f), 1e-5);
  EXPECT_LT(state.position.x, 0);
  EXPECT_NEAR(state.angular_velocity.Length(), 0, 1e-5);

  // The same travel sampled at half the rate should leave the arm in the same place.
  WiimoteEmu::MotionState slower;
  swing.SetControlExpression(3, "10");
  for (int i = 0; i < 10; ++i)
    WiimoteEmu::EmulateSwing(&slower, &swing, 2 * TIME_STEP);
  swing.SetControlExpression(3, "");
  for (int i = 0; i < 50; ++i)
    WiimoteEmu::EmulateSwing(&slower, &swing, 2 * TIME_STEP);
  EXPECT_NEAR(slower.angle.z, state.angle.z, 1e-5);
}

TEST_F(SwingTest, ReleaseMotionHold)
{
  swing.SetRelativeInput(true);
  swing.SetControlExpression(6, "1");
  swing.SetControlExpression(0, "5");
  swing.SetControlExpression(4, "2");
  Step(20);
  const auto position = state.position;
  EXPECT_GT(position.z, 0);
  EXPECT_LT(position.y, 0);

  // Mouse movement after release must not affect the return to center.
  swing.SetControlExpression(6, "0");
  Step();
  EXPECT_GT(state.position.z, 0);
  EXPECT_LT(state.position.z, position.z);
  Step(100);
  EXPECT_NEAR(state.position.Length(), 0, 1e-5);
  EXPECT_NEAR(state.acceleration.Length(), 0, 1e-5);
}

TEST_F(SwingTest, DiagonalSwing)
{
  swing.SetRelativeInput(true);
  swing.SetControlExpression(0, "8");
  swing.SetControlExpression(3, "12");
  auto rotation = Common::Quaternion::Identity();
  for (int i = 0; i < 30; ++i)
  {
    Step();
    rotation *= WiimoteEmu::GetRotationFromGyroscope(state.angular_velocity * TIME_STEP);
  }

  const Common::Vec3 arm{0, -float(swing.GetMaxDistance()), 0};
  EXPECT_NEAR((rotation * arm - arm - state.position).Length(), 0, 0.001f);
}

TEST_F(SwingTest, ReverseAtLimit)
{
  swing.SetRelativeInput(true);
  swing.SetControlExpression(3, "50");
  Step(50);
  EXPECT_NEAR(state.angle.z, -MathUtil::DegreesToRadians(85.f), 1e-5);

  swing.SetControlExpression(3, "");
  swing.SetControlExpression(2, "1");
  Step();
  EXPECT_GT(state.angular_velocity.z, 0);
}
}  // namespace
