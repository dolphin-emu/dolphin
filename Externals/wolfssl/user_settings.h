// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

/* wolfSSL configuration for Dolphin.
 *
 * wolfSSL is always built from Externals (there is no system wolfSSL option): IOS SSL needs
 * features that distribution builds do not enable (TLS 1.0, static RSA key exchange...).
 *
 * This file is also read by the assembler (.S files): preprocessor directives and C comments only. */

#ifndef DOLPHIN_WOLFSSL_USER_SETTINGS_H
#define DOLPHIN_WOLFSSL_USER_SETTINGS_H

/* Only wolfCrypt is used for now: the TLS layer is not built. */
#define WOLFCRYPT_ONLY

/* ---- Host probes ----
 * wolfSSL's CMake passes these to the library only (compile definitions, config.h), but public
 * headers depend on them: type sizes (limits.h) and SP_WORD_SIZE (__uint128_t), hence sizeof(mp_int).
 * Define them here so that every user of the headers sees the same configuration. */
#ifndef HAVE_LIMITS_H
#define HAVE_LIMITS_H 1
#endif
/* settings.h drops it for MSVC. */
#ifndef HAVE_SYS_TIME_H
#define HAVE_SYS_TIME_H 1
#endif
#if defined(__SIZEOF_INT128__) && !defined(HAVE___UINT128_T)
#define HAVE___UINT128_T 1
#endif

/* ---- Hardening ---- */
#define TFM_TIMING_RESISTANT
#define ECC_TIMING_RESISTANT
#define WC_RSA_BLINDING

/* ---- Big integers ---- */
#define WOLFSSL_SP_MATH_ALL
#define SP_INT_BITS 4096

/* ---- Hashes: SHA-1 and SHA-256 are on by default ---- */
#define NO_MD4

/* ---- Symmetric ciphers ---- */
/* AES-CBC (Common::AES), AES-OFB (KD/WC24). */
#define WOLFSSL_AES_OFB
#define NO_DES3
#define NO_RC4

/* ---- Public key ---- */
#define NO_DSA

#define NO_PSK
#define NO_PWDBASED

/* ---- Assembly ---- */
#if defined(DOLPHIN_WOLFSSL_AESNI) && DOLPHIN_WOLFSSL_AESNI
#define WOLFSSL_AESNI
#define WOLFSSL_X86_64_BUILD
#else
#define WOLFSSL_NO_ASM
#define TFM_NO_ASM
#endif

#endif /* DOLPHIN_WOLFSSL_USER_SETTINGS_H */
