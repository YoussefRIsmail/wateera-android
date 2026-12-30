package com.wateera.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.Dp

/**
 * Centralized Material 3 Expressive motion & transition specs for Wateera v3.1.2+.
 */
object WateeraTransitions {
    val pillIndicatorSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val pressScaleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * Smooth M3 fade-through + subtle scale for main 4-tab floating pill switches.
     */
    fun mainTabTransform(): ContentTransform =
        (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
            fadeOut(animationSpec = tween(160))

    /**
     * Directional shared-axis slide + fade for sub-tab switches (RTL-aware).
     */
    fun subTabTransform(forward: Boolean, isRtl: Boolean): ContentTransform {
        val sign = if (forward) 1 else -1
        val dir = if (isRtl) -sign else sign
        return (fadeIn(tween(190)) + slideInHorizontally(tween(210)) { w -> dir * (w / 10) }) togetherWith
            (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { w -> -dir * (w / 10) })
    }
}
