#include <gtest/gtest.h>

#include "Common/CPUDetect.h"
#include "Common/Crypto/SHA1.h"

namespace
{
// Runs each test on the hardware path (if the CPU has one) and on the generic fallback.
class SHA1Test : public ::testing::TestWithParam<bool>
{
protected:
  void SetUp() override
  {
    m_saved_sha1 = cpu_info.bSHA1;
    cpu_info.bSHA1 = m_saved_sha1 && GetParam();
  }
  void TearDown() override { cpu_info.bSHA1 = m_saved_sha1; }

private:
  bool m_saved_sha1 = false;
};
}  // namespace

INSTANTIATE_TEST_SUITE_P(Paths, SHA1Test, ::testing::Values(true, false),
                         [](const auto& info) { return info.param ? "Default" : "Generic"; });

// Just a few quick sanity checks
TEST_P(SHA1Test, Vectors)
{
  struct
  {
    const char* msg;
    const Common::SHA1::Digest expected;
  } constexpr vectors[]{
      {"", {0xda, 0x39, 0xa3, 0xee, 0x5e, 0x6b, 0x4b, 0x0d, 0x32, 0x55,
            0xbf, 0xef, 0x95, 0x60, 0x18, 0x90, 0xaf, 0xd8, 0x07, 0x09}},
      {"abc", {0xa9, 0x99, 0x3e, 0x36, 0x47, 0x06, 0x81, 0x6a, 0xba, 0x3e,
               0x25, 0x71, 0x78, 0x50, 0xc2, 0x6c, 0x9c, 0xd0, 0xd8, 0x9d}},
      {"abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq",
       {0x84, 0x98, 0x3e, 0x44, 0x1c, 0x3b, 0xd2, 0x6e, 0xba, 0xae,
        0x4a, 0xa1, 0xf9, 0x51, 0x29, 0xe5, 0xe5, 0x46, 0x70, 0xf1}},
      {"abcdefghbcdefghicdefghijdefghijkefghijklfghijklmghijklmnhijklmnoijklmnopjklmn"
       "opqklmnopqrlmnopqrsmnopqrstnopqrstu",
       {0xa4, 0x9b, 0x24, 0x46, 0xa0, 0x2c, 0x64, 0x5b, 0xf4, 0x19,
        0xf9, 0x95, 0xb6, 0x70, 0x91, 0x25, 0x3a, 0x04, 0xa2, 0x59}},
  };
  for (auto& test : vectors)
  {
    auto actual = Common::SHA1::CalculateDigest(test.msg);
    EXPECT_EQ(test.expected, actual);
  }
}
