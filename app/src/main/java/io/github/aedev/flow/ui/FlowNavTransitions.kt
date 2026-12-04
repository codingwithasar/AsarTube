package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            targetState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(SHORTS_OPEN_MS, easing = AndroidAppOpenEasing),
                    initialScale = SHORTS_CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeIn(tween(SHORTS_OPEN_FADE_MS, easing = LinearOutSlowInEasing))

            toTab == FlowTab.Shorts && fromTab != FlowTab.Shorts ->
                scaleIn(
                    animationSpec = tween(SHORTS_OPEN_MS, easing = AndroidAppOpenEasing),
                    initialScale = SHORTS_TAB_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeIn(tween(SHORTS_OPEN_FADE_MS, easing = LinearOutSlowInEasing))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts && toTab != null ->
                scaleIn(
                    animationSpec = tween(SHORTS_TAB_RESTORE_MS, delayMillis = SHORTS_TAB_RESTORE_DELAY_MS, easing = AndroidAppOpenEasing),
                    initialScale = UNDERLYING_MIN_SCALE,
                ) + fadeIn(tween(130, delayMillis = SHORTS_TAB_RESTORE_DELAY_MS, easing = LinearOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> fadeIn(tween(110, delayMillis = 65))
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.Start, pageSlide())
                }
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            targetState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(SHORTS_OPEN_MS, easing = AndroidAppOpenEasing),
                    targetScale = UNDERLYING_MIN_SCALE,
                ) + fadeOut(tween(150, delayMillis = 90))

            toTab == FlowTab.Shorts && fromTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(SHORTS_CLOSE_MS, easing = AndroidAppOpenEasing),
                    targetScale = UNDERLYING_MIN_SCALE,
                ) + fadeOut(tween(110))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts && toTab != null ->
                scaleOut(
                    animationSpec = tween(SHORTS_CLOSE_MS, easing = AndroidAppCloseEasing),
                    targetScale = SHORTS_TAB_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeOut(tween(140, delayMillis = 55))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(65))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.Start, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            initialState.isShortsCard() || (fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts) ->
                scaleIn(
                    animationSpec = tween(SHORTS_CLOSE_MS, easing = AndroidAppOpenEasing),
                    initialScale = UNDERLYING_MIN_SCALE,
                ) + fadeIn(tween(140, easing = LinearOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> fadeIn(tween(110, delayMillis = 65))
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.End, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(SHORTS_CLOSE_MS, easing = AndroidAppCloseEasing),
                    targetScale = SHORTS_CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeOut(tween(130, delayMillis = 65))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(SHORTS_CLOSE_MS, easing = AndroidAppCloseEasing),
                    targetScale = SHORTS_TAB_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeOut(tween(130, delayMillis = 65))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(65))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.End, pageSlide())
                }
        }
    }

    val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            initialState.isShortsCard() || (fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts) ->
                scaleIn(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    initialScale = UNDERLYING_MIN_SCALE,
                ) + fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB -> fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE -> slideIntoContainer(SlideDirection.End, predictiveBackSpec()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val predictivePopExit: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = {
        val fromTab = initialState.flowTab()
        val toTab = targetState.flowTab()
        when {
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    targetScale = SHORTS_CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    targetScale = SHORTS_TAB_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE -> slideOutOfContainer(SlideDirection.End, predictiveBackSpec())
                }
        }
    }

    private fun <T> predictiveBackSpec() = tween<T>(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
}

private val AndroidAppOpenEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val AndroidAppCloseEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
private const val SHORTS_OPEN_MS = 260
private const val SHORTS_OPEN_FADE_MS = 115
private const val SHORTS_CLOSE_MS = 215
private const val SHORTS_TAB_RESTORE_MS = 200
private const val SHORTS_TAB_RESTORE_DELAY_MS = 75
private const val SHORTS_CARD_MIN_SCALE = 0.24f
private const val SHORTS_TAB_MIN_SCALE = 0.22f
private const val UNDERLYING_MIN_SCALE = 0.94f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 4
