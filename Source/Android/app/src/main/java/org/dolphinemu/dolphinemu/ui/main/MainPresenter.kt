// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.main

import android.content.DialogInterface
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.dolphinemu.dolphinemu.BuildConfig
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.features.nandimport.ui.NandImportProgressBarDialogFragment
import org.dolphinemu.dolphinemu.features.nandimport.ui.NandImportViewModel
import org.dolphinemu.dolphinemu.features.settings.ui.MenuTag
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemMenuNotInstalledDialogFragment
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemUpdateProgressBarDialogFragment
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemUpdateViewModel
import org.dolphinemu.dolphinemu.features.netplay.ui.NetplaySetupActivity
import org.dolphinemu.dolphinemu.fragments.AboutDialogFragment
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.home.GameFolderPicker
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.BooleanSupplier
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.FileBrowserHelper
import org.dolphinemu.dolphinemu.utils.PermissionsHandler
import org.dolphinemu.dolphinemu.utils.ThreadUtil
import org.dolphinemu.dolphinemu.utils.WiiUtils
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

class MainPresenter(private val mainView: MainView, private val activity: FragmentActivity) {
    private val gameFolderPicker = GameFolderPicker(activity, ::skipRescanningLibrary)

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

    private val requestWadFile = activity.registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            FileBrowserHelper.runAfterExtensionCheck(
                activity, uri, FileBrowserHelper.WAD_EXTENSION
            ) { installWAD(uri.toString()) }
        } else {
            skipRescanningLibrary()
        }
    }

    private val requestWiiSaveFile = activity.registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            FileBrowserHelper.runAfterExtensionCheck(
                activity, uri, FileBrowserHelper.BIN_EXTENSION
            ) { importWiiSave(uri.toString()) }
        } else {
            skipRescanningLibrary()
        }
    }

    private val requestNandBinFile = activity.registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            FileBrowserHelper.runAfterExtensionCheck(
                activity, uri, FileBrowserHelper.BIN_EXTENSION
            ) { importNANDBin(uri.toString()) }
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
            launchWiiSystemMenu()
            true
        }

        R.id.menu_online_system_update -> {
            AfterDirectoryInitializationRunner().runWithLifecycle(activity) { launchOnlineUpdate() }
            true
        }

        R.id.menu_install_wad -> {
            AfterDirectoryInitializationRunner().runWithLifecycle(
                activity
            ) { requestWadFile.launch("*/*") }
            true
        }

        R.id.menu_import_wii_save -> {
            AfterDirectoryInitializationRunner().runWithLifecycle(
                activity
            ) { requestWiiSaveFile.launch("*/*") }
            true
        }

        R.id.menu_import_nand_backup -> {
            AfterDirectoryInitializationRunner().runWithLifecycle(
                activity
            ) { requestNandBinFile.launch("*/*") }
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

    fun installWAD(path: String?) {
        ThreadUtil.runOnThreadAndShowResult(
            activity, R.string.import_in_progress, 0, {
                val success = WiiUtils.installWAD(path!!)
                val message =
                    if (success) R.string.wad_install_success else R.string.wad_install_failure
                activity.getString(message)
            })
    }

    fun importWiiSave(path: String?) {
        ThreadUtil.runOnThreadAndShowResult(
            activity, R.string.import_in_progress, 0, {
                val canOverwrite = BooleanSupplier {
                    val latch = CountDownLatch(1)
                    val decision = AtomicReference<Boolean>()
                    activity.runOnUiThread {
                        MaterialAlertDialogBuilder(activity).setMessage(R.string.wii_save_exists)
                            .setCancelable(false)
                            .setPositiveButton(R.string.yes) { _: DialogInterface?, _: Int ->
                                decision.set(true)
                                latch.countDown()
                            }.setNegativeButton(R.string.no) { _: DialogInterface?, _: Int ->
                                decision.set(false)
                                latch.countDown()
                            }.show()
                    }
                    try {
                        latch.await()
                    } catch (e: InterruptedException) {
                        throw RuntimeException(e)
                    }
                    decision.get() ?: false
                }

                val message: Int = when (WiiUtils.importWiiSave(path!!, canOverwrite)) {
                    WiiUtils.RESULT_SUCCESS -> R.string.wii_save_import_success
                    WiiUtils.RESULT_CORRUPTED_SOURCE -> R.string.wii_save_import_corruped_source
                    WiiUtils.RESULT_TITLE_MISSING -> R.string.wii_save_import_title_missing
                    WiiUtils.RESULT_CANCELLED -> return@runOnThreadAndShowResult null
                    else -> R.string.wii_save_import_error
                }
                activity.resources.getString(message)
            })
    }

    fun importNANDBin(path: String?) {
        MaterialAlertDialogBuilder(activity).setMessage(R.string.nand_import_warning)
            .setNegativeButton(R.string.no) { dialog: DialogInterface, _: Int -> dialog.dismiss() }
            .setPositiveButton(R.string.yes) { dialog: DialogInterface, _: Int ->
                dialog.dismiss()
                val viewModel = ViewModelProvider(activity)[NandImportViewModel::class.java]
                viewModel.path = path!!
                val progressBarFragment = NandImportProgressBarDialogFragment()
                progressBarFragment.show(
                    activity.supportFragmentManager, NandImportProgressBarDialogFragment.TAG
                )
            }.show()
    }

    private fun launchOnlineUpdate() {
        if (WiiUtils.isSystemMenuInstalled()) {
            val viewModel = ViewModelProvider(activity)[SystemUpdateViewModel::class.java]
            viewModel.prepareOnlineUpdate(-1)
            launchUpdateProgressBarFragment(activity)
        } else {
            SystemMenuNotInstalledDialogFragment().show(
                activity.supportFragmentManager, SystemMenuNotInstalledDialogFragment.TAG
            )
        }
    }

    private fun launchWiiSystemMenu() {
        AfterDirectoryInitializationRunner().runWithLifecycle(activity) {
            if (WiiUtils.isSystemMenuInstalled()) {
                EmulationActivity.launchSystemMenu(activity)
            } else {
                SystemMenuNotInstalledDialogFragment().show(
                    activity.supportFragmentManager, SystemMenuNotInstalledDialogFragment.TAG
                )
            }
        }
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

        @JvmStatic
        fun launchDiscUpdate(path: String, activity: FragmentActivity) {
            val viewModel = ViewModelProvider(activity)[SystemUpdateViewModel::class.java]
            viewModel.prepareDiscUpdate(path)
            launchUpdateProgressBarFragment(activity)
        }

        private fun launchUpdateProgressBarFragment(activity: FragmentActivity) {
            val progressBarFragment = SystemUpdateProgressBarDialogFragment()
            progressBarFragment.show(
                activity.supportFragmentManager, SystemUpdateProgressBarDialogFragment.TAG
            )
            progressBarFragment.isCancelable = false
        }
    }
}
