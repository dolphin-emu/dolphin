// Copyright 2023 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "Common/GL/GLInterface/EGLWayland.h"

#include <algorithm>

#include <wayland-egl.h>

GLContextEGLWayland::~GLContextEGLWayland()
{
  // The context must be destroyed before the window.
  DestroyWindowSurface();
  DestroyContext();
  if (m_window)
    wl_egl_window_destroy(m_window);
}

void GLContextEGLWayland::SetSurfaceSize(int width, int height)
{
  // Zero means the window hasn't reported a size since startup, so keep the initial one.
  if (width <= 0 || height <= 0)
    return;

  m_wsi.render_surface_width = width;
  m_wsi.render_surface_height = height;
}

void GLContextEGLWayland::Update()
{
  m_backbuffer_width = std::max(m_wsi.render_surface_width, 1);
  m_backbuffer_height = std::max(m_wsi.render_surface_height, 1);
  if (m_window)
    wl_egl_window_resize(m_window, m_backbuffer_width, m_backbuffer_height, 0, 0);
}

EGLDisplay GLContextEGLWayland::OpenEGLDisplay()
{
  return eglGetDisplay(static_cast<EGLNativeDisplayType>(m_wsi.display_connection));
}

EGLNativeWindowType GLContextEGLWayland::GetEGLNativeWindow(EGLConfig config)
{
  if (m_window)
    wl_egl_window_destroy(m_window);
  m_window = wl_egl_window_create(static_cast<wl_surface*>(m_wsi.render_surface),
                                  std::max(m_wsi.render_surface_width, 1),
                                  std::max(m_wsi.render_surface_height, 1));
  return reinterpret_cast<EGLNativeWindowType>(m_window);
}
