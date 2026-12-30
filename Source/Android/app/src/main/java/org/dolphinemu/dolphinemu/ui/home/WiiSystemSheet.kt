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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme
import org.dolphinemu.dolphinemu.utils.WiiUtils

enum class WiiSystemAction(@StringRes val label: Int) {
    LoadSystemMenu(R.string.grid_menu_load_wii_system_menu),
    OnlineSystemUpdate(R.string.grid_menu_online_system_update),
    InstallWad(R.string.grid_menu_install_wad),
    ImportWiiSave(R.string.grid_menu_import_wii_save),
    ImportNandBackup(R.string.grid_menu_import_nand_backup),
}

@Composable
fun WiiSystemSheet(
    onDismissRequest: () -> Unit,
    onActionClick: (WiiSystemAction) -> Unit,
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
            WiiSystemAction.entries.forEach { action ->
                ListItem(
                    headlineContent = {
                        Text(
                            if (action == WiiSystemAction.LoadSystemMenu) {
                                systemMenuLabel()
                            } else {
                                stringResource(action.label)
                            }
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onActionClick(action) },
                )
            }
        }
    }
}

@Composable
private fun systemMenuLabel(): String {
    val installedVersion = remember {
        if (WiiUtils.isSystemMenuInstalled()) {
            WiiUtils.isSystemMenuvWii() to WiiUtils.getSystemMenuVersion()
        } else {
            null
        }
    }
    return when {
        installedVersion == null -> stringResource(WiiSystemAction.LoadSystemMenu.label)
        installedVersion.first ->
            stringResource(R.string.grid_menu_load_vwii_system_menu_installed, installedVersion.second)
        else -> stringResource(R.string.grid_menu_load_wii_system_menu_installed, installedVersion.second)
    }
}
