// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.main

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Observer
import org.dolphinemu.dolphinemu.BuildConfig
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.features.netplay.ui.NetplaySetupActivity
import org.dolphinemu.dolphinemu.features.settings.ui.MenuTag
import org.dolphinemu.dolphinemu.fragments.AboutDialogFragment
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.home.GameFolderPicker
import org.dolphinemu.dolphinemu.ui.home.WiiSystemAction
import org.dolphinemu.dolphinemu.ui.home.WiiSystemActions
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.FileBrowserHelper
import org.dolphinemu.dolphinemu.utils.PermissionsHandler

class MainPresenter(private val mainView: MainView, private val activity: FragmentActivity) {
    private val gameFolderPicker = GameFolderPicker(activity, ::skipRescanningLibrary)
    private val wiiSystemActions = WiiSystemActions(activity, ::skipRescanningLibrary)

    private val requestGameFile = activity.registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            FileBrowserHelper.runAfterExtensionCheck(
                activity, uri, FileBrowserHelper.GAME_LIKE_EXTENSIONS
            ) { EmulationActivity.launch(activity, uri.toString(), false) }
        } else {
            skipRescanningLibrary()
        }
    }

    fun onCreate() {
        // Ask the user to grant write permission if relevant and not already granted
        if (DirectoryInitialization.isWaitingForWriteAccess(activity)) {
            PermissionsHandler.requestWritePermission(activity)
        }

        val versionName = BuildConfig.VERSION_NAME
        mainView.setVersionString(versionName)

        GameFileCacheManager.getGameFiles().observe(activity) { mainView.showGames() }
        val refreshObserver =
            Observer<Boolean> { _: Boolean? -> mainView.setRefreshing(GameFileCacheManager.isLoadingOrRescanning()) }
        GameFileCacheManager.isLoading().observe(activity, refreshObserver)
        GameFileCacheManager.isRescanning().observe(activity, refreshObserver)
    }

    fun launchFileListActivity() {
        gameFolderPicker.launch()
    }

    fun handleOptionSelection(itemId: Int, activity: ComponentActivity): Boolean = when (itemId) {
        R.id.menu_settings -> {
            mainView.launchSettingsActivity(MenuTag.SETTINGS)
            true
        }

        R.id.menu_grid_options -> {
            mainView.showGridOptions()
            true
        }

        R.id.menu_refresh -> {
            mainView.setRefreshing(true)
            GameFileCacheManager.startRescan()
            true
        }

        R.id.button_add_directory -> {
            AfterDirectoryInitializationRunner().runWithLifecycle(activity) { gameFolderPicker.launch() }
            true
        }

        R.id.menu_open_file -> {
            requestGameFile.launch("*/*")
            true
        }

        R.id.menu_load_wii_system_menu -> {
            wiiSystemActions.launch(WiiSystemAction.LoadSystemMenu)
            true
        }

        R.id.menu_online_system_update -> {
            wiiSystemActions.launch(WiiSystemAction.OnlineSystemUpdate)
            true
        }

        R.id.menu_install_wad -> {
            wiiSystemActions.launch(WiiSystemAction.InstallWad)
            true
        }

        R.id.menu_import_wii_save -> {
            wiiSystemActions.launch(WiiSystemAction.ImportWiiSave)
            true
        }

        R.id.menu_import_nand_backup -> {
            wiiSystemActions.launch(WiiSystemAction.ImportNandBackup)
            true
        }

        R.id.menu_netplay -> {
            NetplaySetupActivity.launch(activity)
            true
        }

        R.id.menu_about -> {
            showAboutDialog()
            false
        }

        else -> false
    }

    fun onResume() {
        if (shouldRescanLibrary) {
            GameFileCacheManager.startRescan()
        }

        shouldRescanLibrary = true
    }

    private fun showAboutDialog() {
        AboutDialogFragment().show(activity.supportFragmentManager, AboutDialogFragment.TAG)
    }

    companion object {
        private var shouldRescanLibrary = true

        @JvmStatic
        fun skipRescanningLibrary() {
            shouldRescanLibrary = false
        }
    }
}
