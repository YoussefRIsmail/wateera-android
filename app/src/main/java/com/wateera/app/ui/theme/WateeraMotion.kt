package com.wateera.app.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.wateera.app.core.theme.WateeraMotion

/**
 * Centralized Material 3 Expressive motion & window transition choreography for Wateera v3.5+.
 * Respects system reduced motion (`ANIMATOR_DURATION_SCALE == 0`).
 */
object WateeraTransitions {
    val pillIndicatorSpring = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = 420f
    )

    val pressScaleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 800f
    )

    val spatialOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    fun isReducedMotion(): Boolean = runCatching {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            true
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ValueAnimator.getDurationScale() <= 0.05f
        } else {
            false
        }
    }.getOrDefault(false)

    /**
     * Gentle M3 Fade-Through + subtle scale for top-level 4-tab floating pill switches.
     */
    fun mainTabTransform(reducedMotion: Boolean = isReducedMotion()): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(140)) togetherWith fadeOut(tween(100))
        }
        return (
            fadeIn(animationSpec = tween(280, easing = WateeraMotion.EmphasizedDecelerate)) +
                scaleIn(
                    initialScale = 0.965f,
                    animationSpec = tween(320, easing = WateeraMotion.EmphasizedDecelerate)
                )
            ) togetherWith (
            fadeOut(animationSpec = tween(160, easing = WateeraMotion.EmphasizedAccelerate)) +
                scaleOut(
                    targetScale = 0.985f,
                    animationSpec = tween(160, easing = WateeraMotion.EmphasizedAccelerate)
                )
            )
    }

    /**
     * RTL-aware Shared-Axis X transition for sub-tabs and nested window views.
     */
    fun subTabTransform(
        forward: Boolean,
        isRtl: Boolean,
        reducedMotion: Boolean = isReducedMotion()
    ): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(120)) togetherWith fadeOut(tween(90))
        }
        val sign = if (forward) 1 else -1
        val dir = if (isRtl) -sign else sign
        return (
            fadeIn(tween(260, easing = WateeraMotion.EmphasizedDecelerate)) +
                slideInHorizontally(
                    animationSpec = tween(300, easing = WateeraMotion.EmphasizedDecelerate)
                ) { w -> dir * (w / 9) }
            ) togetherWith (
            fadeOut(tween(160, easing = WateeraMotion.EmphasizedAccelerate)) +
                slideOutHorizontally(
                    animationSpec = tween(190, easing = WateeraMotion.EmphasizedAccelerate)
                ) { w -> -dir * (w / 9) }
            )
    }

    /**
     * Soft calm brand reveal for the root app window right after SplashScreen exits.
     */
    fun brandRevealEnter(reducedMotion: Boolean = isReducedMotion()): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(120))
        } else {
            fadeIn(tween(420, easing = WateeraMotion.EmphasizedDecelerate)) +
                scaleIn(
                    initialScale = 0.975f,
                    animationSpec = tween(480, easing = WateeraMotion.EmphasizedDecelerate)
                )
        }

    fun windowExit(reducedMotion: Boolean = isReducedMotion()): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(90))
        } else {
            fadeOut(tween(180, easing = WateeraMotion.EmphasizedAccelerate))
        }
}

@Composable
fun rememberReducedMotion(): Boolean = remember { WateeraTransitions.isReducedMotion() }
