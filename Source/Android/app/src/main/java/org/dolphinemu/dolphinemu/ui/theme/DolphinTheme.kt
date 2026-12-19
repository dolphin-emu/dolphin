// SPDX-License-Identifier: GPL-2.0-or-later

package org.dolphinemu.dolphinemu.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.AttrRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.android.material.color.MaterialColors
import androidx.appcompat.R as AppCompatR
import com.google.android.material.R as MaterialR

object DolphinTheme {
    val scaffoldPadding = 16.dp
    val fabClearancePadding = 80.dp
}

@Composable
fun DolphinTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val colorScheme = remember(context, isDark) { context.toDolphinColorScheme(isDark) }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@Composable
fun PreviewTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme(),
        content = content
    )
}

private fun Context.toDolphinColorScheme(isDark: Boolean): ColorScheme {
    fun attr(@AttrRes attr: Int) = Color(MaterialColors.getColor(this, attr, 0))

    return if (isDark) {
        darkColorScheme(
            primary = attr(AppCompatR.attr.colorPrimary),
            onPrimary = attr(MaterialR.attr.colorOnPrimary),
            primaryContainer = attr(MaterialR.attr.colorPrimaryContainer),
            onPrimaryContainer = attr(MaterialR.attr.colorOnPrimaryContainer),
            secondary = attr(MaterialR.attr.colorSecondary),
            onSecondary = attr(MaterialR.attr.colorOnSecondary),
            secondaryContainer = attr(MaterialR.attr.colorSecondaryContainer),
            onSecondaryContainer = attr(MaterialR.attr.colorOnSecondaryContainer),
            secondaryFixedDim = attr(MaterialR.attr.colorSecondaryFixedDim),
            tertiary = attr(MaterialR.attr.colorTertiary),
            onTertiary = attr(MaterialR.attr.colorOnTertiary),
            tertiaryContainer = attr(MaterialR.attr.colorTertiaryContainer),
            onTertiaryContainer = attr(MaterialR.attr.colorOnTertiaryContainer),
            error = attr(AppCompatR.attr.colorError),
            onError = attr(MaterialR.attr.colorOnError),
            errorContainer = attr(MaterialR.attr.colorErrorContainer),
            onErrorContainer = attr(MaterialR.attr.colorOnErrorContainer),
            background = attr(android.R.attr.colorBackground),
            onBackground = attr(MaterialR.attr.colorOnBackground),
            surface = attr(MaterialR.attr.colorSurface),
            onSurface = attr(MaterialR.attr.colorOnSurface),
            surfaceVariant = attr(MaterialR.attr.colorSurfaceVariant),
            onSurfaceVariant = attr(MaterialR.attr.colorOnSurfaceVariant),
            surfaceContainer = attr(MaterialR.attr.colorSurfaceContainer),
            surfaceContainerHigh = attr(MaterialR.attr.colorSurfaceContainerHigh),
            surfaceContainerLowest = attr(MaterialR.attr.colorSurfaceContainerLowest),
            surfaceContainerLow = attr(MaterialR.attr.colorSurfaceContainerLow),
            surfaceContainerHighest = attr(MaterialR.attr.colorSurfaceContainerHighest),
            surfaceBright = attr(MaterialR.attr.colorSurfaceBright),
            surfaceDim = attr(MaterialR.attr.colorSurfaceDim),
            outlineVariant = attr(MaterialR.attr.colorOutlineVariant),
            outline = attr(MaterialR.attr.colorOutline),
            inverseSurface = attr(MaterialR.attr.colorSurfaceInverse),
            inverseOnSurface = attr(MaterialR.attr.colorOnSurfaceInverse),
            inversePrimary = attr(MaterialR.attr.colorPrimaryInverse),
        )
    } else {
        lightColorScheme(
            primary = attr(AppCompatR.attr.colorPrimary),
            onPrimary = attr(MaterialR.attr.colorOnPrimary),
            primaryContainer = attr(MaterialR.attr.colorPrimaryContainer),
            onPrimaryContainer = attr(MaterialR.attr.colorOnPrimaryContainer),
            secondary = attr(MaterialR.attr.colorSecondary),
            onSecondary = attr(MaterialR.attr.colorOnSecondary),
            secondaryContainer = attr(MaterialR.attr.colorSecondaryContainer),
            onSecondaryContainer = attr(MaterialR.attr.colorOnSecondaryContainer),
            secondaryFixedDim = attr(MaterialR.attr.colorSecondaryFixedDim),
            tertiary = attr(MaterialR.attr.colorTertiary),
            onTertiary = attr(MaterialR.attr.colorOnTertiary),
            tertiaryContainer = attr(MaterialR.attr.colorTertiaryContainer),
            onTertiaryContainer = attr(MaterialR.attr.colorOnTertiaryContainer),
            error = attr(AppCompatR.attr.colorError),
            onError = attr(MaterialR.attr.colorOnError),
            errorContainer = attr(MaterialR.attr.colorErrorContainer),
            onErrorContainer = attr(MaterialR.attr.colorOnErrorContainer),
            background = attr(android.R.attr.colorBackground),
            onBackground = attr(MaterialR.attr.colorOnBackground),
            surface = attr(MaterialR.attr.colorSurface),
            onSurface = attr(MaterialR.attr.colorOnSurface),
            surfaceVariant = attr(MaterialR.attr.colorSurfaceVariant),
            onSurfaceVariant = attr(MaterialR.attr.colorOnSurfaceVariant),
            surfaceContainer = attr(MaterialR.attr.colorSurfaceContainer),
            surfaceContainerHigh = attr(MaterialR.attr.colorSurfaceContainerHigh),
            surfaceContainerLowest = attr(MaterialR.attr.colorSurfaceContainerLowest),
            surfaceContainerLow = attr(MaterialR.attr.colorSurfaceContainerLow),
            surfaceContainerHighest = attr(MaterialR.attr.colorSurfaceContainerHighest),
            surfaceBright = attr(MaterialR.attr.colorSurfaceBright),
            surfaceDim = attr(MaterialR.attr.colorSurfaceDim),
            outlineVariant = attr(MaterialR.attr.colorOutlineVariant),
            outline = attr(MaterialR.attr.colorOutline),
            inverseSurface = attr(MaterialR.attr.colorSurfaceInverse),
            inverseOnSurface = attr(MaterialR.attr.colorOnSurfaceInverse),
            inversePrimary = attr(MaterialR.attr.colorPrimaryInverse),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DolphinScaffold(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val isCompactLandscape = with(LocalConfiguration.current) {
        orientation == Configuration.ORIENTATION_LANDSCAPE && smallestScreenWidthDp < 600
    }

    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.then(
            if (isCompactLandscape) Modifier
            else Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
        ),
        topBar = {
            if (isCompactLandscape) {
                TopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                )
            } else {
                MediumTopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = topAppBarScrollBehavior,
                )
            }
        },
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

@Composable
fun MenuSpacer() = Spacer(modifier = Modifier.height(16.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutlinedBox(
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fadeContentTop: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .padding(top = 8.dp)
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        OutlinedTextFieldDefaults.DecorationBox(
            value = "chatText",
            innerTextField = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    content()
                    if (fadeContentTop) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surface,
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }
            },
            enabled = true,
            singleLine = false,
            contentPadding = if (fadeContentTop) {
                OutlinedTextFieldDefaults.contentPadding(top = 0.dp)
            } else {
                OutlinedTextFieldDefaults.contentPadding()
            },
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            label = { label() },
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = true,
                    isError = false,
                    interactionSource = interactionSource,
                    colors = OutlinedTextFieldDefaults.colors(),
                )
            }
        )
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
            )
        }
    }
}

@Composable
fun ReadOnlyTextField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    textStyle: TextStyle? = null,
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = trailingIcon,
            textStyle = textStyle ?: LocalTextStyle.current,
            modifier = Modifier.fillMaxWidth()
        )
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 8.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(onClick = onClick)
            )
        }
    }
}

// A copy-paste of the internal function used in rememberModalBottomSheetState since
// rememberModalBottomSheetState doesn't expose a way to set the initial value.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSheetState(
    skipPartiallyExpanded: Boolean = false,
    confirmValueChange: (SheetValue) -> Boolean = { true },
    initialValue: SheetValue = Hidden,
    skipHiddenState: Boolean = false,
    positionalThreshold: Dp = 56.dp,
    velocityThreshold: Dp = 125.dp,
): SheetState {
    val density = LocalDensity.current
    val positionalThresholdToPx = { with(density) { positionalThreshold.toPx() } }
    val velocityThresholdToPx = { with(density) { velocityThreshold.toPx() } }
    return rememberSaveable(
        skipPartiallyExpanded,
        confirmValueChange,
        skipHiddenState,
        saver =
            SheetState.Saver(
                skipPartiallyExpanded = skipPartiallyExpanded,
                positionalThreshold = positionalThresholdToPx,
                velocityThreshold = velocityThresholdToPx,
                confirmValueChange = confirmValueChange,
                skipHiddenState = skipHiddenState,
            ),
    ) {
        SheetState(
            skipPartiallyExpanded,
            positionalThresholdToPx,
            velocityThresholdToPx,
            initialValue,
            confirmValueChange,
            skipHiddenState,
        )
    }
}

@Composable
fun Modifier.bottomFadeOverlay(
    scrollState: ScrollState,
    fadeHeight: Dp,
): Modifier {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val bottomPaddingPx = with(LocalDensity.current) {
        fadeHeight.toPx()
    }
    val fadeDelayPx = with(LocalDensity.current) { 8.dp.toPx() }
    val fadeDurationPx = with(LocalDensity.current) { 48.dp.toPx() }
    val scrollProgress by remember {
        derivedStateOf {
            if (bottomPaddingPx <= 0f) 1f
            else ((scrollState.value.coerceAtLeast(0) - fadeDelayPx) / fadeDurationPx)
                .coerceIn(0f, 1f)
        }
    }
    val surfaceStopFraction = (scrollProgress * 2f).coerceIn(0f, 1f)
    val transparentStopFraction = ((scrollProgress * 2f) - 1f).coerceIn(0f, 1f)

    return drawWithContent {
        drawContent()
        if (transparentStopFraction < 1f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        transparentStopFraction to Color.Transparent,
                        surfaceStopFraction to surfaceColor,
                        1f to surfaceColor,
                    ),
                    startY = size.height - bottomPaddingPx,
                    endY = size.height,
                ),
                topLeft = Offset(0f, size.height - bottomPaddingPx),
                size = Size(size.width, bottomPaddingPx),
            )
        }
    }
}
