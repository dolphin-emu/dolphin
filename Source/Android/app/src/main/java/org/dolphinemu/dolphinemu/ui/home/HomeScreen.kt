// SPDX-License-Identifier: GPL-2.0-or-later

@file:OptIn(ExperimentalMaterial3Api::class)

package org.dolphinemu.dolphinemu.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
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
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarActionScope
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarDimensions
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarOrientation
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.components.FloatingNavigationBarStyle
import org.dolphinemu.dolphinemu.ui.components.SyncNavigationBarWithPager
import org.dolphinemu.dolphinemu.ui.components.rememberFloatingNavigationBarState
import org.dolphinemu.dolphinemu.ui.theme.DolphinTheme
import org.dolphinemu.dolphinemu.utils.CoilUtils

@Composable
fun HomeScreen(
    onTitleClick: () -> Unit,
    onViewOptionsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNetplayClick: () -> Unit,
    onAddGamesClick: () -> Unit,
    onGameClick: (GameFile) -> Unit,
    onGamePropertyClick: (GameFile, GameProperty) -> Unit,
    onWiiSystemActionClick: (WiiSystemAction) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val platforms by viewModel.platforms.collectAsStateWithLifecycle()
    val viewOptions by viewModel.viewOptions.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    HomeScreen(
        platforms = platforms,
        viewOptions = viewOptions,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onTitleClick = onTitleClick,
        onViewOptionsClick = onViewOptionsClick,
        onSettingsClick = onSettingsClick,
        onNetplayClick = onNetplayClick,
        onAddGamesClick = onAddGamesClick,
        onGameClick = onGameClick,
        onGamePropertyClick = onGamePropertyClick,
        onWiiSystemActionClick = onWiiSystemActionClick,
    )
}

@Composable
private fun HomeScreen(
    platforms: List<Platform>,
    viewOptions: ViewOptions,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onTitleClick: () -> Unit,
    onViewOptionsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNetplayClick: () -> Unit,
    onAddGamesClick: () -> Unit,
    onGameClick: (GameFile) -> Unit,
    onGamePropertyClick: (GameFile, GameProperty) -> Unit,
    onWiiSystemActionClick: (WiiSystemAction) -> Unit,
) {
    val navigationDimensions = when (viewOptions.navigationSize) {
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

    var showAbout by rememberSaveable { mutableStateOf(false) }
    if (showAbout) {
        AboutSheet(onDismissRequest = { showAbout = false })
    }

    var showWiiSystem by rememberSaveable { mutableStateOf(false) }
    if (showWiiSystem) {
        WiiSystemSheet(
            onDismissRequest = { showWiiSystem = false },
            onActionClick = { action ->
                showWiiSystem = false
                onWiiSystemActionClick(action)
            },
        )
    }

    var clearGameSettingsDialogGamePath by rememberSaveable { mutableStateOf<String?>(null) }
    clearGameSettingsDialogGamePath?.let { path ->
        ClearGameSettingsDialog(
            onDismissRequest = { clearGameSettingsDialogGamePath = null },
            onConfirm = {
                clearGameSettingsDialogGamePath = null
                onGamePropertyClick(GameFileCacheManager.addOrGet(path), GameProperty.ClearGameSettings)
            },
        )
    }

    var gamePropertiesSheetGamePath by rememberSaveable { mutableStateOf<String?>(null) }
    gamePropertiesSheetGamePath?.let { path ->
        val gameFile = GameFileCacheManager.addOrGet(path)
        GamePropertiesSheet(
            gameFile = gameFile,
            onDismissRequest = { gamePropertiesSheetGamePath = null },
            onPropertyClick = { property ->
                gamePropertiesSheetGamePath = null
                if (property == GameProperty.ClearGameSettings) {
                    clearGameSettingsDialogGamePath = path
                } else {
                    onGamePropertyClick(gameFile, property)
                }
            },
        )
    }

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
        navigationPosition = NavigationPosition.Bottom,
        navigationDimensions = navigationDimensions,
        navigationStyle = viewOptions.navigationStyle,
        moreButtonPlacement = viewOptions.moreButtonPlacement,
        moreActionPlacements = viewOptions.moreActionPlacements,
        onTitleClick = onTitleClick,
        onMoreActionClick = { action ->
            when (action) {
                MoreAction.ViewOptions -> onViewOptionsClick()
                MoreAction.Settings -> onSettingsClick()
                MoreAction.Netplay -> onNetplayClick()
                MoreAction.About -> showAbout = true
                MoreAction.AddGames -> onAddGamesClick()
                MoreAction.WiiSystem -> showWiiSystem = true
            }
        },
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            HorizontalPager(
                state = pagerState,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = HomeScreenStyle.current.pageSwipeThreshold,
                ),
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val gameFiles = platforms[page].games
                if (gameFiles.isEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(contentPadding)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        AddGamesButton(onClick = onAddGamesClick)
                    }
                } else {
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
                        items(gameFiles, key = { it.getPath() }) { gameFile ->
                            GameItem(
                                gameFile = gameFile,
                                showTitle = viewOptions.showTitles,
                                onClick = { onGameClick(gameFile) },
                                onLongClick = { gamePropertiesSheetGamePath = gameFile.getPath() },
                            )
                        }
                    }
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
    moreButtonPlacement: MoreButtonPlacement,
    moreActionPlacements: Map<MoreAction, MoreActionPlacement>,
    onTitleClick: () -> Unit,
    onMoreActionClick: (MoreAction) -> Unit,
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
                moreButtonPlacement,
                moreActionPlacements,
                onMoreActionClick,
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
                    actions = {
                        val topBarActions = moreActionPlacements.actionsIn(MoreActionPlacement.TopBar)
                        val menuActions = moreActionPlacements.actionsIn(MoreActionPlacement.MoreMenu)
                        val showMoreButton = moreButtonPlacement == MoreButtonPlacement.TopBar

                        topBarActions.forEach { action ->
                            TopBarAction(
                                action = action,
                                onClick = { onMoreActionClick(action) },
                            )
                        }
                        if (showMoreButton) {
                            TopBarMoreButton(
                                menuActions = menuActions,
                                onMoreActionClick = onMoreActionClick,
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
                        moreButtonPlacement = moreButtonPlacement,
                        moreActionPlacements = moreActionPlacements,
                        onMoreActionClick = onMoreActionClick,
                        menuOffset = DpOffset(0.dp, -HomeScreenStyle.current.menuAnchorSpacing),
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
                moreButtonPlacement,
                moreActionPlacements,
                onMoreActionClick,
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
    moreButtonPlacement: MoreButtonPlacement,
    moreActionPlacements: Map<MoreAction, MoreActionPlacement>,
    onMoreActionClick: (MoreAction) -> Unit,
) {
    // Shift the menu sideways so it doesn't cover the nav bar
    val menuClearance = navigationDimensions.barSize + HomeScreenStyle.current.menuAnchorSpacing
    val menuOffsetX = when (edge) {
        NavigationPosition.Edge.Start -> menuClearance
        NavigationPosition.Edge.End -> -menuClearance
    }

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
            moreButtonPlacement = moreButtonPlacement,
            moreActionPlacements = moreActionPlacements,
            onMoreActionClick = onMoreActionClick,
            menuOffset = DpOffset(menuOffsetX, 0.dp),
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
    moreButtonPlacement: MoreButtonPlacement,
    moreActionPlacements: Map<MoreAction, MoreActionPlacement>,
    onMoreActionClick: (MoreAction) -> Unit,
    menuOffset: DpOffset,
    modifier: Modifier = Modifier,
) {
    var moreOpen by rememberSaveable { mutableStateOf(false) }

    val navigationBarActions = moreActionPlacements.actionsIn(MoreActionPlacement.NavigationBar)
    val menuActions = moreActionPlacements.actionsIn(MoreActionPlacement.MoreMenu)
    val showMoreButton = moreButtonPlacement == MoreButtonPlacement.NavigationBar

    val actions: @Composable FloatingNavigationBarActionScope.() -> Unit = {
        navigationBarActions.forEach { action ->
            Action(
                onClick = { onMoreActionClick(action) },
                painter = painterResource(action.icon),
                contentDescription = stringResource(action.label),
            )
        }
        if (showMoreButton) {
            Box {
                Action(
                    onClick = { moreOpen = true },
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.more_settings),
                    highlighted = moreOpen,
                )
                MoreMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false },
                    actions = menuActions,
                    onMoreActionClick = onMoreActionClick,
                    offset = menuOffset,
                )
            }
        }
    }

    FloatingNavigationBar(
        state = state,
        modifier = modifier,
        dimensions = dimensions,
        orientation = orientation,
        style = style,
        actions = actions.takeIf { navigationBarActions.isNotEmpty() || showMoreButton },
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
private fun TopBarAction(action: MoreAction, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(action.icon),
            contentDescription = stringResource(action.label),
        )
    }
}

@Composable
private fun TopBarMoreButton(
    menuActions: List<MoreAction>,
    onMoreActionClick: (MoreAction) -> Unit,
) {
    var moreOpen by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { moreOpen = true },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (moreOpen) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    Color.Transparent
                },
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.more_settings),
            )
        }
        MoreMenu(
            expanded = moreOpen,
            onDismissRequest = { moreOpen = false },
            actions = menuActions,
            onMoreActionClick = onMoreActionClick,
        )
    }
}

@Composable
private fun MoreMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    actions: List<MoreAction>,
    onMoreActionClick: (MoreAction) -> Unit,
    offset: DpOffset = DpOffset.Zero,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        modifier = Modifier.widthIn(min = HomeScreenStyle.current.menuMinWidth),
        shape = RoundedCornerShape(HomeScreenStyle.current.menuCornerRadius),
    ) {
        actions.forEach { action ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(action.label),
                        style = HomeScreenStyle.current.menuItemTextStyle,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(action.icon),
                        contentDescription = null,
                        modifier = Modifier.size(HomeScreenStyle.current.menuIconSize),
                    )
                },
                onClick = {
                    onDismissRequest()
                    onMoreActionClick(action)
                },
                modifier = Modifier
                    .padding(horizontal = HomeScreenStyle.current.menuItemInset)
                    .clip(RoundedCornerShape(HomeScreenStyle.current.menuItemCornerRadius)),
            )
        }
    }
}

@Composable
private fun AddGamesButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(start = 32.dp, top = 24.dp, end = 40.dp, bottom = 24.dp),
    ) {
        Icon(
            painter = painterResource(MoreAction.AddGames.icon),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(
            text = stringResource(R.string.more_action_add_games),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun GameItem(
    gameFile: GameFile,
    showTitle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val title = gameFile.getTitle(GameFileCacheManager.getTitleDatabase())
    var coverMissing by remember { mutableStateOf(false) }
    val showTitleOnCover = !showTitle && coverMissing

    Column(
        modifier = Modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(HomeScreenStyle.current.coverPadding)
    ) {
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(gameFile)
                    .error(R.drawable.no_banner)
                    .build(),
                contentDescription = title.takeUnless { showTitle || showTitleOnCover },
                contentScale = ContentScale.Crop,
                imageLoader = CoilUtils.imageLoader,
                onSuccess = { coverMissing = false },
                onError = { coverMissing = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(HomeScreenStyle.current.coverAspectRatio)
            )
            if (showTitleOnCover) {
                Text(
                    text = title,
                    color = Color.White,
                    style = HomeScreenStyle.current.gameTitleStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(HomeScreenStyle.current.coverTitlePadding),
                )
            }
        }
        if (showTitle) {
            Text(
                text = title,
                style = HomeScreenStyle.current.gameTitleStyle,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HomeScreenStyle.current.gameTitleSpacing),
            )
        }
    }
}

private sealed class NavigationPosition {
    data object Bottom : NavigationPosition()

    data class Side(val edge: Edge) : NavigationPosition()

    enum class Edge(val insetsSide: WindowInsetsSides) {
        Start(WindowInsetsSides.Start),
        End(WindowInsetsSides.End),
    }
}

private fun Map<MoreAction, MoreActionPlacement>.actionsIn(placement: MoreActionPlacement) =
    MoreAction.entries.filter { getValue(it) == placement }
