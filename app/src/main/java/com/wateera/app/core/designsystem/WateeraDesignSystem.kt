package com.wateera.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wateera.app.core.theme.LocalIsDarkTheme

/**
 * Shared Material 3 Expressive Pro design system primitives for Wateera.
 * All surfaces use tonal elevation (never harsh #000000 or heavy nested borders).
 */
object WateeraSpacing {
    val ScreenHorizontal = 16.dp
    val ScreenTop = 12.dp
    val FloatingNavClearance = 116.dp
    val CardGap = 12.dp
}

/**
 * Standardized scrollable screen scaffold that guarantees uniform horizontal padding
 * and bottom clearance so the floating 4-tab navigation pill never overlaps content.
 */
@Composable
fun WateeraScreenScaffold(
    modifier: Modifier = Modifier,
    verticalSpacing: androidx.compose.ui.unit.Dp = WateeraSpacing.CardGap,
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = WateeraSpacing.ScreenHorizontal,
            end = WateeraSpacing.ScreenHorizontal,
            top = WateeraSpacing.ScreenTop,
            bottom = WateeraSpacing.FloatingNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

/**
 * Hero card with soft tonal gradient container (RoundedCornerShape 26dp) and zero harsh borders.
 */
@Composable
fun WateeraHeroCard(
    modifier: Modifier = Modifier,
    gradient: Brush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        )
    ),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 2.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            content = content
        )
    }
}

/**
 * Clean tonal card replacing inconsistent 1dp/2dp bordered boxes across the app.
 */
@Composable
fun WateeraTonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedContainer = containerColor
        ?: if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = resolvedContainer,
        contentColor = contentColor,
        border = if (isDark) {
            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        } else null
    ) {
        Column(content = content)
    }
}

/**
 * Uniform section header with title and optional trailing pill or action button.
 */
@Composable
fun WateeraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}
