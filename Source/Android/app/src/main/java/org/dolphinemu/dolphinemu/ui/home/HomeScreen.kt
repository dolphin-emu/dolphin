// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBar
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarDefaults
import org.dolphinemu.dolphinemu.ui.components.rememberFloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.platform.PlatformTab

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
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val navigationBarState = rememberFloatingNavigationBarState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
        ) {
            var moreOpen by remember { mutableStateOf(false) }
            var settingsOpen by remember { mutableStateOf(false) }
            val dimensions = FloatingNavigationBarDefaults.dimensions()

            FloatingNavigationBar(
                state = navigationBarState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = innerPadding.calculateBottomPadding() +
                                dimensions.bottomMargin
                    ),
                dimensions = dimensions,
                actions = {
                    Action(
                        onClick = { moreOpen = !moreOpen },
                        painter = painterResource(R.drawable.ic_more),
                        contentDescription = stringResource(R.string.more_settings),
                        highlighted = moreOpen,
                    )
                    Action(
                        onClick = { settingsOpen = !settingsOpen },
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.settings),
                        highlighted = settingsOpen,
                    )
                },
            ) {
                PlatformTab.entries.forEachIndexed { index, platformTab ->
                    Tab(
                        index = index,
                        onClick = { navigationBarState.animateTo(index) },
                        painter = painterResource(platformTab.iconId),
                        contentDescription = stringResource(platformTab.headerName),
                    )
                }
            }
        }
    }
}

private val PlatformTab.iconId: Int
    get() = when (this) {
        PlatformTab.GAMECUBE -> R.drawable.ic_gamecube
        PlatformTab.WII -> R.drawable.ic_wii
        PlatformTab.WIIWARE -> R.drawable.ic_folder
    }
