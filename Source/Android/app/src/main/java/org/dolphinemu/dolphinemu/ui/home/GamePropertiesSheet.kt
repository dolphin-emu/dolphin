// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.ui.platform.Platform
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme

enum class GameProperty(@StringRes val label: Int) {
    Details(R.string.properties_details),
    StartWithRiivolution(R.string.properties_start_with_riivolution),
    SetDefaultIso(R.string.properties_set_default_iso),
    Convert(R.string.properties_convert),
    SystemUpdate(R.string.properties_system_update),
    EditGameSettings(R.string.properties_edit_game_settings),
    EditCheats(R.string.properties_edit_cheats),
    ClearGameSettings(R.string.properties_clear_game_settings),
}

val GameFile.isDisc: Boolean
    get() = getPlatform().let {
        it == Platform.GAMECUBE.toInt() || it == Platform.TRIFORCE.toInt() || it == Platform.WII.toInt()
    }

val GameFile.isWii: Boolean
    get() = getPlatform().let { it == Platform.WII.toInt() || it == Platform.WIIWARE.toInt() }

private fun GameFile.availableProperties(): List<GameProperty> =
    GameProperty.entries.filter { property ->
        when (property) {
            GameProperty.StartWithRiivolution, GameProperty.SetDefaultIso -> isDisc
            GameProperty.Convert -> shouldAllowConversion()
            GameProperty.SystemUpdate -> isDisc && isWii
            else -> true
        }
    }

@Composable
fun GamePropertiesSheet(
    gameFile: GameFile,
    onDismissRequest: () -> Unit,
    onPropertyClick: (GameProperty) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = DolphinTheme.scaffoldPadding),
        ) {
            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.preferences_game_properties_with_game_id, gameFile.getGameId()),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
            gameFile.availableProperties().forEach { property ->
                ListItem(
                    headlineContent = { Text(stringResource(property.label)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onPropertyClick(property) },
                )
            }
        }
    }
}

@Composable
fun ClearGameSettingsDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.properties_clear_game_settings)) },
        text = { Text(stringResource(R.string.properties_clear_game_settings_confirmation)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.no))
            }
        },
    )
}
