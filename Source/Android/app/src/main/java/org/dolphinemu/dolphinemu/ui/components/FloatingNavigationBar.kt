// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Ease
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

private const val HIGHLIGHT_DURATION_MS = 200

enum class FloatingNavigationBarOrientation {
    Horizontal,

    Vertical,
}

enum class FloatingNavigationBarStyle {
    Separated,

    Combined,
}

@Immutable
data class FloatingNavigationBarDimensions(
    val barSize: Dp,
    val buttonSize: Dp,
    val tabSpacing: Dp,
    val pillPadding: Dp,
    val actionSpacing: Dp,
    val bottomMargin: Dp,
    val iconSize: Dp,
    val dividerPadding: Dp,
)

@Immutable
data class FloatingNavigationBarColors(
    val container: Color,
    val content: Color,
    val highlight: Color,
    val pressed: Color,
    val divider: Color,
)

object FloatingNavigationBarDefaults {
    val ShadowElevation = 6.dp

    fun dimensions() = FloatingNavigationBarDimensions(
        barSize = 64.dp,
        buttonSize = 52.dp,
        tabSpacing = 12.dp,
        pillPadding = 8.dp,
        actionSpacing = 10.dp,
        bottomMargin = 16.dp,
        iconSize = 24.dp,
        dividerPadding = 16.dp,
    )

    @Composable
    fun colors(): FloatingNavigationBarColors {
        val isDark = isSystemInDarkTheme()
        val colorScheme = MaterialTheme.colorScheme

        return FloatingNavigationBarColors(
            container = if (isDark) {
                colorScheme.surfaceContainerHigh
            } else {
                colorScheme.surfaceContainerHighest
            },
            content = colorScheme.onSecondaryContainer,
            highlight = if (isDark) {
                colorScheme.secondaryContainer
            } else {
                colorScheme.secondaryFixedDim
            },
            pressed = colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
            divider = colorScheme.outlineVariant,
        )
    }
}

@Stable
class FloatingNavigationBarState(initialTab: Int) {
    internal var highlight by mutableStateOf<Highlight>(Highlight.Tab(initialTab))
        private set

    fun animateTo(index: Int) {
        highlight = Highlight.Tab(index)
    }

    fun jumpTo(position: Float) {
        highlight = Highlight.Position(position)
    }

    internal sealed interface Highlight {
        fun strengthOf(index: Int): Float

        fun isSelected(index: Int): Boolean

        data class Tab(val index: Int) : Highlight {
            override fun strengthOf(index: Int) = if (index == this.index) 1f else 0f

            override fun isSelected(index: Int) = index == this.index
        }

        data class Position(val position: Float) : Highlight {
            override fun strengthOf(index: Int) = (1f - abs(position - index)).coerceAtLeast(0f)

            override fun isSelected(index: Int) = index == position.roundToInt()
        }
    }
}

@Composable
fun rememberFloatingNavigationBarState(initialTab: Int = 0): FloatingNavigationBarState =
    remember { FloatingNavigationBarState(initialTab) }

@Stable
class FloatingNavigationBarTabScope internal constructor(
    private val state: FloatingNavigationBarState,
    private val colors: FloatingNavigationBarColors,
    private val dimensions: FloatingNavigationBarDimensions,
) {
    @Composable
    fun Tab(
        index: Int,
        onClick: () -> Unit,
        painter: Painter,
        contentDescription: String,
        modifier: Modifier = Modifier,
    ) {
        val highlightAlpha = remember(state, index) {
            Animatable(state.highlight.strengthOf(index))
        }
        LaunchedEffect(state, index) {
            snapshotFlow { state.highlight }.collectLatest { highlight ->
                val strength = highlight.strengthOf(index)
                when (highlight) {
                    is FloatingNavigationBarState.Highlight.Position ->
                        highlightAlpha.snapTo(strength)

                    is FloatingNavigationBarState.Highlight.Tab -> highlightAlpha.animateTo(
                        strength,
                        tween(HIGHLIGHT_DURATION_MS, easing = Ease),
                    )
                }
            }
        }

        val selected by remember(state, index) {
            derivedStateOf { state.highlight.isSelected(index) }
        }

        val interactionSource = remember { MutableInteractionSource() }

        BarButton(
            colors = colors,
            size = dimensions.buttonSize,
            highlightAlpha = { highlightAlpha.value },
            interactionSource = interactionSource,
            modifier = modifier.selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        ) {
            Icon(painter, contentDescription, Modifier.size(dimensions.iconSize))
        }
    }
}

@Stable
class FloatingNavigationBarActionScope internal constructor(
    private val colors: FloatingNavigationBarColors,
    private val dimensions: FloatingNavigationBarDimensions,
    private val style: FloatingNavigationBarStyle,
) {
    @Composable
    fun Action(
        onClick: () -> Unit,
        painter: Painter,
        contentDescription: String,
        modifier: Modifier = Modifier,
        highlighted: Boolean = false,
    ) {
        val highlightAlpha = animateFloatAsState(
            targetValue = if (highlighted) 1f else 0f,
            animationSpec = tween(HIGHLIGHT_DURATION_MS, easing = Ease),
            label = "highlightAlpha",
        )

        when (style) {
            FloatingNavigationBarStyle.Separated -> BarSurface(colors, modifier) {
                Box(
                    modifier = Modifier.size(dimensions.barSize),
                    contentAlignment = Alignment.Center,
                ) {
                    ActionButton(
                        colors = colors,
                        dimensions = dimensions,
                        highlightAlpha = { highlightAlpha.value },
                        onClick = onClick,
                        painter = painter,
                        contentDescription = contentDescription,
                    )
                }
            }

            FloatingNavigationBarStyle.Combined -> ActionButton(
                colors = colors,
                dimensions = dimensions,
                highlightAlpha = { highlightAlpha.value },
                onClick = onClick,
                painter = painter,
                contentDescription = contentDescription,
                modifier = modifier,
            )
        }
    }
}

@Composable
fun FloatingNavigationBar(
    state: FloatingNavigationBarState,
    modifier: Modifier = Modifier,
    colors: FloatingNavigationBarColors = FloatingNavigationBarDefaults.colors(),
    dimensions: FloatingNavigationBarDimensions = FloatingNavigationBarDefaults.dimensions(),
    orientation: FloatingNavigationBarOrientation = FloatingNavigationBarOrientation.Horizontal,
    style: FloatingNavigationBarStyle = FloatingNavigationBarStyle.Separated,
    actions: (@Composable FloatingNavigationBarActionScope.() -> Unit)? = null,
    tabs: (@Composable FloatingNavigationBarTabScope.() -> Unit)? = null,
) {
    val scope = remember(state, colors, dimensions) {
        FloatingNavigationBarTabScope(state, colors, dimensions)
    }
    val actionScope = remember(colors, dimensions, style) {
        FloatingNavigationBarActionScope(colors, dimensions, style)
    }

    when (style) {
        FloatingNavigationBarStyle.Separated -> OrientedLayout(
            orientation = orientation,
            spacing = dimensions.actionSpacing,
            modifier = modifier,
        ) {
            tabs?.let { tabContent ->
                BarSurface(colors) {
                    OrientedLayout(
                        orientation = orientation,
                        spacing = dimensions.tabSpacing,
                        thickness = dimensions.barSize,
                        endPadding = dimensions.pillPadding,
                    ) {
                        scope.tabContent()
                    }
                }
            }

            actions?.let { actionScope.it() }
        }

        FloatingNavigationBarStyle.Combined -> BarSurface(colors, modifier) {
            OrientedLayout(
                orientation = orientation,
                spacing = dimensions.tabSpacing,
                thickness = dimensions.barSize,
                endPadding = dimensions.pillPadding,
            ) {
                tabs?.let { scope.it() }

                if (tabs != null && actions != null) {
                    Divider(orientation, colors, dimensions)
                }

                actions?.let { actionScope.it() }
            }
        }
    }
}

@Composable
private fun ActionButton(
    colors: FloatingNavigationBarColors,
    dimensions: FloatingNavigationBarDimensions,
    highlightAlpha: () -> Float,
    onClick: () -> Unit,
    painter: Painter,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    BarButton(
        colors = colors,
        size = dimensions.buttonSize,
        highlightAlpha = highlightAlpha,
        interactionSource = interactionSource,
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        ),
    ) {
        Icon(painter, contentDescription, Modifier.size(dimensions.iconSize))
    }
}

@Composable
private fun BarButton(
    colors: FloatingNavigationBarColors,
    size: Dp,
    highlightAlpha: () -> Float,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val pressedAlpha = animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(HIGHLIGHT_DURATION_MS, easing = Ease),
        label = "pressedAlpha",
    )

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(colors.pressed, alpha = pressedAlpha.value)
                drawCircle(colors.highlight, alpha = highlightAlpha())
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun OrientedLayout(
    orientation: FloatingNavigationBarOrientation,
    spacing: Dp,
    modifier: Modifier = Modifier,
    thickness: Dp = Dp.Unspecified,
    endPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    when (orientation) {
        FloatingNavigationBarOrientation.Horizontal -> Row(
            modifier = modifier
                .height(thickness)
                .padding(horizontal = endPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }

        FloatingNavigationBarOrientation.Vertical -> Column(
            modifier = modifier
                .width(thickness)
                .padding(vertical = endPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

@Composable
private fun BarSurface(
    colors: FloatingNavigationBarColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
        shadowElevation = FloatingNavigationBarDefaults.ShadowElevation,
        content = content,
    )
}

@Composable
private fun Divider(
    orientation: FloatingNavigationBarOrientation,
    colors: FloatingNavigationBarColors,
    dimensions: FloatingNavigationBarDimensions,
) {
    when (orientation) {
        FloatingNavigationBarOrientation.Horizontal -> VerticalDivider(
            modifier = Modifier.padding(vertical = dimensions.dividerPadding),
            color = colors.divider,
        )

        FloatingNavigationBarOrientation.Vertical -> HorizontalDivider(
            modifier = Modifier.padding(horizontal = dimensions.dividerPadding),
            color = colors.divider,
        )
    }
}
