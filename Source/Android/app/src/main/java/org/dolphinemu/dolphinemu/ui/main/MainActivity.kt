// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.main

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.utils.AfterDirectoryInitializationRunner
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.StartupHandler
import org.dolphinemu.dolphinemu.utils.ThemeHelper
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity(), ThemeProvider {
    override var themeId = 0

    companion object {
        private const val PREFS_NAME = "rayman_port_prefs"
        private const val KEY_GAME_URI = "saved_game_uri"
    }

    private val pickGameFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_GAME_URI, uri.toString())
                .apply()

            launchGame(uri.toString())
        } else {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition {
            !DirectoryInitialization.areDolphinDirectoriesReady()
        }

        ThemeHelper.setTheme(this)
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            StartupHandler.HandleInit(this)
        }

        if (DirectoryInitialization.shouldStart(this)) {
            DirectoryInitialization.start(this)
        }

        AfterDirectoryInitializationRunner().runWithLifecycle(this) {
            copyBundledConfigsIfPresent()
            checkAndStartGame()
        }
    }

    private fun copyBundledConfigsIfPresent() {
        try {
            val assetFiles = assets.list("Config") ?: return
            if (assetFiles.isEmpty()) return

            val userDir = DirectoryInitialization.getUserDirectory() ?: return
            val targetConfigDir = File(userDir, "Config")
            if (!targetConfigDir.exists()) targetConfigDir.mkdirs()

            for (fileName in assetFiles) {
                val outFile = File(targetConfigDir, fileName)
                if (!outFile.exists()) {
                    assets.open("Config/$fileName").use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun checkAndStartGame() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUriString = prefs.getString(KEY_GAME_URI, null)

        if (!savedUriString.isNullOrEmpty() && isUriAccessible(savedUriString)) {
            launchGame(savedUriString)
        } else {
            showPickGameDialog()
        }
    }

    private fun isUriAccessible(uriString: String): Boolean {
        return try {
            val uri = Uri.parse(uriString)
            contentResolver.openInputStream(uri)?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun showPickGameDialog() {
        AlertDialog.Builder(this)
            .setTitle("Rayman Origins")
            .setMessage("Первый запуск: выберите файл образа игры (.rvz, .wbfs или .iso) в памяти устройства.")
            .setPositiveButton("Выбрать файл") { _, _ ->
                pickGameFileLauncher.launch(arrayOf("*/*"))
            }
            .setNegativeButton("Выход") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun launchGame(path: String) {
        EmulationActivity.stopIgnoringLaunchRequests()
        EmulationActivity.launch(this, path, false, fromIntent = true)
    }

    override fun setTheme(themeId: Int) {
        super.setTheme(themeId)
        this.themeId = themeId
    }
}
