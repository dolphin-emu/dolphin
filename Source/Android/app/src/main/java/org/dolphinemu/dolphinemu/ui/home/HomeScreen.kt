// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import org.dolphinemu.dolphinemu.R
import org.dolphinemu.dolphinemu.model.GameFile
import org.dolphinemu.dolphinemu.services.GameFileCacheManager
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBar
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarDimensions
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarOrientation
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarStyle
import org.dolphinemu.dolphinemu.ui.components.SyncNavigationBarWithPager
import org.dolphinemu.dolphinemu.ui.components.rememberFloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme
import org.dolphinemu.dolphinemu.utils.CoilUtils

enum class NavigationSize {
    Small,
    SmallCompact,
    Large,
    LargeCompact,
}

private val NAVIGATION_POSITION: NavigationPosition =
//    NavigationPosition.Side(NavigationPosition.Edge.End)
    NavigationPosition.Bottom

private val NAVIGATION_SIZE = NavigationSize.Small

private val NAVIGATION_STYLE = FloatingNavigationBarStyle.Separated

@Composable
fun HomeScreen(
    onTitleClick: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val platforms by viewModel.platforms.collectAsStateWithLifecycle()

    HomeScreen(
        platforms = platforms,
        navigationPosition = NAVIGATION_POSITION,
        navigationSize = NAVIGATION_SIZE,
        navigationStyle = NAVIGATION_STYLE,
        onTitleClick = onTitleClick,
    )
}

@Composable
private fun HomeScreen(
    platforms: List<Platform>,
    navigationPosition: NavigationPosition,
    navigationSize: NavigationSize,
    navigationStyle: FloatingNavigationBarStyle,
    onTitleClick: () -> Unit,
) {
    val navigationDimensions = when (navigationSize) {
        NavigationSize.Small -> HomeScreenStyle.current.smallNavigation
        NavigationSize.SmallCompact -> HomeScreenStyle.current.smallCompactNavigation
        NavigationSize.Large -> HomeScreenStyle.current.largeNavigation
        NavigationSize.LargeCompact -> HomeScreenStyle.current.largeCompactNavigation
    }

    val pageSlideSpec = tween<Float>(
        durationMillis = HomeScreenStyle.current.pageSlideDurationMs,
        easing = HomeScreenStyle.current.pageSlideEasing,
    )
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState { platforms.size }
    val scrollStates = platforms.map { key(it.platform) { rememberLazyGridState() } }
    val navigationBarState = rememberFloatingNavigationBarState(pagerState.currentPage)

    SyncNavigationBarWithPager(navigationBarState, pagerState)

    MainLayout(
        platforms = platforms,
        navigationBarState = navigationBarState,
        onTabClick = { index ->
            coroutineScope.launch {
                if (index == pagerState.currentPage) {
                    scrollStates[index].animateScrollToItem(0)
                } else {
                    pagerState.animateScrollToPage(
                        page = index,
                        animationSpec = pageSlideSpec,
                    )
                }
            }
        },
        navigationPosition = navigationPosition,
        navigationDimensions = navigationDimensions,
        navigationStyle = navigationStyle,
        onTitleClick = onTitleClick,
    ) { contentPadding ->
        HorizontalPager(
            state = pagerState,
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapPositionalThreshold = HomeScreenStyle.current.pageSwipeThreshold,
            ),
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val layoutDirection = LocalLayoutDirection.current
            val coverPadding = HomeScreenStyle.current.coverPadding
            LazyVerticalGrid(
                state = scrollStates[page],
                columns = GridCells.Adaptive(minSize = HomeScreenStyle.current.minCoverWidth),
                contentPadding = PaddingValues(
                    start = (contentPadding.calculateStartPadding(layoutDirection) - coverPadding)
                        .coerceAtLeast(0.dp),
                    top = contentPadding.calculateTopPadding(),
                    end = (contentPadding.calculateEndPadding(layoutDirection) - coverPadding)
                        .coerceAtLeast(0.dp),
                    bottom = (contentPadding.calculateBottomPadding() - coverPadding)
                        .coerceAtLeast(0.dp),
                ),
                horizontalArrangement = Arrangement.spacedBy(HomeScreenStyle.current.coverSpacing),
                verticalArrangement = Arrangement.spacedBy(HomeScreenStyle.current.coverSpacing),
                modifier = Modifier.fillMaxSize()
            ) {
                val gameFiles = platforms[page].games
                items(gameFiles, key = { it.getPath() }) { gameFile ->
                    GameItem(gameFile = gameFile)
                }
            }
        }
    }
}

@Composable
private fun MainLayout(
    platforms: List<Platform>,
    navigationBarState: FloatingNavigationBarState,
    onTabClick: (Int) -> Unit,
    navigationPosition: NavigationPosition,
    navigationDimensions: FloatingNavigationBarDimensions,
    navigationStyle: FloatingNavigationBarStyle,
    onTitleClick: () -> Unit,
    games: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val navigationEdge = (navigationPosition as? NavigationPosition.Side)?.edge
    val navigationEdgeInsets = navigationEdge?.let { WindowInsets.safeDrawing.only(it.insetsSide) }
        ?: WindowInsets(0)

    Row(modifier = Modifier.fillMaxSize()) {
        if (navigationEdge == NavigationPosition.Edge.Start) {
            SideNavigation(
                platforms,
                navigationBarState,
                onTabClick,
                navigationEdge,
                navigationDimensions,
                navigationStyle,
            )
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            contentWindowInsets =
                ScaffoldDefaults.contentWindowInsets.exclude(navigationEdgeInsets),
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
                    windowInsets = TopAppBarDefaults.windowInsets.exclude(navigationEdgeInsets),
                )
            },
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomInset = innerPadding.calculateBottomPadding()
            val contentPadding = PaddingValues(
                start = if (navigationEdge == NavigationPosition.Edge.Start) {
                    0.dp
                } else {
                    DolphinTheme.scaffoldPadding
                },
                end = if (navigationEdge == NavigationPosition.Edge.End) {
                    0.dp
                } else {
                    DolphinTheme.scaffoldPadding
                },
                bottom = bottomInset + if (navigationEdge != null) {
                    DolphinTheme.scaffoldPadding
                } else {
                    navigationDimensions.bottomMargin + navigationDimensions.barSize +
                            HomeScreenStyle.current.floatingBarClearance
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        top = innerPadding.calculateTopPadding(),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                    )
            ) {
                games(contentPadding)

                if (navigationPosition == NavigationPosition.Bottom) {
                    NavigationBar(
                        platforms = platforms,
                        state = navigationBarState,
                        onTabClick = onTabClick,
                        orientation = FloatingNavigationBarOrientation.Horizontal,
                        dimensions = navigationDimensions,
                        style = navigationStyle,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = bottomInset + navigationDimensions.bottomMargin),
                    )
                }
            }
        }

        if (navigationEdge == NavigationPosition.Edge.End) {
            SideNavigation(
                platforms,
                navigationBarState,
                onTabClick,
                navigationEdge,
                navigationDimensions,
                navigationStyle,
            )
        }
    }
}

@Composable
private fun SideNavigation(
    platforms: List<Platform>,
    navigationBarState: FloatingNavigationBarState,
    onTabClick: (Int) -> Unit,
    edge: NavigationPosition.Edge,
    navigationDimensions: FloatingNavigationBarDimensions,
    navigationStyle: FloatingNavigationBarStyle,
) {
    val outerPadding = HomeScreenStyle.current.sideNavigationPadding
    val innerPadding = (outerPadding - HomeScreenStyle.current.coverPadding).coerceAtLeast(0.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + edge.insetsSide)
            )
            .padding(
                start = if (edge == NavigationPosition.Edge.Start) outerPadding else innerPadding,
                end = if (edge == NavigationPosition.Edge.End) outerPadding else innerPadding,
            ),
    ) {
        NavigationBar(
            platforms = platforms,
            state = navigationBarState,
            onTabClick = onTabClick,
            orientation = FloatingNavigationBarOrientation.Vertical,
            dimensions = navigationDimensions,
            style = navigationStyle,
        )
    }
}

@Composable
private fun NavigationBar(
    platforms: List<Platform>,
    state: FloatingNavigationBarState,
    onTabClick: (Int) -> Unit,
    orientation: FloatingNavigationBarOrientation,
    dimensions: FloatingNavigationBarDimensions,
    style: FloatingNavigationBarStyle,
    modifier: Modifier = Modifier,
) {
    var moreOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }

    FloatingNavigationBar(
        state = state,
        modifier = modifier,
        dimensions = dimensions,
        orientation = orientation,
        style = style,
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
        platforms.forEachIndexed { index, (platformTab, _, showInNavigation) ->
            if (showInNavigation) {
                Tab(
                    index = index,
                    onClick = { onTabClick(index) },
                    painter = painterResource(platformTab.iconId),
                    contentDescription = stringResource(platformTab.headerName),
                )
            }
        }
    }
}

@Composable
private fun GameItem(
    gameFile: GameFile,
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(gameFile)
            .error(R.drawable.no_banner)
            .build(),
        contentDescription = gameFile.getTitle(GameFileCacheManager.getTitleDatabase()),
        contentScale = ContentScale.Crop,
        imageLoader = CoilUtils.imageLoader,
        modifier = Modifier
            .padding(HomeScreenStyle.current.coverPadding)
            .fillMaxWidth()
            .aspectRatio(HomeScreenStyle.current.coverAspectRatio)
    )
}

private sealed class NavigationPosition {
    data object Bottom : NavigationPosition()

    data class Side(val edge: Edge) : NavigationPosition()

    enum class Edge(val insetsSide: WindowInsetsSides) {
        Start(WindowInsetsSides.Start),
        End(WindowInsetsSides.End),
    }
}
