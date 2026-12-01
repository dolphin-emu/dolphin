// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Immutable
data class HomeScreenStyle(
    val logoHeight: Dp = 30.dp,
    val logoSpacing: Dp = 12.dp,
    val titleStyle: TextStyle = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.06.em,
    ),
    val minCoverWidth: Dp = 105.dp,
    val coverAspectRatio: Float = 0.7f,
    val coverSpacing: Dp = 12.dp,
    val pageSlideDurationMs: Int = 280,
    val pageSlideEasing: Easing = EaseOutCubic,
    val pageSwipeThreshold: Float = 0.3f,
) {
    companion object {
        val local = staticCompositionLocalOf { HomeScreenStyle() }

        val current: HomeScreenStyle
            @Composable
            @ReadOnlyComposable
            get() = local.current
    }
}
