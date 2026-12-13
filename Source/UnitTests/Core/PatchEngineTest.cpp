// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include <optional>

#include <gtest/gtest.h>

#include "Core/PatchEngine.h"

TEST(PatchEngine, DeserializeDisplayAspectRatio)
{
  const std::optional<PatchEngine::PatchEntry> entry =
      PatchEngine::DeserializeLine("0x80002BFC:display_aspect:0x3FE38E39");
  ASSERT_TRUE(entry.has_value());
  EXPECT_EQ(entry->type, PatchEngine::PatchType::DisplayAspectRatio);
  EXPECT_EQ(entry->address, 0x80002BFCu);
  EXPECT_EQ(entry->value, 0x3FE38E39u);
  EXPECT_FALSE(entry->conditional);
}

TEST(PatchEngine, SerializeRoundTrip)
{
  for (const char* line :
       {"0x80001234:byte:0x000000AB", "0x80001234:word:0x0000ABCD", "0x80001234:dword:0x12345678",
        "0x80002BFC:display_aspect:0x3FE38E39", "0x80002BFC:display_aspect:0x3FE38E39:0x00000000"})
  {
    const std::optional<PatchEngine::PatchEntry> entry = PatchEngine::DeserializeLine(line);
    ASSERT_TRUE(entry.has_value()) << line;
    EXPECT_EQ(PatchEngine::SerializeLine(*entry), line);
  }
}

TEST(PatchEngine, RejectsUnknownType)
{
  EXPECT_FALSE(PatchEngine::DeserializeLine("0x80001234:qword:0x00000000").has_value());
}
