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
import org.dolphinemu.dolphinemu.ui.platform.Platform
import org.dolphinemu.dolphinemu.ui.platform.PlatformTab

class HomeViewModel : ViewModel() {

    val gamesByPlatform = GameFileCacheManager.getGameFiles().asFlow()
        .map { groupByPlatform(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            groupByPlatform(GameFileCacheManager.getGameFiles().value ?: emptyArray())
        )

    init {
        GameFileCacheManager.startLoad()
    }

    private fun groupByPlatform(games: Array<GameFile>): Map<PlatformTab, List<GameFile>> =
        games.groupBy { Platform.fromInt(it.getPlatform()).toPlatformTab() }
}
