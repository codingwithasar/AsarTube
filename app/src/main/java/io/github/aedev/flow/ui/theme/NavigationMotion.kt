package io.github.aedev.flow.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset

object NavigationMotion {
    val SilkOutEasing = CubicBezierEasing(0.18f, 0.82f, 0.22f, 1.0f)
    val SilkInOutEasing = CubicBezierEasing(0.32f, 0.0f, 0.18f, 1.0f)

    val PageSlide: FiniteAnimationSpec<IntOffset> =
        tween(durationMillis = PAGE_SLIDE_MS, easing = SilkOutEasing)

    val PageSlideBrisk: FiniteAnimationSpec<IntOffset> =
        tween(durationMillis = PAGE_SLIDE_BRISK_MS, easing = SilkOutEasing)

    val ArtworkBounds: FiniteAnimationSpec<Rect> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = ARTWORK_STIFFNESS, visibilityThreshold = Rect.VisibilityThreshold)

    val TabFadeOut: FiniteAnimationSpec<Float> = tween(TAB_FADE_OUT_MS, easing = FastOutLinearInEasing)

    val TabFadeIn: FiniteAnimationSpec<Float> =
        tween(TAB_FADE_TOTAL_MS - TAB_FADE_OUT_MS, delayMillis = TAB_FADE_OUT_MS, easing = LinearOutSlowInEasing)
}

private const val PAGE_SLIDE_MS = 300
private const val PAGE_SLIDE_BRISK_MS = 230
private const val ARTWORK_STIFFNESS = 420f
private const val TAB_FADE_TOTAL_MS = 280
private const val TAB_FADE_OUT_MS = 90
