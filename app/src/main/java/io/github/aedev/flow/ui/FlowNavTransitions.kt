package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
        return if (tabSwitch) NavTransitionKind.TAB else kind
    }

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            targetState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(CARD_OPEN_MS, easing = NavigationMotion.SilkOutEasing),
                    initialScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeIn(tween(170, easing = NavigationMotion.SilkOutEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(
                            animationSpec = tween(TAB_ENTER_MS, easing = NavigationMotion.SilkOutEasing),
                            initialScale = TAB_ENTER_SCALE,
                            transformOrigin = TabGentleOrigin,
                        ) + fadeIn(tween(210, easing = NavigationMotion.SilkOutEasing))
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.Start, pageSlide()) +
                            fadeIn(tween(190, easing = NavigationMotion.SilkOutEasing))
                }
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            targetState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(CARD_OPEN_MS, easing = NavigationMotion.SilkOutEasing),
                    targetScale = UNDERLYING_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(190, delayMillis = 50, easing = FastOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        scaleOut(
                            animationSpec = tween(TAB_EXIT_MS, easing = NavigationMotion.SilkInOutEasing),
                            targetScale = TAB_EXIT_SCALE,
                            transformOrigin = TransformOrigin.Center,
                        ) + fadeOut(tween(185, easing = FastOutSlowInEasing))
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.Start, pageSlide()) { it / UNDERNEATH_SHARE } +
                            fadeOut(tween(210, delayMillis = 45, easing = FastOutSlowInEasing))
                }
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            initialState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(CARD_CLOSE_MS, easing = NavigationMotion.SilkOutEasing),
                    initialScale = UNDERLYING_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeIn(tween(195, easing = NavigationMotion.SilkOutEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(
                            animationSpec = tween(TAB_ENTER_MS, easing = NavigationMotion.SilkOutEasing),
                            initialScale = TAB_ENTER_SCALE,
                            transformOrigin = TabGentleOrigin,
                        ) + fadeIn(tween(210, easing = NavigationMotion.SilkOutEasing))
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.End, pageSlide()) { it / UNDERNEATH_SHARE } +
                            fadeIn(tween(200, easing = NavigationMotion.SilkOutEasing))
                }
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(CARD_CLOSE_MS, easing = NavigationMotion.SilkInOutEasing),
                    targetScale = CARD_CENTER_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(175, delayMillis = 50, easing = FastOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        scaleOut(
                            animationSpec = tween(TAB_EXIT_MS, easing = NavigationMotion.SilkInOutEasing),
                            targetScale = TAB_EXIT_SCALE,
                            transformOrigin = TransformOrigin.Center,
                        ) + fadeOut(tween(185, easing = FastOutSlowInEasing))
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.End, pageSlide()) +
                            fadeOut(tween(180, delayMillis = 55, easing = FastOutSlowInEasing))
                }
        }
    }

    val predictivePopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = {
        when {
            initialState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                    initialScale = UNDERLYING_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        scaleIn(
                            animationSpec = tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing),
                            initialScale = TAB_ENTER_SCALE,
                            transformOrigin = TabGentleOrigin,
                        ) + fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.End, predictiveBackSpec()) { it / UNDERNEATH_SHARE } +
                            fadeIn(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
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
                            targetScale = TAB_EXIT_SCALE,
                            transformOrigin = TransformOrigin.Center,
                        ) + fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.End, predictiveBackSpec()) +
                            fadeOut(tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing))
                }
        }
    }

    private fun <T> predictiveBackSpec() = tween<T>(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
}

private val TabGentleOrigin = TransformOrigin(0.5f, 0.54f)
private const val TAB_ENTER_MS = 275
private const val TAB_EXIT_MS = 230
private const val TAB_ENTER_SCALE = 0.965f
private const val TAB_EXIT_SCALE = 0.975f
private const val CARD_OPEN_MS = 285
private const val CARD_CLOSE_MS = 250
private const val CARD_CENTER_MIN_SCALE = 0.85f
private const val UNDERLYING_SCALE = 0.96f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 5
