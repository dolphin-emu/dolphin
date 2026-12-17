// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dolphinemu.dolphinemu.R

@Composable
fun HomeScreen(
    onTitleClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HomeScreenStyle.current.logoSpacing),
                        modifier = Modifier.clickable(onClick = onTitleClick),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_dolphin),
                            contentDescription = null,
                            modifier = Modifier.height(HomeScreenStyle.current.logoHeight),
                        )
                        Text(
                            text = stringResource(R.string.about_dolphin),
                            style = HomeScreenStyle.current.titleStyle,
                        )
                    }
                },
            )
        },
    ) {}
}
