package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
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
                    animationSpec = tween(CARD_OPEN_MS, easing = ButteryOpenEasing),
                    initialScale = CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeIn(tween(145, easing = ButteryOpenEasing))

            toTab == FlowTab.Shorts && fromTab != FlowTab.Shorts ->
                scaleIn(
                    animationSpec = tween(TAB_SHORTS_OPEN_MS, easing = ButteryOpenEasing),
                    initialScale = TAB_SHORTS_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeIn(tween(140, easing = ButteryOpenEasing))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts && toTab != null ->
                scaleIn(
                    animationSpec = tween(TAB_RESTORE_MS, delayMillis = 60, easing = ButteryOpenEasing),
                    initialScale = UNDERLYING_SCALE,
                ) + fadeIn(tween(140, delayMillis = 60, easing = ButteryOpenEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(tween(175, delayMillis = 45, easing = ButteryOpenEasing), initialScale = 0.985f) +
                            fadeIn(tween(135, delayMillis = 45, easing = ButteryOpenEasing))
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
                    animationSpec = tween(CARD_OPEN_MS, easing = ButteryOpenEasing),
                    targetScale = UNDERLYING_SCALE,
                ) + fadeOut(tween(160, delayMillis = 70))

            toTab == FlowTab.Shorts && fromTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(200, easing = ButteryOpenEasing),
                    targetScale = UNDERLYING_SCALE,
                ) + fadeOut(tween(120))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts && toTab != null ->
                scaleOut(
                    animationSpec = tween(TAB_SHORTS_CLOSE_MS, easing = ButteryCloseEasing),
                    targetScale = TAB_SHORTS_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeOut(tween(140, delayMillis = 40))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(70))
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
                    animationSpec = tween(CARD_CLOSE_MS, easing = ButteryOpenEasing),
                    initialScale = UNDERLYING_SCALE,
                ) + fadeIn(tween(155, easing = ButteryOpenEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(tween(175, delayMillis = 45, easing = ButteryOpenEasing), initialScale = 0.985f) +
                            fadeIn(tween(135, delayMillis = 45, easing = ButteryOpenEasing))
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
                    animationSpec = tween(CARD_CLOSE_MS, easing = ButteryCloseEasing),
                    targetScale = CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeOut(tween(145, delayMillis = 65))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(TAB_SHORTS_CLOSE_MS, easing = ButteryCloseEasing),
                    targetScale = TAB_SHORTS_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.tabOrigin,
                ) + fadeOut(tween(140, delayMillis = 45))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB -> fadeOut(tween(70))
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
                    initialScale = UNDERLYING_SCALE,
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
                    targetScale = CARD_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            fromTab == FlowTab.Shorts && toTab != FlowTab.Shorts ->
                scaleOut(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    targetScale = TAB_SHORTS_MIN_SCALE,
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

private val ButteryOpenEasing = CubicBezierEasing(0.20f, 0.90f, 0.25f, 1.0f)
private val ButteryCloseEasing = CubicBezierEasing(0.32f, 0.0f, 0.15f, 1.0f)
private const val CARD_OPEN_MS = 275
private const val CARD_CLOSE_MS = 230
private const val TAB_SHORTS_OPEN_MS = 250
private const val TAB_SHORTS_CLOSE_MS = 215
private const val TAB_RESTORE_MS = 190
private const val CARD_MIN_SCALE = 0.62f
private const val TAB_SHORTS_MIN_SCALE = 0.86f
private const val UNDERLYING_SCALE = 0.96f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 4
