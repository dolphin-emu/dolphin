// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.features.settings.model.BooleanSetting
import org.dolphinemu.dolphinemu.features.settings.model.NativeConfig
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarStyle

enum class NavigationSize {
    Small,
    SmallCompact,
    Large,
    LargeCompact,
}

enum class MoreAction(@StringRes val label: Int, @DrawableRes val icon: Int) {
    About(R.string.grid_menu_about, R.drawable.ic_about),
    AddGames(R.string.more_action_add_games, R.drawable.ic_add),
    ViewOptions(R.string.view_options, R.drawable.ic_view_options),
    WiiSystem(R.string.more_action_wii_system, R.drawable.ic_wii_system),
    Netplay(R.string.grid_menu_netplay, R.drawable.ic_netplay),
    Settings(R.string.grid_menu_settings, R.drawable.ic_settings),
}

enum class MoreActionPlacement { MoreMenu, TopBar, NavigationBar }

enum class MoreButtonPlacement { TopBar, NavigationBar }

data class ViewOptions(
    val navigationSize: NavigationSize,
    val navigationStyle: FloatingNavigationBarStyle,
    val moreButtonPlacement: MoreButtonPlacement,
    val moreActionPlacements: Map<MoreAction, MoreActionPlacement>,
    val showTitles: Boolean,
    val downloadCovers: Boolean,
)

object ViewOptionsStore {
    private val _options = MutableStateFlow(
        ViewOptions(
            navigationSize = NavigationSize.Small,
            navigationStyle = FloatingNavigationBarStyle.Separated,
            moreButtonPlacement = MoreButtonPlacement.NavigationBar,
            moreActionPlacements = mapOf(
                MoreAction.About to MoreActionPlacement.MoreMenu,
                MoreAction.AddGames to MoreActionPlacement.MoreMenu,
                MoreAction.ViewOptions to MoreActionPlacement.MoreMenu,
                MoreAction.WiiSystem to MoreActionPlacement.MoreMenu,
                MoreAction.Netplay to MoreActionPlacement.MoreMenu,
                MoreAction.Settings to MoreActionPlacement.MoreMenu,
            ),
            showTitles = BooleanSetting.MAIN_SHOW_GAME_TITLES.boolean,
            downloadCovers = BooleanSetting.MAIN_USE_GAME_COVERS.boolean,
        )
    )
    val options = _options.asStateFlow()

    fun setShowTitles(showTitles: Boolean) {
        BooleanSetting.MAIN_SHOW_GAME_TITLES.setBoolean(NativeConfig.LAYER_BASE, showTitles)
        _options.update { it.copy(showTitles = showTitles) }
    }

    fun setDownloadCovers(downloadCovers: Boolean) {
        BooleanSetting.MAIN_USE_GAME_COVERS.setBoolean(NativeConfig.LAYER_BASE, downloadCovers)
        _options.update { it.copy(downloadCovers = downloadCovers) }
    }
}
