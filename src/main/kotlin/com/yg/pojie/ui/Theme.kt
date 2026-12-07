package com.yg.pojie.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 破甲主题的配色：深色玻璃 + 青紫霓虹，比 dsh-purge 的原版更克制、更高级。 */
object PojieTheme {
    val Bg = Color(0xFF0B0E14)
    val Surface = Color(0xFF141922)
    val Surface2 = Color(0xFF1B2230)
    val Border = Color(0xFF2A3444)
    val Text = Color(0xFFE6EDF3)
    val Muted = Color(0xFF8B98A9)
    val Accent = Color(0xFF4DD8C0)
    val Accent2 = Color(0xFF8B7CFF)
    val Danger = Color(0xFFFF6B7A)
    val Warning = Color(0xFFFFC857)

    val AccentBrush = Brush.horizontalGradient(listOf(Accent, Accent2))

    @Composable
    fun apply(content: @Composable () -> Unit) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Accent,
                secondary = Accent2,
                tertiary = Warning,
                background = Bg,
                surface = Surface,
                surfaceVariant = Surface2,
                onPrimary = Color(0xFF04211C),
                onBackground = Text,
                onSurface = Text,
                outline = Border
            ),
            typography = Typography(
                bodyLarge = TextStyle(fontSize = 15.sp),
                titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                labelLarge = TextStyle(fontWeight = FontWeight.Medium)
            ),
            content = content
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PojieTheme.Surface)
            .border(1.dp, PojieTheme.Border, RoundedCornerShape(16.dp))
            .padding(20.dp),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    val brush = if (danger) {
        Brush.horizontalGradient(listOf(PojieTheme.Danger, Color(0xFFFF9A6B)))
    } else PojieTheme.AccentBrush
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) brush else Brush.horizontalGradient(listOf(PojieTheme.Border, PojieTheme.Border)))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (enabled) Color(0xFF04211C) else PojieTheme.Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatusDot(active: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(8.dp).clip(RoundedCornerShape(50))
                .background(if (active) PojieTheme.Accent else PojieTheme.Danger)
        )
        Text(label, color = PojieTheme.Muted, fontSize = 12.sp)
    }
}
