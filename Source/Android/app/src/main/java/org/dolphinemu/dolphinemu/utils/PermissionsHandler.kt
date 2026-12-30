// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.utils

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.net.Uri
import android.provider.Settings
import androidx.annotation.Keep
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.dolphinemu.dolphinemu.DolphinApplication
import org.dolphinemu.dolphinemu.NativeLibrary
import org.dolphinemu.dolphinemu.R

object PermissionsHandler {
    const val REQUEST_CODE_WRITE_PERMISSION = 500
    const val REQUEST_CODE_RECORD_AUDIO = 501

    private var writePermissionDenied = false

    @JvmStatic
    fun requestWritePermission(activity: FragmentActivity) {
        activity.requestPermissions(
            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_CODE_WRITE_PERMISSION
        )
    }

    @JvmStatic
    fun hasWriteAccess(context: Context): Boolean {
        if (!isExternalStorageLegacy()) {
            return false
        }

        val hasWritePermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        return hasWritePermission == PackageManager.PERMISSION_GRANTED
    }

    @JvmStatic
    fun isExternalStorageLegacy(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || Environment.isExternalStorageLegacy()
    }

    /**
     * Returns whether the app can browse and select arbitrary directories on shared storage.
     * On Android 11 and newer, this is also possible with the special all-files access permission.
     */
    @JvmStatic
    fun canChangeDirectoryPaths(): Boolean {
        return isExternalStorageLegacy() ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager())
    }

    @JvmStatic
    fun openAllFilesAccessSettings(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return

        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${activity.packageName}")
        }
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    @JvmStatic
    fun setWritePermissionDenied() {
        writePermissionDenied = true
    }

    @JvmStatic
    fun isWritePermissionDenied(): Boolean {
        return writePermissionDenied
    }

    @JvmStatic
    @Keep
    fun hasRecordAudioPermission(context: Context?): Boolean {
        val nonNullContext = context ?: DolphinApplication.getAppContext()
        val hasRecordPermission =
            ContextCompat.checkSelfPermission(nonNullContext, Manifest.permission.RECORD_AUDIO)
        return hasRecordPermission == PackageManager.PERMISSION_GRANTED
    }

    @JvmStatic
    @Keep
    fun requestRecordAudioPermission(activity: Activity?) {
        val targetActivity = activity ?: DolphinApplication.getAppActivity()!!
        if (activity == null) {
            // Calling from C++ code
            // Since the emulation (and cubeb) has already started, enabling the microphone permission
            // now might require restarting the game to be effective. Warn the user about it.
            NativeLibrary.displayAlertMsg(
                targetActivity.getString(R.string.wii_speak_permission_warning),
                targetActivity.getString(R.string.wii_speak_permission_warning_description),
                false,
                true,
                false
            )
        }

        targetActivity.requestPermissions(
            arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_CODE_RECORD_AUDIO
        )
    }
}
