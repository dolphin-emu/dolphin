// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.ui.theme.DolphinScaffold
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme

@Composable
fun ViewOptionsScreen(
    onBack: () -> Unit,
    viewOptionsStore: ViewOptionsStore = ViewOptionsStore,
) {
    val options by viewOptionsStore.options.collectAsStateWithLifecycle()

    ViewOptionsScreen(
        options = options,
        onShowTitlesChange = viewOptionsStore::setShowTitles,
        onDownloadCoversChange = viewOptionsStore::setDownloadCovers,
        onBack = onBack,
    )
}

@Composable
private fun ViewOptionsScreen(
    options: ViewOptions,
    onShowTitlesChange: (Boolean) -> Unit,
    onDownloadCoversChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    DolphinScaffold(
        title = { Text(stringResource(R.string.view_options)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
        ) {
            SectionHeader(stringResource(R.string.view_options_games))
            SwitchRow(
                title = stringResource(R.string.view_options_titles),
                description = stringResource(R.string.view_options_titles_description),
                checked = options.showTitles,
                onCheckedChange = onShowTitlesChange,
            )
            SwitchRow(
                title = stringResource(R.string.view_options_download_covers),
                description = stringResource(R.string.view_options_download_covers_description),
                checked = options.downloadCovers,
                onCheckedChange = onDownloadCoversChange,
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(
            start = DolphinTheme.scaffoldPadding,
            top = DolphinTheme.scaffoldPadding,
            end = DolphinTheme.scaffoldPadding,
            bottom = 8.dp,
        ),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    )
}
