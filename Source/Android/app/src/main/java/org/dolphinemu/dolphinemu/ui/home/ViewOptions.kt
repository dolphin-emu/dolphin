// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarStyle

enum class NavigationSize {
    Small,
    SmallCompact,
    Large,
    LargeCompact,
}

data class ViewOptions(
    val navigationSize: NavigationSize,
    val navigationStyle: FloatingNavigationBarStyle,
    val showTopBarMoreAction: Boolean,
)

object ViewOptionsStore {
    private val _options = MutableStateFlow(
        ViewOptions(
            navigationSize = NavigationSize.Small,
            navigationStyle = FloatingNavigationBarStyle.Separated,
            showTopBarMoreAction = false,
        )
    )
    val options = _options.asStateFlow()
}
