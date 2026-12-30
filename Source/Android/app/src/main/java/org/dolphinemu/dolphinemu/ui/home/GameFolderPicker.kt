// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import android.app.Activity
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import org.dolphinemu.dolphinemu.model.GameFileCache
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.ContentHandler
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.FileBrowserHelper

class GameFolderPicker(
    private val activity: FragmentActivity,
    private val onCancelled: () -> Unit = {},
) {
    private val requestFolder = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val intent = result.data
        if (result.resultCode == Activity.RESULT_OK && intent != null) {
            AfterDirectoryInitializationRunner().runWithLifecycle(activity) {
                onDirectorySelected(intent)
            }
        } else {
            onCancelled()
        }
    }

    fun launch() {
        val intent = if (DirectoryInitialization.preferOldFolderPicker(activity)) {
            FileBrowserHelper.createDirectoryPickerIntent(activity, FileBrowserHelper.GAME_EXTENSIONS,)
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        }
        requestFolder.launch(intent)
    }

    private fun onDirectorySelected(result: Intent) {
        val path = if (DirectoryInitialization.preferOldFolderPicker(activity)) {
            FileBrowserHelper.getSelectedPath(result)
        } else {
            var uri = result.data!!

            val recursive = BooleanSetting.MAIN_RECURSIVE_ISO_PATHS.boolean
            val childNames = ContentHandler.getChildNames(uri, recursive)
            val hasGames = childNames.any {
                FileBrowserHelper.GAME_EXTENSIONS.contains(FileBrowserHelper.getExtension(it, false))
            }
            if (!hasGames) {
                showNoGamesWarning()
            }

            val canonicalizedUri = activity.contentResolver.canonicalize(uri)
            if (canonicalizedUri != null) {
                uri = canonicalizedUri
            }

            val takeFlags = result.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
            activity.contentResolver.takePersistableUriPermission(uri, takeFlags)

            uri.toString()
        }

        if (path != null) {
            GameFileCache.addGameFolder(path)
            GameFileCacheManager.startRescan()
        }
    }

    private fun showNoGamesWarning() {
        MaterialAlertDialogBuilder(activity)
            .setMessage(
                activity.getString(
                    R.string.wrong_file_extension_in_directory,
                    FileBrowserHelper.setToSortedDelimitedString(FileBrowserHelper.GAME_EXTENSIONS)
                )
            )
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
}
