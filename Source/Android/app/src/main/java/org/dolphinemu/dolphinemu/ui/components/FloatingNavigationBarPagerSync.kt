// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.components

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow

@Composable
fun SyncNavigationBarWithPager(
    navigationBarState: FloatingNavigationBarState,
    pagerState: PagerState,
) {
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(navigationBarState, pagerState, dragged) {
        if (dragged) {
            snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction }
                .collect { navigationBarState.jumpTo(it) }
        } else {
            snapshotFlow { pagerState.targetPage }
                .collect { navigationBarState.animateTo(it) }
        }
    }
}
