// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.activities.ConvertActivity
import org.dolphinemu.dolphinemu.dialogs.GameDetailsDialog
import org.dolphinemu.dolphinemu.features.cheats.ui.CheatsActivity
import org.dolphinemu.dolphinemu.features.riivolution.ui.RiivolutionBootActivity
import org.dolphinemu.dolphinemu.features.settings.model.Settings
import org.dolphinemu.dolphinemu.features.settings.model.StringSetting
import org.dolphinemu.dolphinemu.features.settings.ui.MenuTag
import org.dolphinemu.dolphinemu.features.settings.ui.SettingsActivity
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.utils.DirectoryInitialization
import org.dolphinemu.dolphinemu.utils.Log
import java.io.File

class GamePropertiesActions(private val activity: FragmentActivity) {
    fun launch(gameFile: GameFile, property: GameProperty) {
        val path = gameFile.getPath()
        val gameId = gameFile.getGameId()
        val revision = gameFile.getRevision()
        when (property) {
            GameProperty.Details -> GameDetailsDialog.newInstance(path).show(activity.supportFragmentManager, "game_details")
            GameProperty.StartWithRiivolution -> RiivolutionBootActivity.launch(activity, path, gameId, revision, gameFile.getDiscNumber())
            GameProperty.SetDefaultIso -> Settings().use { settings ->
                settings.loadSettings()
                StringSetting.MAIN_DEFAULT_ISO.setString(settings, path)
                settings.saveSettings()
            }

            GameProperty.Convert -> ConvertActivity.launch(activity, path)
            GameProperty.SystemUpdate -> WiiSystemActions.launchDiscUpdate(path, activity)
            GameProperty.EditGameSettings -> SettingsActivity.launch(activity, MenuTag.SETTINGS, gameId, revision, gameFile.isWii)
            GameProperty.EditCheats -> CheatsActivity.launch(activity, gameId, gameFile.getGameTdbId(), revision, gameFile.isWii)
            GameProperty.ClearGameSettings -> clearGameSettings(gameId)
        }
    }

    private fun clearGameSettings(gameId: String) {
        val gameSettingsPath = DirectoryInitialization.getUserDirectory() + "/GameSettings/$gameId.ini"
        val gameProfilesPath = DirectoryInitialization.getUserDirectory() + "/Config/Profiles/"
        val gameSettingsFile = File(gameSettingsPath)
        val gameProfilesDirectory = File(gameProfilesPath)
        val hadGameProfiles = recursivelyDeleteGameProfiles(gameProfilesDirectory, gameId)

        if (gameSettingsFile.exists() || hadGameProfiles) {
            if (gameSettingsFile.delete() || hadGameProfiles) {
                Toast.makeText(activity, activity.getString(R.string.properties_clear_success, gameId), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(activity, activity.getString(R.string.properties_clear_failure, gameId), Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(activity, R.string.properties_clear_missing, Toast.LENGTH_SHORT).show()
        }
    }

    private fun recursivelyDeleteGameProfiles(file: File, gameId: String): Boolean {
        var hadGameProfiles = false

        if (file.isDirectory) {
            val files = file.listFiles() ?: return false

            for (child in files) {
                if (child.name.startsWith(gameId) && child.isFile) {
                    if (!child.delete()) {
                        Log.error("[GamePropertiesActions] Failed to delete ${child.absolutePath}")
                    }
                    hadGameProfiles = true
                }
                hadGameProfiles = hadGameProfiles or recursivelyDeleteGameProfiles(child, gameId)
            }
        }
        return hadGameProfiles
    }
}
