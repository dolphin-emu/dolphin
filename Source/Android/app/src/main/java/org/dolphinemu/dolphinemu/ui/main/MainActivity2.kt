// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.asFlow
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.dolphinemu.dolphinemu.activities.EmulationActivity
import org.dolphinemu.dolphinemu.features.netplay.ui.NetplaySetupActivity
import org.dolphinemu.dolphinemu.features.settings.model.NativeConfig
import org.dolphinemu.dolphinemu.features.settings.ui.MenuTag
import org.dolphinemu.dolphinemu.features.settings.ui.SettingsActivity
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.home.GameFolderPicker
import org.dolphinemu.dolphinemu.ui.home.GamePropertiesActions
import org.dolphinemu.dolphinemu.ui.home.WiiSystemActions
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization.DirectoryInitializationState
import org.dolphinemu.dolphinemu.utils.PermissionsHandler
import org.dolphinemu.dolphinemu.utils.StartupHandler
import org.dolphinemu.dolphinemu.utils.ThemeHelper

class MainActivity2 : AppCompatActivity(), ThemeProvider {
    override var themeId: Int = 0

    private val gameFolderPicker = GameFolderPicker(this)
    private val wiiSystemActions = WiiSystemActions(this)
    private val gamePropertiesActions = GamePropertiesActions(this)

    private val requestWritePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                PermissionsHandler.setWritePermissionDenied()
            }
            DirectoryInitialization.start(this)
        }

    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !loaded }

        ThemeHelper.setTheme(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null && DirectoryInitialization.isWaitingForWriteAccess(this)) {
            requestWritePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        if (savedInstanceState == null) {
            StartupHandler.HandleInit(this)
        }

        lifecycleScope.launch {
            awaitGamesLoaded()
            ThemeHelper.setCorrectTheme(this@MainActivity2)
            loaded = true
            showContent()
        }
    }

    private suspend fun awaitGamesLoaded() {
        if (!DirectoryInitialization.areDolphinDirectoriesReady()) {
            DirectoryInitialization.getDolphinDirectoriesState().asFlow()
                .first { it == DirectoryInitializationState.DOLPHIN_DIRECTORIES_INITIALIZED }
        }

        if (!GameFileCacheManager.isFirstLoadDone()) {
            GameFileCacheManager.startLoad()
            GameFileCacheManager.startRescan()
            GameFileCacheManager.isLoading().asFlow().first { !it }
        }
    }

    private fun showContent() {
        setContent {
            DolphinTheme {
                MainScreen(
                    onStartMainActivityClick = {
                        startActivity(Intent(this, MainActivity::class.java))
                    },
                    onSettingsClick = { SettingsActivity.launch(this, MenuTag.SETTINGS) },
                    onNetplayClick = { NetplaySetupActivity.launch(this) },
                    onAddGamesClick = gameFolderPicker::launch,
                    onGameClick = { game ->
                        EmulationActivity.launch(this, GameFileCacheManager.findSecondDiscAndGetPaths(game), false)
                    },
                    onGamePropertyClick = gamePropertiesActions::launch,
                    onWiiSystemActionClick = wiiSystemActions::launch,
                )
            }
        }
    }

    override fun setTheme(themeId: Int) {
        super.setTheme(themeId)
        this.themeId = themeId
    }

    override fun onResume() {
        ThemeHelper.setCorrectTheme(this)
        super.onResume()

        if (DirectoryInitialization.shouldStart(this)) {
            DirectoryInitialization.start(this)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && DirectoryInitialization.areDolphinDirectoriesReady()) {
            NativeConfig.save(NativeConfig.LAYER_BASE)
        }
    }

    companion object {
        @JvmStatic
        fun launch(context: Context) {
            context.startActivity(Intent(context, MainActivity2::class.java))
        }
    }
}
