package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
        return when {
            tabSwitch && reducedMotion() -> NavTransitionKind.NONE
            tabSwitch -> NavTransitionKind.TAB
            else -> kind
        }
    }

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            // Short card opened from Home / Search / Channel / Library: YouTube-style smooth center expand
            targetState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(CARD_OPEN_MS, easing = ButteryOpenEasing),
                    initialScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeIn(tween(95, easing = FastOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(
                            animationSpec = tween(TAB_OPEN_MS, easing = ButteryOpenEasing),
                            initialScale = TAB_MIN_SCALE,
                            transformOrigin = ShortsOpenOrigin.tabOrigin,
                        ) + fadeIn(tween(115, easing = FastOutSlowInEasing))
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.Start, pageSlide())
                }
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Underlying screen stays solid while incoming screen smoothly expands over it (zero blink, zero double-layer lag)
            targetState.isShortsCard() ->
                fadeOut(tween(40, delayMillis = CARD_OPEN_MS - 40, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(40, delayMillis = TAB_OPEN_MS - 40, easing = LinearEasing))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.Start, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            // Returning screen stays solid underneath while leaving screen animates cleanly out on top
            initialState.isShortsCard() -> EnterTransition.None

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> EnterTransition.None
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.End, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Short card back: YouTube-style clean shrink & vanish into screen center (zero off-center fade artifact)
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(CARD_CLOSE_MS, easing = ButteryCloseEasing),
                    targetScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(110, delayMillis = 65, easing = FastOutLinearInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        scaleOut(
                            animationSpec = tween(TAB_CLOSE_MS, easing = ButteryCloseEasing),
                            targetScale = TAB_MIN_SCALE,
                            transformOrigin = ShortsOpenOrigin.tabOrigin,
                        ) + fadeOut(tween(110, delayMillis = 55, easing = FastOutLinearInEasing))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.End, pageSlide())
                }
        }
    }

    val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
        when {
            initialState.isShortsCard() -> EnterTransition.None

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> EnterTransition.None
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.End, predictiveBackSpec()) { it / UNDERNEATH_SHARE }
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
                        scaleOut(
                            animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                            targetScale = TAB_MIN_SCALE,
                            transformOrigin = ShortsOpenOrigin.tabOrigin,
                        ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.End, predictiveBackSpec())
                }
        }
    }

    private fun <T> predictiveBackSpec() = tween<T>(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
}

private val ButteryOpenEasing = CubicBezierEasing(0.18f, 0.88f, 0.22f, 1.0f)
private val ButteryCloseEasing = CubicBezierEasing(0.30f, 0.0f, 0.15f, 1.0f)
private const val TAB_OPEN_MS = 210
private const val TAB_CLOSE_MS = 185
private const val TAB_MIN_SCALE = 0.91f
private const val CARD_OPEN_MS = 215
private const val CARD_CLOSE_MS = 195
private const val CARD_CENTER_MIN_SCALE = 0.80f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 4
