// Copyright 2018 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#include "jni/AndroidCommon/IDCache.h"

#include <jni.h>

static constexpr jint JNI_VERSION = JNI_VERSION_1_6;

static JavaVM* s_java_vm;

static jclass s_string_class;

static jclass s_native_library_class;
static jmethodID s_get_emulation_activity;
static jmethodID s_display_toast_msg;
static jmethodID s_display_alert_msg;
static jmethodID s_update_touch_pointer;
static jmethodID s_on_title_changed;
static jmethodID s_finish_emulation_activity;

static jclass s_game_file_class;
static jfieldID s_game_file_pointer;
static jmethodID s_game_file_constructor;

static jclass s_game_file_cache_class;
static jfieldID s_game_file_cache_pointer;

static jclass s_netplay_session_class;
static jfieldID s_net_play_ui_callbacks_pointer;
static jfieldID s_net_play_client_pointer;
static jfieldID s_net_play_server_pointer;
static jmethodID s_netplay_on_boot_game;
static jmethodID s_netplay_on_stop_game;
static jmethodID s_netplay_on_connection_lost;
static jmethodID s_netplay_on_connection_error;
static jmethodID s_netplay_on_game_changed;
static jmethodID s_netplay_on_host_input_authority_changed;
static jmethodID s_netplay_on_pad_buffer_changed;
static jmethodID s_netplay_on_chat_message_received;
static jmethodID s_netplay_update;
static jmethodID s_netplay_on_show_chunked_progress_dialog;
static jmethodID s_netplay_on_set_chunked_progress;
static jmethodID s_netplay_on_hide_chunked_progress_dialog;
static jmethodID s_netplay_on_desync;
static jmethodID s_netplay_on_show_game_digest_dialog;
static jmethodID s_netplay_on_set_game_digest_progress;
static jmethodID s_netplay_on_set_game_digest_result;
static jmethodID s_netplay_on_abort_game_digest;
static jmethodID s_netplay_on_traversal_state_changed;

static jclass s_netplay_player_class;
static jmethodID s_netplay_player_constructor;

static jclass s_analytics_class;
static jmethodID s_get_analytics_value;

static jclass s_pair_class;
static jmethodID s_pair_constructor;

static jclass s_hash_map_class;
static jmethodID s_hash_map_init;
static jmethodID s_hash_map_put;

static jclass s_compress_cb_class;
static jmethodID s_compress_cb_run;

static jclass s_content_handler_class;
static jmethodID s_content_handler_open_fd;
static jmethodID s_content_handler_delete;
static jmethodID s_content_handler_get_size_and_is_directory;
static jmethodID s_content_handler_get_display_name;
static jmethodID s_content_handler_get_child_names;
static jmethodID s_content_handler_do_file_search;

static jclass s_network_helper_class;
static jmethodID s_network_helper_get_network_ip_address;
static jmethodID s_network_helper_get_network_prefix_length;
static jmethodID s_network_helper_get_network_gateway;

static jclass s_boolean_supplier_class;
static jmethodID s_boolean_supplier_get;

static jclass s_ar_cheat_class;
static jfieldID s_ar_cheat_pointer;
static jmethodID s_ar_cheat_constructor;

static jclass s_gecko_cheat_class;
static jfieldID s_gecko_cheat_pointer;
static jmethodID s_gecko_cheat_constructor;

static jclass s_patch_cheat_class;
static jfieldID s_patch_cheat_pointer;
static jmethodID s_patch_cheat_constructor;

static jclass s_graphics_mod_group_class;
static jfieldID s_graphics_mod_group_pointer;
static jmethodID s_graphics_mod_group_constructor;

static jclass s_graphics_mod_class;
static jfieldID s_graphics_mod_pointer;
static jmethodID s_graphics_mod_constructor;

static jclass s_riivolution_patches_class;
static jfieldID s_riivolution_patches_pointer;

static jclass s_wii_update_cb_class;
static jmethodID s_wii_update_cb_run;

static jclass s_control_class;
static jfieldID s_control_pointer;
static jmethodID s_control_constructor;

static jclass s_numeric_setting_class;
static jfieldID s_numeric_setting_pointer;
static jmethodID s_numeric_setting_constructor;

static jclass s_control_group_class;
static jfieldID s_control_group_pointer;
static jmethodID s_control_group_constructor;

static jclass s_control_reference_class;
static jfieldID s_control_reference_pointer;
static jmethodID s_control_reference_constructor;

static jclass s_control_group_container_class;
static jfieldID s_control_group_container_pointer;
static jmethodID s_control_group_container_constructor;

static jclass s_emulated_controller_class;
static jfieldID s_emulated_controller_pointer;
static jmethodID s_emulated_controller_constructor;

static jclass s_core_device_class;
static jfieldID s_core_device_pointer;
static jmethodID s_core_device_constructor;

static jclass s_core_device_control_class;
static jfieldID s_core_device_control_pointer;
static jmethodID s_core_device_control_constructor;

static jclass s_input_detector_class;
static jfieldID s_input_detector_pointer;

static jclass s_permission_handler_class;
static jmethodID s_permission_handler_has_record_audio_permission;
static jmethodID s_permission_handler_request_record_audio_permission;

static jmethodID s_runnable_run;

static jclass s_audio_utils_class;
static jmethodID s_audio_utils_get_sample_rate;
static jmethodID s_audio_utils_get_frames_per_buffer;

static jclass s_title_database_class;
static jfieldID s_title_database_pointer;
static jmethodID s_title_database_constructor;

static jclass s_emulation_activity_class;
static jmethodID s_emulation_activity_open_menu;

static jclass s_observer_class;
static jmethodID s_observer_on_changed;

static jclass s_event_hook_lifecycle_observer_class;
static jmethodID s_event_hook_lifecycle_observer_constructor;

static jclass s_double_class;
static jmethodID s_double_constructor;

namespace IDCache
{
JNIEnv* GetEnvForThread()
{
  thread_local static struct OwnedEnv
  {
    OwnedEnv()
    {
      status = s_java_vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6);
      if (status == JNI_EDETACHED)
        s_java_vm->AttachCurrentThread(&env, nullptr);
    }

    ~OwnedEnv()
    {
      if (status == JNI_EDETACHED)
        s_java_vm->DetachCurrentThread();
    }

    int status;
    JNIEnv* env = nullptr;
  } owned;
  return owned.env;
}

jclass GetStringClass()
{
  return s_string_class;
}

jclass GetNativeLibraryClass()
{
  return s_native_library_class;
}

jmethodID GetGetEmulationActivity()
{
  return s_get_emulation_activity;
}

jmethodID GetDisplayToastMsg()
{
  return s_display_toast_msg;
}

jmethodID GetDisplayAlertMsg()
{
  return s_display_alert_msg;
}

jmethodID GetUpdateTouchPointer()
{
  return s_update_touch_pointer;
}

jmethodID GetOnTitleChanged()
{
  return s_on_title_changed;
}

jmethodID GetFinishEmulationActivity()
{
  return s_finish_emulation_activity;
}

jclass GetAnalyticsClass()
{
  return s_analytics_class;
}

jmethodID GetAnalyticsValue()
{
  return s_get_analytics_value;
}

jclass GetGameFileClass()
{
  return s_game_file_class;
}

jfieldID GetGameFilePointer()
{
  return s_game_file_pointer;
}

jmethodID GetGameFileConstructor()
{
  return s_game_file_constructor;
}

jclass GetGameFileCacheClass()
{
  return s_game_file_cache_class;
}

jfieldID GetGameFileCachePointer()
{
  return s_game_file_cache_pointer;
}

jclass GetNetplaySessionClass()
{
  return s_netplay_session_class;
}

jfieldID GetNetPlayUICallbacksPointer()
{
  return s_net_play_ui_callbacks_pointer;
}

jfieldID GetNetPlayClientPointer()
{
  return s_net_play_client_pointer;
}

jfieldID GetNetPlayServerPointer()
{
  return s_net_play_server_pointer;
}

jmethodID GetNetplayOnBootGame()
{
  return s_netplay_on_boot_game;
}

jmethodID GetNetplayOnStopGame()
{
  return s_netplay_on_stop_game;
}

jmethodID GetNetplayOnConnectionLost()
{
  return s_netplay_on_connection_lost;
}

jmethodID GetNetplayOnConnectionError()
{
  return s_netplay_on_connection_error;
}

jmethodID GetNetplayOnGameChanged()
{
  return s_netplay_on_game_changed;
}

jmethodID GetNetplayOnHostInputAuthorityChanged()
{
  return s_netplay_on_host_input_authority_changed;
}

jmethodID GetNetplayOnPadBufferChanged()
{
  return s_netplay_on_pad_buffer_changed;
}

jmethodID GetNetplayOnChatMessageReceived()
{
  return s_netplay_on_chat_message_received;
}

jmethodID GetNetplayUpdate()
{
  return s_netplay_update;
}

jmethodID GetNetplayOnShowChunkedProgressDialog()
{
  return s_netplay_on_show_chunked_progress_dialog;
}

jmethodID GetNetplayOnSetChunkedProgress()
{
  return s_netplay_on_set_chunked_progress;
}

jmethodID GetNetplayOnHideChunkedProgressDialog()
{
  return s_netplay_on_hide_chunked_progress_dialog;
}

jmethodID GetNetplayOnDesync()
{
  return s_netplay_on_desync;
}

jmethodID GetNetplayOnShowGameDigestDialog()
{
  return s_netplay_on_show_game_digest_dialog;
}

jmethodID GetNetplayOnSetGameDigestProgress()
{
  return s_netplay_on_set_game_digest_progress;
}

jmethodID GetNetplayOnSetGameDigestResult()
{
  return s_netplay_on_set_game_digest_result;
}

jmethodID GetNetplayOnAbortGameDigest()
{
  return s_netplay_on_abort_game_digest;
}

jmethodID GetNetplayOnTraversalStateChanged()
{
  return s_netplay_on_traversal_state_changed;
}

jclass GetNetplayPlayerClass()
{
  return s_netplay_player_class;
}

jmethodID GetNetplayPlayerConstructor()
{
  return s_netplay_player_constructor;
}

jclass GetPairClass()
{
  return s_pair_class;
}

jmethodID GetPairConstructor()
{
  return s_pair_constructor;
}

jclass GetHashMapClass()
{
  return s_hash_map_class;
}

jmethodID GetHashMapInit()
{
  return s_hash_map_init;
}

jmethodID GetHashMapPut()
{
  return s_hash_map_put;
}

jclass GetCompressCallbackClass()
{
  return s_compress_cb_class;
}

jmethodID GetCompressCallbackRun()
{
  return s_compress_cb_run;
}

jclass GetContentHandlerClass()
{
  return s_content_handler_class;
}

jmethodID GetContentHandlerOpenFd()
{
  return s_content_handler_open_fd;
}

jmethodID GetContentHandlerDelete()
{
  return s_content_handler_delete;
}

jmethodID GetContentHandlerGetSizeAndIsDirectory()
{
  return s_content_handler_get_size_and_is_directory;
}

jmethodID GetContentHandlerGetDisplayName()
{
  return s_content_handler_get_display_name;
}

jmethodID GetContentHandlerGetChildNames()
{
  return s_content_handler_get_child_names;
}

jmethodID GetContentHandlerDoFileSearch()
{
  return s_content_handler_do_file_search;
}

jclass GetNetworkHelperClass()
{
  return s_network_helper_class;
}

jmethodID GetNetworkHelperGetNetworkIpAddress()
{
  return s_network_helper_get_network_ip_address;
}

jmethodID GetNetworkHelperGetNetworkPrefixLength()
{
  return s_network_helper_get_network_prefix_length;
}

jmethodID GetNetworkHelperGetNetworkGateway()
{
  return s_network_helper_get_network_gateway;
}

jmethodID GetBooleanSupplierGet()
{
  return s_boolean_supplier_get;
}

jclass GetARCheatClass()
{
  return s_ar_cheat_class;
}

jfieldID GetARCheatPointer()
{
  return s_ar_cheat_pointer;
}

jmethodID GetARCheatConstructor()
{
  return s_ar_cheat_constructor;
}

jclass GetGeckoCheatClass()
{
  return s_gecko_cheat_class;
}

jfieldID GetGeckoCheatPointer()
{
  return s_gecko_cheat_pointer;
}

jmethodID GetGeckoCheatConstructor()
{
  return s_gecko_cheat_constructor;
}

jclass GetPatchCheatClass()
{
  return s_patch_cheat_class;
}

jfieldID GetPatchCheatPointer()
{
  return s_patch_cheat_pointer;
}

jmethodID GetPatchCheatConstructor()
{
  return s_patch_cheat_constructor;
}

jclass GetGraphicsModClass()
{
  return s_graphics_mod_class;
}

jfieldID GetGraphicsModPointer()
{
  return s_graphics_mod_pointer;
}

jmethodID GetGraphicsModConstructor()
{
  return s_graphics_mod_constructor;
}

jclass GetGraphicsModGroupClass()
{
  return s_graphics_mod_group_class;
}

jfieldID GetGraphicsModGroupPointer()
{
  return s_graphics_mod_group_pointer;
}

jmethodID GetGraphicsModGroupConstructor()
{
  return s_graphics_mod_group_constructor;
}

jclass GetRiivolutionPatchesClass()
{
  return s_riivolution_patches_class;
}

jfieldID GetRiivolutionPatchesPointer()
{
  return s_riivolution_patches_pointer;
}

jclass GetWiiUpdateCallbackClass()
{
  return s_wii_update_cb_class;
}

jmethodID GetWiiUpdateCallbackFunction()
{
  return s_wii_update_cb_run;
}

jclass GetControlClass()
{
  return s_control_class;
}

jfieldID GetControlPointer()
{
  return s_control_pointer;
}

jmethodID GetControlConstructor()
{
  return s_control_constructor;
}

jclass GetControlGroupClass()
{
  return s_control_group_class;
}

jfieldID GetControlGroupPointer()
{
  return s_control_group_pointer;
}

jmethodID GetControlGroupConstructor()
{
  return s_control_group_constructor;
}

jclass GetControlReferenceClass()
{
  return s_control_reference_class;
}

jfieldID GetControlReferencePointer()
{
  return s_control_reference_pointer;
}

jmethodID GetControlReferenceConstructor()
{
  return s_control_reference_constructor;
}

jclass GetControlGroupContainerClass()
{
  return s_control_group_container_class;
}

jfieldID GetControlGroupContainerPointer()
{
  return s_control_group_container_pointer;
}

jmethodID GetControlGroupContainerConstructor()
{
  return s_control_group_container_constructor;
}

jclass GetEmulatedControllerClass()
{
  return s_emulated_controller_class;
}

jfieldID GetEmulatedControllerPointer()
{
  return s_emulated_controller_pointer;
}

jmethodID GetEmulatedControllerConstructor()
{
  return s_emulated_controller_constructor;
}

jclass GetNumericSettingClass()
{
  return s_numeric_setting_class;
}

jfieldID GetNumericSettingPointer()
{
  return s_numeric_setting_pointer;
}

jmethodID GetNumericSettingConstructor()
{
  return s_numeric_setting_constructor;
}

jclass GetCoreDeviceClass()
{
  return s_core_device_class;
}

jfieldID GetCoreDevicePointer()
{
  return s_core_device_pointer;
}

jmethodID GetCoreDeviceConstructor()
{
  return s_core_device_constructor;
}

jclass GetCoreDeviceControlClass()
{
  return s_core_device_control_class;
}

jfieldID GetCoreDeviceControlPointer()
{
  return s_core_device_control_pointer;
}

jmethodID GetCoreDeviceControlConstructor()
{
  return s_core_device_control_constructor;
}

jclass GetInputDetectorClass()
{
  return s_input_detector_class;
}

jfieldID GetInputDetectorPointer()
{
  return s_input_detector_pointer;
}

jclass GetPermissionHandlerClass()
{
  return s_permission_handler_class;
}

jmethodID GetPermissionHandlerHasRecordAudioPermission()
{
  return s_permission_handler_has_record_audio_permission;
}

jmethodID GetPermissionHandlerRequestRecordAudioPermission()
{
  return s_permission_handler_request_record_audio_permission;
}

jmethodID GetRunnableRun()
{
  return s_runnable_run;
}

jclass GetAudioUtilsClass()
{
  return s_audio_utils_class;
}

jmethodID GetAudioUtilsGetSampleRate()
{
  return s_audio_utils_get_sample_rate;
}

jmethodID GetAudioUtilsGetFramesPerBuffer()
{
  return s_audio_utils_get_frames_per_buffer;
}

jclass GetTitleDatabaseClass()
{
  return s_title_database_class;
}

jfieldID GetTitleDatabasePointer()
{
  return s_title_database_pointer;
}

jmethodID GetTitleDatabaseConstructor()
{
  return s_title_database_constructor;
}

jclass GetEmulationActivityClass()
{
  return s_emulation_activity_class;
}

jmethodID GetEmulationActivityOpenMenu()
{
  return s_emulation_activity_open_menu;
}

jclass GetObserverClass()
{
  return s_observer_class;
}

jmethodID GetObserverOnChanged()
{
  return s_observer_on_changed;
}

jclass GetEventHookLifecycleObserverClass()
{
  return s_event_hook_lifecycle_observer_class;
}

jmethodID GetEventHookLifecycleObserverConstructor()
{
  return s_event_hook_lifecycle_observer_constructor;
}

jclass GetDoubleClass()
{
  return s_double_class;
}

jmethodID GetDoubleConstructor()
{
  return s_double_constructor;
}

}  // namespace IDCache

extern "C" {

JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void* reserved)
{
  s_java_vm = vm;

  JNIEnv* env;
  if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION) != JNI_OK)
    return JNI_ERR;

  const jclass string_class = env->FindClass("java/lang/String");
  s_string_class = reinterpret_cast<jclass>(env->NewGlobalRef(string_class));

  const jclass native_library_class = env->FindClass("org/dolphinemu/dolphinemu/NativeLibrary");
  s_native_library_class = reinterpret_cast<jclass>(env->NewGlobalRef(native_library_class));
  s_get_emulation_activity =
      env->GetStaticMethodID(s_native_library_class, "getEmulationActivity",
                             "()Lorg/dolphinemu/dolphinemu/activities/EmulationActivity;");
  s_display_toast_msg =
      env->GetStaticMethodID(s_native_library_class, "displayToastMsg", "(Ljava/lang/String;Z)V");
  s_display_alert_msg = env->GetStaticMethodID(s_native_library_class, "displayAlertMsg",
                                               "(Ljava/lang/String;Ljava/lang/String;ZZZ)Z");
  s_update_touch_pointer =
      env->GetStaticMethodID(s_native_library_class, "updateTouchPointer", "()V");
  s_on_title_changed = env->GetStaticMethodID(s_native_library_class, "onTitleChanged", "()V");
  s_finish_emulation_activity =
      env->GetStaticMethodID(s_native_library_class, "finishEmulationActivity", "()V");
  env->DeleteLocalRef(native_library_class);

  const jclass game_file_class = env->FindClass("org/dolphinemu/dolphinemu/model/GameFile");
  s_game_file_class = reinterpret_cast<jclass>(env->NewGlobalRef(game_file_class));
  s_game_file_pointer = env->GetFieldID(game_file_class, "pointer", "J");
  s_game_file_constructor = env->GetMethodID(game_file_class, "<init>", "(J)V");
  env->DeleteLocalRef(game_file_class);

  const jclass game_file_cache_class =
      env->FindClass("org/dolphinemu/dolphinemu/model/GameFileCache");
  s_game_file_cache_class = reinterpret_cast<jclass>(env->NewGlobalRef(game_file_cache_class));
  s_game_file_cache_pointer = env->GetFieldID(game_file_cache_class, "pointer", "J");
  env->DeleteLocalRef(game_file_cache_class);

  const jclass netplay_session_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/netplay/NetplaySession");
  s_netplay_session_class = reinterpret_cast<jclass>(env->NewGlobalRef(netplay_session_class));
  s_net_play_ui_callbacks_pointer =
      env->GetFieldID(netplay_session_class, "netPlayUICallbacksPointer", "J");
  s_net_play_client_pointer = env->GetFieldID(netplay_session_class, "netPlayClientPointer", "J");
  s_net_play_server_pointer = env->GetFieldID(netplay_session_class, "netPlayServerPointer", "J");
  s_netplay_on_boot_game =
      env->GetMethodID(netplay_session_class, "onBootGame", "(Ljava/lang/String;J)V");
  s_netplay_on_stop_game = env->GetMethodID(netplay_session_class, "onStopGame", "()V");
  s_netplay_on_connection_lost = env->GetMethodID(netplay_session_class, "onConnectionLost", "()V");
  s_netplay_on_connection_error =
      env->GetMethodID(netplay_session_class, "onConnectionError", "(Ljava/lang/String;)V");
  s_netplay_on_game_changed =
      env->GetMethodID(netplay_session_class, "onGameChanged", "(Ljava/lang/String;)V");
  s_netplay_on_host_input_authority_changed =
      env->GetMethodID(netplay_session_class, "onHostInputAuthorityChanged", "(Z)V");
  s_netplay_on_pad_buffer_changed =
      env->GetMethodID(netplay_session_class, "onPadBufferChanged", "(I)V");
  s_netplay_on_chat_message_received =
      env->GetMethodID(netplay_session_class, "onChatMessageReceived", "(Ljava/lang/String;)V");
  s_netplay_update =
      env->GetMethodID(netplay_session_class, "onUpdate",
                       "([Lorg/dolphinemu/dolphinemu/features/netplay/model/Player;)V");
  s_netplay_on_show_chunked_progress_dialog = env->GetMethodID(
      netplay_session_class, "onShowChunkedProgressDialog", "(Ljava/lang/String;J[I)V");
  s_netplay_on_set_chunked_progress =
      env->GetMethodID(netplay_session_class, "onSetChunkedProgress", "(IJ)V");
  s_netplay_on_hide_chunked_progress_dialog =
      env->GetMethodID(netplay_session_class, "onHideChunkedProgressDialog", "()V");
  s_netplay_on_desync =
      env->GetMethodID(netplay_session_class, "onDesync", "(ILjava/lang/String;)V");
  s_netplay_on_show_game_digest_dialog =
      env->GetMethodID(netplay_session_class, "onShowGameDigestDialog", "(Ljava/lang/String;)V");
  s_netplay_on_set_game_digest_progress =
      env->GetMethodID(netplay_session_class, "onSetGameDigestProgress", "(II)V");
  s_netplay_on_set_game_digest_result =
      env->GetMethodID(netplay_session_class, "onSetGameDigestResult", "(ILjava/lang/String;)V");
  s_netplay_on_abort_game_digest =
      env->GetMethodID(netplay_session_class, "onAbortGameDigest", "()V");
  s_netplay_on_traversal_state_changed =
      env->GetMethodID(netplay_session_class, "onTraversalStateChanged",
                       "(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V");
  env->DeleteLocalRef(netplay_session_class);

  const jclass netplay_player_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/netplay/model/Player");
  s_netplay_player_class = reinterpret_cast<jclass>(env->NewGlobalRef(netplay_player_class));
  s_netplay_player_constructor =
      env->GetMethodID(netplay_player_class, "<init>",
                       "(ILjava/lang/String;Ljava/lang/String;IZLjava/lang/String;)V");
  env->DeleteLocalRef(netplay_player_class);

  const jclass analytics_class = env->FindClass("org/dolphinemu/dolphinemu/utils/Analytics");
  s_analytics_class = reinterpret_cast<jclass>(env->NewGlobalRef(analytics_class));
  s_get_analytics_value = env->GetStaticMethodID(s_analytics_class, "getValue",
                                                 "(Ljava/lang/String;)Ljava/lang/String;");
  env->DeleteLocalRef(analytics_class);

  const jclass pair_class = env->FindClass("androidx/core/util/Pair");
  s_pair_class = reinterpret_cast<jclass>(env->NewGlobalRef(pair_class));
  s_pair_constructor =
      env->GetMethodID(s_pair_class, "<init>", "(Ljava/lang/Object;Ljava/lang/Object;)V");
  env->DeleteLocalRef(pair_class);

  const jclass hash_map_class = env->FindClass("java/util/HashMap");
  s_hash_map_class = reinterpret_cast<jclass>(env->NewGlobalRef(hash_map_class));
  s_hash_map_init = env->GetMethodID(s_hash_map_class, "<init>", "(I)V");
  s_hash_map_put = env->GetMethodID(s_hash_map_class, "put",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
  env->DeleteLocalRef(hash_map_class);

  const jclass compress_cb_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/CompressCallback");
  s_compress_cb_class = reinterpret_cast<jclass>(env->NewGlobalRef(compress_cb_class));
  s_compress_cb_run = env->GetMethodID(s_compress_cb_class, "run", "(Ljava/lang/String;F)Z");
  env->DeleteLocalRef(compress_cb_class);

  const jclass content_handler_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/ContentHandler");
  s_content_handler_class = reinterpret_cast<jclass>(env->NewGlobalRef(content_handler_class));
  s_content_handler_open_fd = env->GetStaticMethodID(s_content_handler_class, "openFd",
                                                     "(Ljava/lang/String;Ljava/lang/String;)I");
  s_content_handler_delete =
      env->GetStaticMethodID(s_content_handler_class, "delete", "(Ljava/lang/String;)Z");
  s_content_handler_get_size_and_is_directory = env->GetStaticMethodID(
      s_content_handler_class, "getSizeAndIsDirectory", "(Ljava/lang/String;)J");
  s_content_handler_get_display_name = env->GetStaticMethodID(
      s_content_handler_class, "getDisplayName", "(Ljava/lang/String;)Ljava/lang/String;");
  s_content_handler_get_child_names = env->GetStaticMethodID(
      s_content_handler_class, "getChildNames", "(Ljava/lang/String;Z)[Ljava/lang/String;");
  s_content_handler_do_file_search =
      env->GetStaticMethodID(s_content_handler_class, "doFileSearch",
                             "(Ljava/lang/String;[Ljava/lang/String;Z)[Ljava/lang/String;");
  env->DeleteLocalRef(content_handler_class);

  const jclass network_helper_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/NetworkHelper");
  s_network_helper_class = reinterpret_cast<jclass>(env->NewGlobalRef(network_helper_class));
  s_network_helper_get_network_ip_address =
      env->GetStaticMethodID(s_network_helper_class, "getNetworkIpAddress", "()I");
  s_network_helper_get_network_prefix_length =
      env->GetStaticMethodID(s_network_helper_class, "getNetworkPrefixLength", "()I");
  s_network_helper_get_network_gateway =
      env->GetStaticMethodID(s_network_helper_class, "getNetworkGateway", "()I");
  env->DeleteLocalRef(network_helper_class);

  const jclass boolean_supplier_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/BooleanSupplier");
  s_boolean_supplier_class = reinterpret_cast<jclass>(env->NewGlobalRef(boolean_supplier_class));
  s_boolean_supplier_get = env->GetMethodID(s_boolean_supplier_class, "get", "()Z");
  env->DeleteLocalRef(boolean_supplier_class);

  const jclass ar_cheat_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/cheats/model/ARCheat");
  s_ar_cheat_class = reinterpret_cast<jclass>(env->NewGlobalRef(ar_cheat_class));
  s_ar_cheat_pointer = env->GetFieldID(ar_cheat_class, "pointer", "J");
  s_ar_cheat_constructor = env->GetMethodID(ar_cheat_class, "<init>", "(J)V");
  env->DeleteLocalRef(ar_cheat_class);

  const jclass gecko_cheat_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/cheats/model/GeckoCheat");
  s_gecko_cheat_class = reinterpret_cast<jclass>(env->NewGlobalRef(gecko_cheat_class));
  s_gecko_cheat_pointer = env->GetFieldID(gecko_cheat_class, "mPointer", "J");
  s_gecko_cheat_constructor = env->GetMethodID(gecko_cheat_class, "<init>", "(J)V");
  env->DeleteLocalRef(gecko_cheat_class);

  const jclass patch_cheat_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/cheats/model/PatchCheat");
  s_patch_cheat_class = reinterpret_cast<jclass>(env->NewGlobalRef(patch_cheat_class));
  s_patch_cheat_pointer = env->GetFieldID(patch_cheat_class, "pointer", "J");
  s_patch_cheat_constructor = env->GetMethodID(patch_cheat_class, "<init>", "(J)V");
  env->DeleteLocalRef(patch_cheat_class);

  const jclass graphics_mod_group_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/cheats/model/GraphicsModGroup");
  s_graphics_mod_group_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(graphics_mod_group_class));
  s_graphics_mod_group_pointer = env->GetFieldID(graphics_mod_group_class, "pointer", "J");
  s_graphics_mod_group_constructor = env->GetMethodID(graphics_mod_group_class, "<init>", "(J)V");
  env->DeleteLocalRef(graphics_mod_group_class);

  const jclass graphics_mod_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/cheats/model/GraphicsMod");
  s_graphics_mod_class = reinterpret_cast<jclass>(env->NewGlobalRef(graphics_mod_class));
  s_graphics_mod_pointer = env->GetFieldID(graphics_mod_class, "pointer", "J");
  s_graphics_mod_constructor =
      env->GetMethodID(graphics_mod_class, "<init>",
                       "(JLorg/dolphinemu/dolphinemu/features/cheats/model/GraphicsModGroup;)V");
  env->DeleteLocalRef(graphics_mod_class);

  const jclass riivolution_patches_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/riivolution/model/RiivolutionPatches");
  s_riivolution_patches_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(riivolution_patches_class));
  s_riivolution_patches_pointer = env->GetFieldID(riivolution_patches_class, "pointer", "J");
  env->DeleteLocalRef(riivolution_patches_class);

  const jclass wii_update_cb_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/WiiUpdateCallback");
  s_wii_update_cb_class = reinterpret_cast<jclass>(env->NewGlobalRef(wii_update_cb_class));
  s_wii_update_cb_run = env->GetMethodID(s_wii_update_cb_class, "run", "(IIJ)Z");
  env->DeleteLocalRef(wii_update_cb_class);

  const jclass control_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/controlleremu/Control");
  s_control_class = reinterpret_cast<jclass>(env->NewGlobalRef(control_class));
  s_control_pointer = env->GetFieldID(control_class, "pointer", "J");
  s_control_constructor = env->GetMethodID(control_class, "<init>", "(J)V");
  env->DeleteLocalRef(control_class);

  const jclass control_group_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/controlleremu/ControlGroup");
  s_control_group_class = reinterpret_cast<jclass>(env->NewGlobalRef(control_group_class));
  s_control_group_pointer = env->GetFieldID(control_group_class, "pointer", "J");
  s_control_group_constructor = env->GetMethodID(control_group_class, "<init>", "(J)V");
  env->DeleteLocalRef(control_group_class);

  const jclass control_reference_class = env->FindClass(
      "org/dolphinemu/dolphinemu/features/input/model/controlleremu/ControlReference");
  s_control_reference_class = reinterpret_cast<jclass>(env->NewGlobalRef(control_reference_class));
  s_control_reference_pointer = env->GetFieldID(control_reference_class, "pointer", "J");
  s_control_reference_constructor = env->GetMethodID(control_reference_class, "<init>", "(J)V");
  env->DeleteLocalRef(control_reference_class);

  const jclass control_group_container_class = env->FindClass(
      "org/dolphinemu/dolphinemu/features/input/model/controlleremu/ControlGroupContainer");
  s_control_group_container_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(control_group_container_class));
  s_control_group_container_pointer =
      env->GetFieldID(control_group_container_class, "pointer", "J");
  s_control_group_container_constructor =
      env->GetMethodID(control_group_container_class, "<init>", "(J)V");
  env->DeleteLocalRef(control_group_container_class);

  const jclass emulated_controller_class = env->FindClass(
      "org/dolphinemu/dolphinemu/features/input/model/controlleremu/EmulatedController");
  s_emulated_controller_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(emulated_controller_class));
  s_emulated_controller_pointer = env->GetFieldID(emulated_controller_class, "pointer", "J");
  s_emulated_controller_constructor = env->GetMethodID(emulated_controller_class, "<init>", "(J)V");
  env->DeleteLocalRef(emulated_controller_class);

  const jclass numeric_setting_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/controlleremu/NumericSetting");
  s_numeric_setting_class = reinterpret_cast<jclass>(env->NewGlobalRef(numeric_setting_class));
  s_numeric_setting_pointer = env->GetFieldID(numeric_setting_class, "pointer", "J");
  s_numeric_setting_constructor = env->GetMethodID(numeric_setting_class, "<init>", "(J)V");
  env->DeleteLocalRef(numeric_setting_class);

  const jclass core_device_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/CoreDevice");
  s_core_device_class = reinterpret_cast<jclass>(env->NewGlobalRef(core_device_class));
  s_core_device_pointer = env->GetFieldID(core_device_class, "pointer", "J");
  s_core_device_constructor = env->GetMethodID(core_device_class, "<init>", "(J)V");
  env->DeleteLocalRef(core_device_class);

  const jclass core_device_control_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/CoreDevice$Control");
  s_core_device_control_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(core_device_control_class));
  s_core_device_control_pointer = env->GetFieldID(core_device_control_class, "pointer", "J");
  s_core_device_control_constructor =
      env->GetMethodID(core_device_control_class, "<init>",
                       "(Lorg/dolphinemu/dolphinemu/features/input/model/CoreDevice;J)V");
  env->DeleteLocalRef(core_device_control_class);

  const jclass input_detector_class =
      env->FindClass("org/dolphinemu/dolphinemu/features/input/model/InputDetector");
  s_input_detector_class = reinterpret_cast<jclass>(env->NewGlobalRef(input_detector_class));
  s_input_detector_pointer = env->GetFieldID(input_detector_class, "pointer", "J");
  env->DeleteLocalRef(input_detector_class);

  const jclass permission_handler_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/PermissionsHandler");
  s_permission_handler_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(permission_handler_class));
  s_permission_handler_has_record_audio_permission = env->GetStaticMethodID(
      permission_handler_class, "hasRecordAudioPermission", "(Landroid/content/Context;)Z");
  s_permission_handler_request_record_audio_permission = env->GetStaticMethodID(
      permission_handler_class, "requestRecordAudioPermission", "(Landroid/app/Activity;)V");
  env->DeleteLocalRef(permission_handler_class);

  const jclass runnable_class = env->FindClass("java/lang/Runnable");
  s_runnable_run = env->GetMethodID(runnable_class, "run", "()V");
  env->DeleteLocalRef(runnable_class);

  const jclass audio_utils_class = env->FindClass("org/dolphinemu/dolphinemu/utils/AudioUtils");
  s_audio_utils_class = reinterpret_cast<jclass>(env->NewGlobalRef(audio_utils_class));
  s_audio_utils_get_sample_rate = env->GetStaticMethodID(audio_utils_class, "getSampleRate", "()I");
  s_audio_utils_get_frames_per_buffer =
      env->GetStaticMethodID(audio_utils_class, "getFramesPerBuffer", "()I");
  env->DeleteLocalRef(audio_utils_class);

  const jclass title_database_class =
      env->FindClass("org/dolphinemu/dolphinemu/model/TitleDatabase");
  s_title_database_class = reinterpret_cast<jclass>(env->NewGlobalRef(title_database_class));
  s_title_database_pointer = env->GetFieldID(title_database_class, "pointer", "J");
  s_title_database_constructor = env->GetMethodID(title_database_class, "<init>", "(J)V");
  env->DeleteLocalRef(title_database_class);

  const jclass emulation_activity_class =
      env->FindClass("org/dolphinemu/dolphinemu/activities/EmulationActivity");
  s_emulation_activity_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(emulation_activity_class));
  s_emulation_activity_open_menu = env->GetMethodID(emulation_activity_class, "openMenu", "()V");
  env->DeleteLocalRef(emulation_activity_class);

  const jclass observer_class = env->FindClass("androidx/lifecycle/Observer");
  s_observer_class = reinterpret_cast<jclass>(env->NewGlobalRef(observer_class));
  s_observer_on_changed = env->GetMethodID(observer_class, "onChanged", "(Ljava/lang/Object;)V");
  env->DeleteLocalRef(observer_class);

  const jclass event_hook_lifecycle_observer_class =
      env->FindClass("org/dolphinemu/dolphinemu/utils/EventHookLifecycleObserver");
  s_event_hook_lifecycle_observer_class =
      reinterpret_cast<jclass>(env->NewGlobalRef(event_hook_lifecycle_observer_class));
  s_event_hook_lifecycle_observer_constructor = env->GetMethodID(
      event_hook_lifecycle_observer_class, "<init>", "(Landroidx/lifecycle/LifecycleOwner;JJ)V");
  env->DeleteLocalRef(event_hook_lifecycle_observer_class);

  const jclass double_class = env->FindClass("java/lang/Double");
  s_double_class = reinterpret_cast<jclass>(env->NewGlobalRef(double_class));
  s_double_constructor = env->GetMethodID(double_class, "<init>", "(D)V");
  env->DeleteLocalRef(double_class);

  return JNI_VERSION;
}

JNIEXPORT void JNI_OnUnload(JavaVM* vm, void* reserved)
{
  JNIEnv* env;
  if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION) != JNI_OK)
    return;

  env->DeleteGlobalRef(s_native_library_class);
  env->DeleteGlobalRef(s_game_file_class);
  env->DeleteGlobalRef(s_game_file_cache_class);
  env->DeleteGlobalRef(s_netplay_session_class);
  env->DeleteGlobalRef(s_netplay_player_class);
  env->DeleteGlobalRef(s_analytics_class);
  env->DeleteGlobalRef(s_pair_class);
  env->DeleteGlobalRef(s_hash_map_class);
  env->DeleteGlobalRef(s_compress_cb_class);
  env->DeleteGlobalRef(s_content_handler_class);
  env->DeleteGlobalRef(s_network_helper_class);
  env->DeleteGlobalRef(s_boolean_supplier_class);
  env->DeleteGlobalRef(s_ar_cheat_class);
  env->DeleteGlobalRef(s_gecko_cheat_class);
  env->DeleteGlobalRef(s_patch_cheat_class);
  env->DeleteGlobalRef(s_graphics_mod_group_class);
  env->DeleteGlobalRef(s_graphics_mod_class);
  env->DeleteGlobalRef(s_riivolution_patches_class);
  env->DeleteGlobalRef(s_wii_update_cb_class);
  env->DeleteGlobalRef(s_control_class);
  env->DeleteGlobalRef(s_control_group_class);
  env->DeleteGlobalRef(s_control_reference_class);
  env->DeleteGlobalRef(s_control_group_container_class);
  env->DeleteGlobalRef(s_emulated_controller_class);
  env->DeleteGlobalRef(s_numeric_setting_class);
  env->DeleteGlobalRef(s_core_device_class);
  env->DeleteGlobalRef(s_core_device_control_class);
  env->DeleteGlobalRef(s_input_detector_class);
  env->DeleteGlobalRef(s_permission_handler_class);
  env->DeleteGlobalRef(s_audio_utils_class);
  env->DeleteGlobalRef(s_title_database_class);
  env->DeleteGlobalRef(s_emulation_activity_class);
  env->DeleteGlobalRef(s_observer_class);
  env->DeleteGlobalRef(s_event_hook_lifecycle_observer_class);
  env->DeleteGlobalRef(s_double_class);
}
}
