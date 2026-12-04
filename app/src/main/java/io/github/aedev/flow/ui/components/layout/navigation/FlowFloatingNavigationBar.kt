package io.github.aedev.flow.ui.components.layout.navigation

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import io.github.aedev.flow.ui.ShortsOpenOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.NavBarLook
import kotlin.math.roundToInt

private data class FloatingNavSlot(
    val tab: FlowTab?,
    val name: String,
)

@Composable
internal fun FlowFloatingNavigationBar(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    look: NavBarLook,
    collapsed: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (barTabs, overflowTabs) = splitTabsForOverflow(tabs, MAX_BAR_TABS)
    val moreName = stringResource(R.string.nav_more)
    val slots =
        barTabs.map { FloatingNavSlot(it, stringResource(it.labelRes)) } +
            listOfNotNull(FloatingNavSlot(null, moreName).takeIf { overflowTabs.isNotEmpty() })

    val selectedIndex =
        when (selectedTab) {
            null -> 0
            in barTabs -> barTabs.indexOf(selectedTab)
            in overflowTabs -> slots.lastIndex
            else -> 0
        }.coerceIn(0, (slots.size - 1).coerceAtLeast(0))

    val haptics = LocalHapticFeedback.current
    val hostView = LocalView.current
    var menuOpen by remember { mutableStateOf(false) }
    val backdrop = LocalNavBarBackdrop.current
    val pillPos = remember { object { var offset = Offset.Zero } }

    // Ultra-smooth spring slide animation for Claude inner pill
    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 460f,
        ),
        label = "claudeNavPillSlide",
    )

    val hasLiveBlur = false
    val outerGlassBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD41A242B),
                Color(0xE6101418),
            ),
        )
    }
    val outerBorderBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
            ),
        )
    }
    val innerPillBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.14f),
            ),
        )
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    ShortNavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(CircleShape)

                    .border(1.dp, outerBorderBrush, CircleShape),
        ) {
            // Real-time YouTube-style blurred backdrop layer (Android 12+ GPU RenderEffect)
            if (hasLiveBlur && backdrop != null) {
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .blur(radius = 26.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            .drawBehind {
                                if (backdrop.layer.size.width > 0 && backdrop.layer.size.height > 0) {
                                    translate(
                                        left = backdrop.contentOffsetInRoot.x - pillPos.offset.x,
                                        top = backdrop.contentOffsetInRoot.y - pillPos.offset.y,
                                    ) {
                                        drawLayer(backdrop.layer)
                                    }
                                }
                            },
                )
            }

            // Frosted glass tint & tab content
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(outerGlassBrush, CircleShape)
                        .padding(3.dp),
            ) {
                if (slots.isNotEmpty()) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val slotWidthPx = constraints.maxWidth.toFloat() / slots.size
                        val slotWidthDp = maxWidth / slots.size

                        // Sliding Claude full-height inner pill
                        Box(
                            modifier =
                                Modifier
                                    .offset { IntOffset((animatedIndexState.value * slotWidthPx).roundToInt(), 0) }
                                    .width(slotWidthDp)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(innerPillBrush, CircleShape)
                                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                        )

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            slots.forEachIndexed { index, slot ->
                                val isSelected = index == selectedIndex
                                val contentColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.74f),
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "claudeNavColor",
                                )
                                val tabBoundsHolder = remember(slot.tab) { LayoutBoundsHolder() }
                                Box(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .layoutBounds(tabBoundsHolder)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val tab = slot.tab
                                                    if (tab == FlowTab.Shorts) {
                                                        tabBoundsHolder.bounds?.boundsInWindow?.let { b ->
                                                            ShortsOpenOrigin.setTabBounds(b.left, b.top, b.right, b.bottom, hostView.width, hostView.height)
                                                        }
                                                    }
                                                    when {
                                                        collapsed -> onExpand()
                                                        tab != null -> onTabSelected(tab)
                                                        overflowTabs.isNotEmpty() -> menuOpen = true
                                                    }
                                                },
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier =
                                            Modifier
                                                .padding(horizontal = 2.dp)
                                                .graphicsLayer {
                                                    scaleX = 1f
                                                    scaleY = 1f
                                                },
                                    ) {
                                        Icon(
                                            imageVector = slot.tab?.icon(isSelected) ?: Icons.Filled.MoreHoriz,
                                            contentDescription = slot.name,
                                            tint = contentColor,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = slot.name,
                                            color = contentColor,
                                            fontSize = 10.sp,
                                            letterSpacing = (-0.2).sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (overflowTabs.isNotEmpty()) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                        FlowTabOverflowMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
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
