// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.ui.home.GameProperty
import org.dolphinemu.dolphinemu.ui.home.HomeScreen
import org.dolphinemu.dolphinemu.ui.home.ViewOptionsScreen
import org.dolphinemu.dolphinemu.ui.home.WiiSystemAction

@Serializable
private data object Home : NavKey

@Serializable
private data object ViewOptions : NavKey

@Composable
fun MainScreen(
    onStartMainActivityClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNetplayClick: () -> Unit,
    onAddGamesClick: () -> Unit,
    onGameClick: (GameFile) -> Unit,
    onGamePropertyClick: (GameFile, GameProperty) -> Unit,
    onWiiSystemActionClick: (WiiSystemAction) -> Unit,
) {
    val backStack = rememberNavBackStack(Home)
    val slideDistance = with(LocalDensity.current) { 96.dp.roundToPx() }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = { openTransition(slideDistance) },
        popTransitionSpec = { closeTransition(slideDistance) },
        predictivePopTransitionSpec = { closeTransition(slideDistance) },
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(
                    onTitleClick = onStartMainActivityClick,
                    onViewOptionsClick = { backStack.add(ViewOptions) },
                    onSettingsClick = onSettingsClick,
                    onNetplayClick = onNetplayClick,
                    onAddGamesClick = onAddGamesClick,
                    onGameClick = onGameClick,
                    onGamePropertyClick = onGamePropertyClick,
                    onWiiSystemActionClick = onWiiSystemActionClick,
                )
            }
            entry<ViewOptions> {
                ViewOptionsScreen(
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}

private fun openTransition(slideDistance: Int) =
    slideInHorizontally { slideDistance } + fadeIn(tween(100)) togetherWith
        slideOutHorizontally { -slideDistance }

private fun closeTransition(slideDistance: Int) =
    slideInHorizontally { -slideDistance } togetherWith
        slideOutHorizontally { slideDistance } + fadeOut(tween(100))
