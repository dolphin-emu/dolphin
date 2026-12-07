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
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarDimensions

@Immutable
data class HomeScreenStyle(
    val smallNavigation: FloatingNavigationBarDimensions = FloatingNavigationBarDimensions(
        barSize = 64.dp,
        buttonSize = 52.dp,
        tabSpacing = 12.dp,
        pillPadding = 8.dp,
        actionSpacing = 10.dp,
        bottomMargin = 16.dp,
        iconSize = 24.dp,
        dividerPadding = 16.dp,
    ),
    val smallCompactNavigation: FloatingNavigationBarDimensions = FloatingNavigationBarDimensions(
        barSize = 52.dp,
        buttonSize = 40.dp,
        tabSpacing = 8.dp,
        pillPadding = 6.dp,
        actionSpacing = 10.dp,
        bottomMargin = 16.dp,
        iconSize = 22.dp,
        dividerPadding = 12.dp,
    ),
    val largeNavigation: FloatingNavigationBarDimensions = FloatingNavigationBarDimensions(
        barSize = 72.dp,
        buttonSize = 60.dp,
        tabSpacing = 16.dp,
        pillPadding = 10.dp,
        actionSpacing = 12.dp,
        bottomMargin = 24.dp,
        iconSize = 26.dp,
        dividerPadding = 18.dp,
    ),
    val largeCompactNavigation: FloatingNavigationBarDimensions = FloatingNavigationBarDimensions(
        barSize = 60.dp,
        buttonSize = 48.dp,
        tabSpacing = 12.dp,
        pillPadding = 8.dp,
        actionSpacing = 12.dp,
        bottomMargin = 24.dp,
        iconSize = 22.dp,
        dividerPadding = 14.dp,
    ),
    val logoHeight: Dp = 30.dp,
    val logoSpacing: Dp = 12.dp,
    val titleStyle: TextStyle = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.06.em,
    ),
    val menuMinWidth: Dp = 200.dp,
    val menuCornerRadius: Dp = 12.dp,
    val menuItemInset: Dp = 6.dp,
    val menuItemCornerRadius: Dp = 12.dp,
    val menuIconSize: Dp = 20.dp,
    val menuItemTextStyle: TextStyle = TextStyle(fontSize = 16.sp),
    val menuAnchorSpacing: Dp = 8.dp,
    val sideNavigationPadding: Dp = 16.dp,
    val floatingBarClearance: Dp = 22.dp,
    val minCoverWidth: Dp = 105.dp,
    val coverAspectRatio: Float = 0.7f,
    val coverSpacing: Dp = 2.dp,
    val coverPadding: Dp = 6.dp,
    val gameTitleStyle: TextStyle = TextStyle(
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    val gameTitleSpacing: Dp = 8.dp,
    val coverTitlePadding: Dp = 8.dp,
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
