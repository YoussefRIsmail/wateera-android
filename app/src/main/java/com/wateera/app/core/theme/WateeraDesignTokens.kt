package com.wateera.app.core.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive design tokens for Wateera v3.5+.
 */
object WateeraDesignTokens {
    val HeroCardShape = RoundedCornerShape(28.dp)
    val TimelineCardShape = RoundedCornerShape(20.dp)
    val FloatingPillShape = RoundedCornerShape(32.dp)
    val ChipPillShape = CircleShape
    val SectionCardShape = RoundedCornerShape(20.dp)
}

/**
 * Verified Material 3 Expressive spring physics & easing tokens tuned for calm 60/120Hz fluidity.
 * Source: m3.material.io/styles/motion/overview/specs
 */
object WateeraMotion {
    // Spatial springs (position, scale, corners — gentle overshoot allowed)
    val FastSpatial = spring<Float>(dampingRatio = 0.6f, stiffness = 800f)
    val DefaultSpatial = spring<Float>(dampingRatio = 0.8f, stiffness = 380f)
    val SlowSpatial = spring<Float>(dampingRatio = 0.8f, stiffness = 200f)

    // Effects springs (alpha, color — critically damped, zero overshoot)
    val FastEffects = spring<Float>(dampingRatio = 1.0f, stiffness = 3800f)
    val DefaultEffects = spring<Float>(dampingRatio = 1.0f, stiffness = 1600f)
    val SlowEffects = spring<Float>(dampingRatio = 1.0f, stiffness = 800f)

    // Backward-compatible aliases
    val SpatialSpring = DefaultSpatial
    val EffectsSpring = DefaultEffects

    // Emphasized easing curves for window/screen transitions
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardDecelerate = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)
}

/**
 * Applies tabular numerals (`tnum`) so clocks, countdowns, XP counters,
 * and prayer times never jitter horizontally when digits change.
 */
fun TextStyle.withTabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")

val WateeraTabularStyle = TextStyle(fontFeatureSettings = "tnum")
