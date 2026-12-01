// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBar
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarDefaults
import org.dolphinemu.dolphinemu.ui.components.SyncNavigationBarWithPager
import org.dolphinemu.dolphinemu.ui.components.rememberFloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.platform.PlatformTab
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme
import org.dolphinemu.dolphinemu.utils.CoilUtils

@Composable
fun HomeScreen(
    onTitleClick: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val gamesByPlatform by viewModel.gamesByPlatform.collectAsStateWithLifecycle()

    HomeScreen(
        gamesByPlatform = gamesByPlatform,
        onTitleClick = onTitleClick,
    )
}

@Composable
private fun HomeScreen(
    gamesByPlatform: Map<PlatformTab, List<GameFile>>,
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
        val pageSlideSpec = tween<Float>(
            durationMillis = HomeScreenStyle.current.pageSlideDurationMs,
            easing = HomeScreenStyle.current.pageSlideEasing,
        )
        val coroutineScope = rememberCoroutineScope()
        val pagerState = rememberPagerState { PlatformTab.entries.size }
        val navigationBarState = rememberFloatingNavigationBarState(pagerState.currentPage)

        SyncNavigationBarWithPager(navigationBarState, pagerState)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
        ) {
            HorizontalPager(
                state = pagerState,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = HomeScreenStyle.current.pageSwipeThreshold,
                ),
                modifier = Modifier.fillMaxSize()
            ) { page ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = HomeScreenStyle.current.minCoverWidth),
                    contentPadding = PaddingValues(
                        start = DolphinTheme.scaffoldPadding,
                        end = DolphinTheme.scaffoldPadding,
                        bottom = innerPadding.calculateBottomPadding() + DolphinTheme.scaffoldPadding,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(HomeScreenStyle.current.coverSpacing),
                    verticalArrangement = Arrangement.spacedBy(HomeScreenStyle.current.coverSpacing),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val gameFiles = gamesByPlatform[PlatformTab.entries[page]].orEmpty()
                    items(gameFiles, key = { it.getPath() }) { gameFile ->
                        GameCover(gameFile = gameFile)
                    }
                }
            }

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
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = pageSlideSpec,
                                )
                            }
                        },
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

@Composable
private fun GameCover(gameFile: GameFile) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(gameFile)
            .error(R.drawable.no_banner)
            .build(),
        contentDescription = gameFile.getTitle(GameFileCacheManager.getTitleDatabase()),
        contentScale = ContentScale.Crop,
        imageLoader = CoilUtils.imageLoader,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(HomeScreenStyle.current.coverAspectRatio)
    )
}
