package com.wateera.app.core.theme

import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive design tokens for Wateera v3.0.
 */
object WateeraDesignTokens {
    val HeroCardShape = RoundedCornerShape(28.dp)
    val TimelineCardShape = RoundedCornerShape(20.dp)
    val FloatingPillShape = RoundedCornerShape(32.dp)
    val ChipPillShape = CircleShape
    val SectionCardShape = RoundedCornerShape(20.dp)
}

/**
 * Expressive spring physics tokens tuned for crisp 120Hz responsiveness.
 */
object WateeraMotion {
    val SpatialSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 420f)
    val EffectsSpring = spring<Float>(dampingRatio = 1.0f, stiffness = 500f)
}

/**
 * Applies tabular numerals (`tnum`) so clocks, countdowns, XP counters,
 * and prayer times never jitter horizontally when digits change.
 */
fun TextStyle.withTabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")

val WateeraTabularStyle = TextStyle(fontFeatureSettings = "tnum")
