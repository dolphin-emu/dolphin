// Copyright 2023 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include "Common/GL/GLInterface/EGL.h"

struct wl_egl_window;
struct wl_surface;

class GLContextEGLWayland final : public GLContextEGL
{
public:
  ~GLContextEGLWayland() override;

  void Update() override;
  void SetSurfaceSize(int width, int height) override;

protected:
  EGLDisplay OpenEGLDisplay() override;
  EGLNativeWindowType GetEGLNativeWindow(EGLConfig config) override;

  wl_egl_window* m_window = nullptr;
};
