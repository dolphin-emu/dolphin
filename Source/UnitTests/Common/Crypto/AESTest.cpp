// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include <algorithm>
#include <array>
#include <span>

#include <gtest/gtest.h>

#include "Common/CPUDetect.h"
#include "Common/CommonTypes.h"
#include "Common/Crypto/AES.h"

namespace
{
constexpr size_t KEY_SIZE = Common::AES::Context::KEY_SIZE;
constexpr size_t BLOCK_SIZE = Common::AES::Context::BLOCK_SIZE;

// From NIST SP 800-38A - Appendix F
constexpr std::array<u8, KEY_SIZE> KEY{0x2b, 0x7e, 0x15, 0x16, 0x28, 0xae, 0xd2, 0xa6,
                                       0xab, 0xf7, 0x15, 0x88, 0x09, 0xcf, 0x4f, 0x3c};
constexpr std::array<u8, BLOCK_SIZE> IV{0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07,
                                        0x08, 0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f};
constexpr std::array<u8, 64> PLAINTEXT{
    0x6b, 0xc1, 0xbe, 0xe2, 0x2e, 0x40, 0x9f, 0x96, 0xe9, 0x3d, 0x7e, 0x11, 0x73, 0x93, 0x17, 0x2a,
    0xae, 0x2d, 0x8a, 0x57, 0x1e, 0x03, 0xac, 0x9c, 0x9e, 0xb7, 0x6f, 0xac, 0x45, 0xaf, 0x8e, 0x51,
    0x30, 0xc8, 0x1c, 0x46, 0xa3, 0x5c, 0xe4, 0x11, 0xe5, 0xfb, 0xc1, 0x19, 0x1a, 0x0a, 0x52, 0xef,
    0xf6, 0x9f, 0x24, 0x45, 0xdf, 0x4f, 0x9b, 0x17, 0xad, 0x2b, 0x41, 0x7b, 0xe6, 0x6c, 0x37, 0x10};
constexpr std::array<u8, 64> CBC_CIPHERTEXT{
    0x76, 0x49, 0xab, 0xac, 0x81, 0x19, 0xb2, 0x46, 0xce, 0xe9, 0x8e, 0x9b, 0x12, 0xe9, 0x19, 0x7d,
    0x50, 0x86, 0xcb, 0x9b, 0x50, 0x72, 0x19, 0xee, 0x95, 0xdb, 0x11, 0x3a, 0x91, 0x76, 0x78, 0xb2,
    0x73, 0xbe, 0xd6, 0xb8, 0xe3, 0xc1, 0x74, 0x3b, 0x71, 0x16, 0xe6, 0x9e, 0x22, 0x22, 0x95, 0x16,
    0x3f, 0xf1, 0xca, 0xa1, 0x68, 0x1f, 0xac, 0x09, 0x12, 0x0e, 0xca, 0x30, 0x75, 0x86, 0xe1, 0xa7};
constexpr std::array<u8, 64> OFB_CIPHERTEXT{
    0x3b, 0x3f, 0xd9, 0x2e, 0xb7, 0x2d, 0xad, 0x20, 0x33, 0x34, 0x49, 0xf8, 0xe8, 0x3c, 0xfb, 0x4a,
    0x77, 0x89, 0x50, 0x8d, 0x16, 0x91, 0x8f, 0x03, 0xf5, 0x3c, 0x52, 0xda, 0xc5, 0x4e, 0xd8, 0x25,
    0x97, 0x40, 0x05, 0x1e, 0x9c, 0x5f, 0xec, 0xf6, 0x43, 0x44, 0xf7, 0xa8, 0x22, 0x60, 0xed, 0xcc,
    0x30, 0x4c, 0x65, 0x28, 0xf6, 0x59, 0xc7, 0x78, 0x66, 0xa5, 0x10, 0xd9, 0xc1, 0xd6, 0xae, 0x5e};
constexpr std::array<u8, BLOCK_SIZE> OFB_OUTPUT_BLOCK_4{
    0xc6, 0xd3, 0x41, 0x6d, 0x29, 0x16, 0x5c, 0x6f, 0xcb, 0x8e, 0x51, 0xa2, 0x27, 0xba, 0x99, 0x4e};
constexpr std::array<u8, BLOCK_SIZE> ECB_CIPHERTEXT_BLOCK_1{
    0x3a, 0xd7, 0x7b, 0xb4, 0x0d, 0x7a, 0x36, 0x60, 0xa8, 0x9e, 0xca, 0xf3, 0x24, 0x66, 0xef, 0x97};

// Runs each test on the hardware path (if the CPU has one) and on the generic fallback.
class AESTest : public ::testing::TestWithParam<bool>
{
protected:
  void SetUp() override
  {
    m_saved_aes = cpu_info.bAES;
    cpu_info.bAES = m_saved_aes && GetParam();
  }
  void TearDown() override { cpu_info.bAES = m_saved_aes; }

private:
  bool m_saved_aes = false;
};
}  // namespace

INSTANTIATE_TEST_SUITE_P(Paths, AESTest, ::testing::Values(true, false),
                         [](const auto& info) { return info.param ? "Default" : "Generic"; });

TEST_P(AESTest, CBCEncrypt)
{
  const auto context = Common::AES::CreateContextEncrypt(KEY.data());
  std::array<u8, PLAINTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv_out;
  ASSERT_TRUE(
      context->Crypt(IV.data(), iv_out.data(), PLAINTEXT.data(), output.data(), output.size()));
  EXPECT_EQ(output, CBC_CIPHERTEXT);
  EXPECT_TRUE(std::ranges::equal(iv_out, std::span(CBC_CIPHERTEXT).last(iv_out.size())));
}

TEST_P(AESTest, CBCDecrypt)
{
  const auto context = Common::AES::CreateContextDecrypt(KEY.data());
  std::array<u8, CBC_CIPHERTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv_out;
  ASSERT_TRUE(context->Crypt(IV.data(), iv_out.data(), CBC_CIPHERTEXT.data(), output.data(),
                             output.size()));
  EXPECT_EQ(output, PLAINTEXT);
  EXPECT_TRUE(std::ranges::equal(iv_out, std::span(CBC_CIPHERTEXT).last(iv_out.size())));
}

TEST_P(AESTest, CBCEncryptChained)
{
  const auto context = Common::AES::CreateContextEncrypt(KEY.data());
  std::array<u8, PLAINTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv = IV;
  const size_t half = output.size() / 2;
  ASSERT_TRUE(context->Crypt(iv.data(), iv.data(), PLAINTEXT.data(), output.data(), half));
  ASSERT_TRUE(
      context->Crypt(iv.data(), iv.data(), PLAINTEXT.data() + half, output.data() + half, half));
  EXPECT_EQ(output, CBC_CIPHERTEXT);
  EXPECT_TRUE(std::ranges::equal(iv, std::span(CBC_CIPHERTEXT).last(iv.size())));
}

TEST_P(AESTest, CBCDecryptChained)
{
  const auto context = Common::AES::CreateContextDecrypt(KEY.data());
  std::array<u8, CBC_CIPHERTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv = IV;
  const size_t half = output.size() / 2;
  ASSERT_TRUE(context->Crypt(iv.data(), iv.data(), CBC_CIPHERTEXT.data(), output.data(), half));
  ASSERT_TRUE(context->Crypt(iv.data(), iv.data(), CBC_CIPHERTEXT.data() + half,
                             output.data() + half, half));
  EXPECT_EQ(output, PLAINTEXT);
  EXPECT_TRUE(std::ranges::equal(iv, std::span(CBC_CIPHERTEXT).last(iv.size())));
}

TEST_P(AESTest, CryptIvZero)
{
  const auto context = Common::AES::CreateContextEncrypt(KEY.data());
  std::array<u8, BLOCK_SIZE> output;
  ASSERT_TRUE(context->CryptIvZero(PLAINTEXT.data(), output.data(), output.size()));
  EXPECT_EQ(output, ECB_CIPHERTEXT_BLOCK_1);
}

TEST(AES, OFBEncrypt)
{
  std::array<u8, PLAINTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv_out;
  Common::AES::CryptOFB(KEY.data(), IV.data(), iv_out.data(), PLAINTEXT.data(), output.data(),
                        output.size());
  EXPECT_EQ(output, OFB_CIPHERTEXT);
  EXPECT_EQ(iv_out, OFB_OUTPUT_BLOCK_4);
}

TEST(AES, OFBDecrypt)
{
  std::array<u8, OFB_CIPHERTEXT.size()> output;
  std::array<u8, BLOCK_SIZE> iv_out;
  Common::AES::CryptOFB(KEY.data(), IV.data(), iv_out.data(), OFB_CIPHERTEXT.data(), output.data(),
                        output.size());
  EXPECT_EQ(output, PLAINTEXT);
  EXPECT_EQ(iv_out, OFB_OUTPUT_BLOCK_4);
}
