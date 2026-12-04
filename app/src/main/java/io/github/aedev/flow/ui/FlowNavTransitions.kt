package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.graphics.TransformOrigin
import androidx.navigation.NavBackStackEntry
import io.github.aedev.flow.ui.components.layout.navigation.FlowTab
import io.github.aedev.flow.ui.theme.NavigationMotion

internal enum class NavTransitionKind {
    NONE,
    TAB,
    PAGE,
}

private val INSTANT_ROUTES =
    setOf(
        MUSIC_PLAYER_ROUTE_PATTERN,
        LINKED_PLAYLIST_ROUTE_PATTERN,
        PLAYER_ROUTE_PATTERN,
        ON_REPEAT_SHUFFLE_ROUTE,
        WIDGET_PLAYLIST_ROUTE,
    )

internal fun navTransitionKind(
    fromRoute: String?,
    fromTab: FlowTab?,
    toRoute: String?,
    toTab: FlowTab?,
    searchIsTab: Boolean,
): NavTransitionKind {
    if (fromRoute in INSTANT_ROUTES || toRoute in INSTANT_ROUTES) return NavTransitionKind.NONE
    val searchInvolved = fromTab == FlowTab.Search || toTab == FlowTab.Search
    val twoTabs = fromTab != null && toTab != null && fromTab != toTab
    return if (twoTabs && (!searchInvolved || searchIsTab)) NavTransitionKind.TAB else NavTransitionKind.PAGE
}

internal class FlowNavTransitions(
    private val searchIsTab: () -> Boolean,
    private val reducedMotion: () -> Boolean = { false },
) {
    private fun pageSlide() = if (reducedMotion()) NavigationMotion.PageSlideBrisk else NavigationMotion.PageSlide

    private var tabTapTargetId: String? = null

    fun markTabTap(entryId: String?) {
        tabTapTargetId = entryId
    }

    private fun NavBackStackEntry.isShortsCard(): Boolean =
        destination.route == SHORTS_ROUTE_PATTERN && flowTab() == null

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int {
        val fromIdx = initialState.flowTab()?.ordinal ?: 0
        val toIdx = targetState.flowTab()?.ordinal ?: 0
        return if (toIdx >= fromIdx) 1 else -1
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.kind(): NavTransitionKind {
        val tapTarget = tabTapTargetId
        if (tapTarget != targetState.id) tabTapTargetId = null
        val kind =
            navTransitionKind(
                fromRoute = initialState.destination.route,
                fromTab = initialState.flowTab(),
                toRoute = targetState.destination.route,
                toTab = targetState.flowTab(),
                searchIsTab = searchIsTab(),
            )
        val tabSwitch = kind == NavTransitionKind.TAB || (kind == NavTransitionKind.PAGE && tapTarget == targetState.id)
        return if (tabSwitch) NavTransitionKind.TAB else kind
    }

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            // Short card from Home/Search/Channel/Library: solid YouTube-style center scale expand
            targetState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(CARD_OPEN_MS, easing = NavigationMotion.SilkOutEasing),
                    initialScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeIn(tween(90, easing = NavigationMotion.SilkOutEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> {
                        val dir = tabDirection()
                        slideInHorizontally(
                            animationSpec = tween(TAB_SLIDE_MS, easing = NavigationMotion.SilkOutEasing),
                            initialOffsetX = { (it * TAB_ENTER_SHIFT * dir).toInt() },
                        ) + fadeIn(tween(TAB_FADE_IN_MS, easing = NavigationMotion.SilkOutEasing))
                    }
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.Start, pageSlide())
                }
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Underlying screen stays solid & static while Short card scales on top (zero ghosting, locked 60/120fps)
            targetState.isShortsCard() ->
                fadeOut(tween(40, delayMillis = CARD_OPEN_MS - 35, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> {
                        val dir = tabDirection()
                        slideOutHorizontally(
                            animationSpec = tween(TAB_EXIT_SLIDE_MS, easing = NavigationMotion.SilkInOutEasing),
                            targetOffsetX = { (-it * TAB_EXIT_SHIFT * dir).toInt() },
                        ) + fadeOut(tween(TAB_FADE_OUT_MS, easing = FastOutLinearInEasing))
                    }
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.Start, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            // Returning screen stays solid underneath while Short card cleanly shrinks to center
            initialState.isShortsCard() -> EnterTransition.None

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> {
                        val dir = tabDirection()
                        slideInHorizontally(
                            animationSpec = tween(TAB_SLIDE_MS, easing = NavigationMotion.SilkOutEasing),
                            initialOffsetX = { (it * TAB_ENTER_SHIFT * dir).toInt() },
                        ) + fadeIn(tween(TAB_FADE_IN_MS, easing = NavigationMotion.SilkOutEasing))
                    }
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.End, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Short card back: stays opaque while shrinking to center, fades only in final 75ms -> zero ghosting!
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(CARD_CLOSE_MS, easing = NavigationMotion.SilkInOutEasing),
                    targetScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(75, delayMillis = CARD_CLOSE_MS - 75, easing = FastOutLinearInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> {
                        val dir = tabDirection()
                        slideOutHorizontally(
                            animationSpec = tween(TAB_EXIT_SLIDE_MS, easing = NavigationMotion.SilkInOutEasing),
                            targetOffsetX = { (-it * TAB_EXIT_SHIFT * dir).toInt() },
                        ) + fadeOut(tween(TAB_FADE_OUT_MS, easing = FastOutLinearInEasing))
                    }
                    // Settings / Channel / Detail back: clean solid slide-out off right edge (zero hard cut)
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.End, pageSlide())
                }
        }
    }

    val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
        when {
            initialState.isShortsCard() -> EnterTransition.None

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.End, predictiveBackSpec()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val predictivePopExit: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = {
        when {
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    targetScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.End, predictiveBackSpec())
                }
        }
    }

    private fun <T> predictiveBackSpec() = tween<T>(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
}

private const val TAB_SLIDE_MS = 290
private const val TAB_EXIT_SLIDE_MS = 220
private const val TAB_FADE_IN_MS = 210
private const val TAB_FADE_OUT_MS = 110
private const val TAB_ENTER_SHIFT = 0.14f
private const val TAB_EXIT_SHIFT = 0.08f
private const val CARD_OPEN_MS = 260
private const val CARD_CLOSE_MS = 230
private const val CARD_CENTER_MIN_SCALE = 0.82f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 4
