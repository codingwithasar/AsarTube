package io.github.aedev.flow.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.involvesShortsTab(): Boolean =
        initialState.flowTab() == FlowTab.Shorts || targetState.flowTab() == FlowTab.Shorts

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
            // Short card from Home / Search / History / Library: expands smoothly from exact tapped card position
            targetState.isShortsCard() ->
                scaleIn(
                    animationSpec = tween(CARD_OPEN_MS, easing = CardOpenEasing),
                    initialScale = CARD_OPEN_MIN_SCALE,
                    transformOrigin = ShortsOpenOrigin.cardOrigin,
                ) + fadeIn(tween(115, easing = LinearOutSlowInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        if (involvesShortsTab()) {
                            fadeIn(tween(SHORTS_TAB_FADE_IN_MS, delayMillis = SHORTS_TAB_ENTER_DELAY_MS, easing = TabSmoothEasing))
                        } else {
                            val dir = tabDirection()
                            fadeIn(tween(TAB_FADE_IN_MS, easing = TabSmoothEasing)) +
                                slideInHorizontally(
                                    animationSpec = tween(TAB_GLIDE_MS, easing = TabSmoothEasing),
                                    initialOffsetX = { (it * TAB_ENTER_GLIDE * dir).toInt() },
                                )
                        }
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.Start, pageSlide())
                }
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Keep underlying Home / Search / History solid while Short card expands cleanly on top
            targetState.isShortsCard() ->
                fadeOut(tween(40, delayMillis = CARD_OPEN_MS - 35, easing = LinearEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        if (involvesShortsTab()) {
                            fadeOut(tween(SHORTS_TAB_EXIT_MS, easing = FastOutLinearInEasing))
                        } else {
                            val dir = tabDirection()
                            fadeOut(tween(TAB_EXIT_MS, easing = FastOutLinearInEasing)) +
                                slideOutHorizontally(
                                    animationSpec = tween(TAB_EXIT_MS, easing = FastOutLinearInEasing),
                                    targetOffsetX = { (-it * TAB_EXIT_GLIDE * dir).toInt() },
                                )
                        }
                    NavTransitionKind.PAGE ->
                        slideOutOfContainer(SlideDirection.Start, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            // Returning screen stays solid underneath while Short shrinks cleanly into screen center
            initialState.isShortsCard() -> EnterTransition.None

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> EnterTransition.None
                    NavTransitionKind.TAB ->
                        if (involvesShortsTab()) {
                            fadeIn(tween(SHORTS_TAB_FADE_IN_MS, delayMillis = SHORTS_TAB_ENTER_DELAY_MS, easing = TabSmoothEasing))
                        } else {
                            val dir = tabDirection()
                            fadeIn(tween(TAB_FADE_IN_MS, easing = TabSmoothEasing)) +
                                slideInHorizontally(
                                    animationSpec = tween(TAB_GLIDE_MS, easing = TabSmoothEasing),
                                    initialOffsetX = { (it * TAB_ENTER_GLIDE * dir).toInt() },
                                )
                        }
                    NavTransitionKind.PAGE ->
                        slideIntoContainer(SlideDirection.End, pageSlide()) { it / UNDERNEATH_SHARE }
                }
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            // Short card back: YouTube-style buttery shrink into exact screen center & smooth vanish
            initialState.isShortsCard() ->
                scaleOut(
                    animationSpec = tween(CARD_CLOSE_MS, easing = CardCloseEasing),
                    targetScale = CARD_CLOSE_MIN_SCALE,
                    transformOrigin = TransformOrigin.Center,
                ) + fadeOut(tween(150, delayMillis = 125, easing = FastOutLinearInEasing))

            else ->
                when (kind()) {
                    NavTransitionKind.NONE -> ExitTransition.None
                    NavTransitionKind.TAB ->
                        if (involvesShortsTab()) {
                            fadeOut(tween(SHORTS_TAB_EXIT_MS, easing = FastOutLinearInEasing))
                        } else {
                            val dir = tabDirection()
                            fadeOut(tween(TAB_EXIT_MS, easing = FastOutLinearInEasing)) +
                                slideOutHorizontally(
                                    animationSpec = tween(TAB_EXIT_MS, easing = FastOutLinearInEasing),
                                    targetOffsetX = { (-it * TAB_EXIT_GLIDE * dir).toInt() },
                                )
                        }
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
                    targetScale = CARD_CLOSE_MIN_SCALE,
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

private val CardOpenEasing = CubicBezierEasing(0.20f, 0.80f, 0.20f, 1.0f)
private val CardCloseEasing = CubicBezierEasing(0.32f, 0.0f, 0.18f, 1.0f)
private val TabSmoothEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
private const val TAB_EXIT_MS = 145
private const val TAB_FADE_IN_MS = 240
private const val TAB_GLIDE_MS = 250
private const val TAB_ENTER_GLIDE = 0.025f
private const val TAB_EXIT_GLIDE = 0.015f
private const val SHORTS_TAB_EXIT_MS = 80
private const val SHORTS_TAB_ENTER_DELAY_MS = 20
private const val SHORTS_TAB_FADE_IN_MS = 200
private const val CARD_OPEN_MS = 320
private const val CARD_CLOSE_MS = 285
private const val CARD_OPEN_MIN_SCALE = 0.44f
private const val CARD_CLOSE_MIN_SCALE = 0.48f
private const val PREDICTIVE_BACK_DURATION_MS = 300
private const val UNDERNEATH_SHARE = 4
