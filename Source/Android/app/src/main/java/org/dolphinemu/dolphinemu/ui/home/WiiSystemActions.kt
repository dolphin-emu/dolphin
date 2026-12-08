// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.features.nandimport.ui.NandImportProgressBarDialogFragment
import org.dolphinemu.dolphinemu.features.nandimport.ui.NandImportViewModel
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemMenuNotInstalledDialogFragment
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemUpdateProgressBarDialogFragment
import org.dolphinemu.dolphinemu.features.sysupdate.ui.SystemUpdateViewModel
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.BooleanSupplier
import org.dolphinemu.dolphinemu.utils.FileBrowserHelper
import org.dolphinemu.dolphinemu.utils.ThreadUtil
import org.dolphinemu.dolphinemu.utils.WiiUtils
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

class WiiSystemActions(
    private val activity: FragmentActivity,
    private val onPickerCancelled: () -> Unit = {},
) {
    private val requestWadFile = registerFilePicker(FileBrowserHelper.WAD_EXTENSION, ::installWad)
    private val requestWiiSaveFile = registerFilePicker(FileBrowserHelper.BIN_EXTENSION, ::importWiiSave)
    private val requestNandBinFile = registerFilePicker(FileBrowserHelper.BIN_EXTENSION, ::importNandBackup)

    fun launch(action: WiiSystemAction) {
        AfterDirectoryInitializationRunner().runWithLifecycle(activity) {
            when (action) {
                WiiSystemAction.LoadSystemMenu -> launchSystemMenu()
                WiiSystemAction.OnlineSystemUpdate -> launchOnlineUpdate()
                WiiSystemAction.InstallWad -> requestWadFile.launch("*/*")
                WiiSystemAction.ImportWiiSave -> requestWiiSaveFile.launch("*/*")
                WiiSystemAction.ImportNandBackup -> requestNandBinFile.launch("*/*")
            }
        }
    }

    private fun registerFilePicker(extensions: Set<String>, onPicked: (String) -> Unit) =
        activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                FileBrowserHelper.runAfterExtensionCheck(activity, uri, extensions) {
                    onPicked(uri.toString())
                }
            } else {
                onPickerCancelled()
            }
        }

    private fun launchSystemMenu() {
        if (WiiUtils.isSystemMenuInstalled()) {
            EmulationActivity.launchSystemMenu(activity)
        } else {
            showSystemMenuNotInstalled()
        }
    }

    private fun launchOnlineUpdate() {
        if (WiiUtils.isSystemMenuInstalled()) {
            val viewModel = ViewModelProvider(activity)[SystemUpdateViewModel::class.java]
            viewModel.prepareOnlineUpdate(-1)
            showUpdateProgressBar(activity)
        } else {
            showSystemMenuNotInstalled()
        }
    }

    private fun showSystemMenuNotInstalled() {
        SystemMenuNotInstalledDialogFragment().show(
            activity.supportFragmentManager, SystemMenuNotInstalledDialogFragment.TAG
        )
    }

    private fun installWad(path: String) {
        ThreadUtil.runOnThreadAndShowResult(activity, R.string.import_in_progress, 0, {
            val success = WiiUtils.installWAD(path)
            val message = if (success) R.string.wad_install_success else R.string.wad_install_failure
            activity.getString(message)
        })
    }

    private fun importWiiSave(path: String) {
        ThreadUtil.runOnThreadAndShowResult(activity, R.string.import_in_progress, 0, {
            val canOverwrite = BooleanSupplier {
                val latch = CountDownLatch(1)
                val decision = AtomicReference<Boolean>()
                activity.runOnUiThread {
                    MaterialAlertDialogBuilder(activity).setMessage(R.string.wii_save_exists)
                        .setCancelable(false)
                        .setPositiveButton(R.string.yes) { _, _ ->
                            decision.set(true)
                            latch.countDown()
                        }.setNegativeButton(R.string.no) { _, _ ->
                            decision.set(false)
                            latch.countDown()
                        }.show()
                }
                latch.await()
                decision.get() ?: false
            }

            val message = when (WiiUtils.importWiiSave(path, canOverwrite)) {
                WiiUtils.RESULT_SUCCESS -> R.string.wii_save_import_success
                WiiUtils.RESULT_CORRUPTED_SOURCE -> R.string.wii_save_import_corruped_source
                WiiUtils.RESULT_TITLE_MISSING -> R.string.wii_save_import_title_missing
                WiiUtils.RESULT_CANCELLED -> return@runOnThreadAndShowResult null
                else -> R.string.wii_save_import_error
            }
            activity.getString(message)
        })
    }

    private fun importNandBackup(path: String) {
        MaterialAlertDialogBuilder(activity).setMessage(R.string.nand_import_warning)
            .setNegativeButton(R.string.no) { dialog, _ -> dialog.dismiss() }
            .setPositiveButton(R.string.yes) { dialog, _ ->
                dialog.dismiss()
                val viewModel = ViewModelProvider(activity)[NandImportViewModel::class.java]
                viewModel.path = path
                NandImportProgressBarDialogFragment().show(
                    activity.supportFragmentManager, NandImportProgressBarDialogFragment.TAG
                )
            }.show()
    }

    companion object {
        fun launchDiscUpdate(path: String, activity: FragmentActivity) {
            val viewModel = ViewModelProvider(activity)[SystemUpdateViewModel::class.java]
            viewModel.prepareDiscUpdate(path)
            showUpdateProgressBar(activity)
        }

        private fun showUpdateProgressBar(activity: FragmentActivity) {
            val progressBarFragment = SystemUpdateProgressBarDialogFragment()
            progressBarFragment.show(
                activity.supportFragmentManager, SystemUpdateProgressBarDialogFragment.TAG
            )
            progressBarFragment.isCancelable = false
        }
    }
}
