// Copyright 2022 Dolphin Emulator Project
// Licensed under GPLv2+
// Refer to the license.txt file included.

#include <chrono>
#include <span>
#include <string>
#include <vector>

#include <jni.h>

#include "Common/FileUtil.h"
#include "Common/IniFile.h"
#include "Core/FreeLookManager.h"
#include "Core/HW/GBAPad.h"
#include "Core/HW/GCKeyboard.h"
#include "Core/HW/GCPad.h"
#include "Core/HW/GCPadEmu.h"
#include "Core/HW/Wiimote.h"
#include "Core/HotkeyManager.h"
#include "InputCommon/ControllerInterface/ControllerInterface.h"
#include "InputCommon/ControllerInterface/MappingCommon.h"
#include "jni/AndroidCommon/AndroidCommon.h"

// Like InputConfig::SaveConfig, but leaves the saved mappings of certain ports as they are.
static void SaveGCPadConfig(std::span<const jboolean> skipped_ports)
{
  const std::string path = File::GetUserPath(D_CONFIG_IDX) + "GCPadNew.ini";
  InputConfig* const config = Pad::GetConfig();

  Common::IniFile ini;
  ini.Load(path);

  for (int i = 0; i < config->GetControllerCount(); ++i)
  {
    ControllerEmu::EmulatedController* const controller = config->GetController(i);
    const bool skipped = static_cast<size_t>(i) < skipped_ports.size() && skipped_ports[i];

    if (!skipped)
    {
      controller->SaveConfig(ini.GetOrCreateSection(controller->GetName()));
    }
    else if (i == 0 && !ini.Exists(controller->GetName()))
    {
      // Nothing has been saved yet. InputConfig::LoadConfig only uses the default mapping if the
      // whole file is missing, so it has to be in the file that we're about to create.
      GCPad default_pad(0);
      default_pad.LoadDefaults(g_controller_interface);
      default_pad.SaveConfig(ini.GetOrCreateSection(controller->GetName()));
    }
  }

  ini.Save(path);
}

extern "C" {

JNIEXPORT jstring JNICALL
Java_org_dolphinemu_dolphinemu_features_input_model_MappingCommon_getExpressionForControl(
    JNIEnv* env, jclass, jstring j_control, jstring j_device, jstring j_default_device)
{
  ciface::Core::DeviceQualifier device_qualifier, default_device_qualifier;
  device_qualifier.FromString(GetJString(env, j_device));
  default_device_qualifier.FromString(GetJString(env, j_default_device));

  return ToJString(env, ciface::MappingCommon::GetExpressionForControl(GetJString(env, j_control),
                                                                       device_qualifier,
                                                                       default_device_qualifier));
}

JNIEXPORT void JNICALL
Java_org_dolphinemu_dolphinemu_features_input_model_MappingCommon_save(JNIEnv* env, jclass,
                                                                       jbooleanArray j_skipped)
{
  jboolean* const skipped = env->GetBooleanArrayElements(j_skipped, nullptr);
  SaveGCPadConfig({skipped, static_cast<size_t>(env->GetArrayLength(j_skipped))});
  env->ReleaseBooleanArrayElements(j_skipped, skipped, JNI_ABORT);

  Pad::GetGBAConfig()->SaveConfig();
  Keyboard::GetConfig()->SaveConfig();
  Wiimote::GetConfig()->SaveConfig();
  HotkeyManagerEmu::GetConfig()->SaveConfig();
  FreeLook::GetInputConfig()->SaveConfig();
}
};
