package io.github.aedev.flow.ui.components.layout.navigation

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.NavBarLabels
import io.github.aedev.flow.ui.ShortsOpenOrigin

internal const val MAX_BAR_TABS = 5

@RequiresApi(Build.VERSION_CODES.S)
private fun createIosGlassRenderEffect(radiusPx: Float): RenderEffect {
    val blur = AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
    val vibrancyMatrix = ColorMatrix().apply { setSaturation(1.15f) }
    val vibrancy = AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(vibrancyMatrix))
    return AndroidRenderEffect.createChainEffect(blur, vibrancy).asComposeRenderEffect()
}

@Composable
internal fun FlowNavigationBar(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    modifier: Modifier = Modifier,
    labels: NavBarLabels = NavBarLabels.ALWAYS,
) {
    val (barTabs, overflowTabs) = splitTabsForOverflow(tabs, MAX_BAR_TABS)
    val haptics = LocalHapticFeedback.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val backdrop = LocalNavBarBackdrop.current
    val isShortsActive = selectedTab == FlowTab.Shorts
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val hasLiveBlur = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurRadiusPx = with(density) { 26.dp.toPx() }
    val blurOverscanPx = with(density) { 30.dp.toPx().roundToInt() }
    val iosGlassEffect =
        remember(blurRadiusPx, hasLiveBlur) {
            if (hasLiveBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                createIosGlassRenderEffect(blurRadiusPx)
            } else {
                null
            }
        }

    val glassTintBrush =
        remember(isShortsActive, isDarkSurface, hasLiveBlur) {
            when {
                isShortsActive ->
                    Brush.verticalGradient(
                        listOf(Color(0x681A1D26), Color(0x820F1118)),
                    )

                isDarkSurface && hasLiveBlur ->
                    Brush.verticalGradient(
                        listOf(Color(0x6E1B1E27), Color(0x88101219)),
                    )

                isDarkSurface ->
                    Brush.verticalGradient(
                        listOf(Color(0xD81A1D25), Color(0xEA0E1016)),
                    )

                hasLiveBlur ->
                    Brush.verticalGradient(
                        listOf(Color(0x98FFFFFF), Color(0xB4F6F7FA)),
                    )

                else ->
                    Brush.verticalGradient(
                        listOf(Color(0xE8FFFFFF), Color(0xF5F6F7FA)),
                    )
            }
        }

    val topSpecularBrush =
        remember(isShortsActive, isDarkSurface) {
            val sheen =
                if (isShortsActive || isDarkSurface) {
                    Color.White.copy(alpha = 0.12f)
                } else {
                    Color.White.copy(alpha = 0.35f)
                }
            Brush.verticalGradient(listOf(sheen, Color.Transparent))
        }

    val topRimColor =
        when {
            isShortsActive || isDarkSurface -> Color.White.copy(alpha = 0.24f)
            else -> Color.Black.copy(alpha = 0.11f)
        }
    val selectedColor = if (isShortsActive) Color.White else MaterialTheme.colorScheme.onSurface
    val unselectedColor = if (isShortsActive) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clipToBounds(),
    ) {
        if (hasLiveBlur && backdrop != null && iosGlassEffect != null) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .layout { measurable, constraints ->
                            val extra = blurOverscanPx
                            val h = constraints.maxHeight + extra
                            val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.place(0, -extra)
                            }
                        }.graphicsLayer {
                            renderEffect = iosGlassEffect
                            clip = true
                        }.drawBehind {
                            val layerH = backdrop.layer.size.height
                            if (backdrop.layer.size.width > 0 && layerH > 0) {
                                translate(left = 0f, top = size.height - layerH.toFloat()) {
                                    drawLayer(backdrop.layer)
                                }
                            }
                        },
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(glassTintBrush),
        ) {
            // Subtle iOS glass top specular sheen + crisp hairline rim
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(topSpecularBrush),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(topRimColor),
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            ShortNavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                        ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    barTabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val name = stringResource(tab.labelRes)
                        val tabBoundsHolder = remember(tab) { LayoutBoundsHolder() }
                        YouTubeNavBarItem(
                            icon = tab.icon(selected),
                            label = name,
                            showLabel = labels.shows(selected),
                            selected = selected,
                            tint = if (selected) selectedColor else unselectedColor,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tabBoundsHolder.bounds?.boundsInWindow?.let { b ->
                                    ShortsOpenOrigin.setTabBounds(b.left, b.top, b.right, b.bottom, hostView.width, hostView.height)
                                }
                                onTabSelected(tab)
                            },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .layoutBounds(tabBoundsHolder),
                        )
                    }

                    if (overflowTabs.isNotEmpty()) {
                        var expanded by remember { mutableStateOf(false) }
                        val selected = selectedTab in overflowTabs
                        val moreName = stringResource(R.string.nav_more)
                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            YouTubeNavBarItem(
                                icon = Icons.Filled.MoreHoriz,
                                label = moreName,
                                showLabel = labels.shows(selected),
                                selected = selected,
                                tint = if (selected) selectedColor else unselectedColor,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expanded = true
                                },
                                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                            )
                            FlowTabOverflowMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                tabs = overflowTabs,
                                selectedTab = selectedTab,
                                onTabSelected = onTabSelected,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeNavBarItem(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 34.dp),
                    onClick = onClick,
                ).padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (showLabel) null else label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun FlowTabBarItem(
    tab: FlowTab,
    selected: Boolean,
    onClick: () -> Unit,
    showsLabel: Boolean,
    iconPosition: NavigationItemIconPosition,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(tab.labelRes)
    ShortNavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = tab.icon(selected), contentDescription = if (showsLabel) null else name) },
        label = if (showsLabel) ({ Text(text = name) }) else null,
        iconPosition = iconPosition,
        modifier = modifier,
    )
}

@Composable
internal fun FlowOverflowBarItem(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    showsLabel: Boolean,
    iconPosition: NavigationItemIconPosition,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val name = stringResource(R.string.nav_more)
    Box(modifier = modifier, propagateMinConstraints = true) {
        ShortNavigationBarItem(
            selected = selectedTab in tabs,
            onClick = { expanded = true },
            icon = { Icon(imageVector = Icons.Filled.MoreHoriz, contentDescription = if (showsLabel) null else name) },
            label = if (showsLabel) ({ Text(text = name) }) else null,
            iconPosition = iconPosition,
        )
        FlowTabOverflowMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            tabs = tabs,
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
        )
    }
}

internal fun NavBarLabels.shows(selected: Boolean): Boolean =
    when (this) {
        NavBarLabels.ALWAYS -> true
        NavBarLabels.SELECTED -> selected
        NavBarLabels.NEVER -> false
    }
