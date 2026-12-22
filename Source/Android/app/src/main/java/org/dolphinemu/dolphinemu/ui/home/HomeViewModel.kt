// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.platform.Platform as GamePlatform
import org.dolphinemu.dolphinemu.ui.platform.PlatformTab

data class Platform(
    val platform: PlatformTab,
    val games: List<GameFile>,
    val showInNavigation: Boolean,
)

class HomeViewModel(
    viewOptionsStore: ViewOptionsStore = ViewOptionsStore,
) : ViewModel() {

    val platforms = GameFileCacheManager.getGameFiles().asFlow()
        .map { toPlatforms(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            toPlatforms(GameFileCacheManager.getGameFiles().value ?: emptyArray())
        )

    val viewOptions = viewOptionsStore.options

    val isRefreshing = GameFileCacheManager.isRescanning().asFlow()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            GameFileCacheManager.isRescanning().value ?: false
        )

    fun refresh() {
        GameFileCacheManager.startRescan()
    }

    private fun toPlatforms(games: Array<GameFile>): List<Platform> {
        val groupedGames = games.groupBy { GamePlatform.fromInt(it.getPlatform()).toPlatformTab() }
        return PlatformTab.entries.map {
            Platform(platform = it, games = groupedGames[it].orEmpty(), showInNavigation = true)
        }
    }
}
