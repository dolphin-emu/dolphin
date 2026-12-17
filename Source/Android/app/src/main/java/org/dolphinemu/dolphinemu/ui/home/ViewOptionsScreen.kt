// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.ui.theme.DolphinScaffold

@Composable
fun ViewOptionsScreen(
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
    ) {}
}
