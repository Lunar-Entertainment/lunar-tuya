package com.lunarentertainment.lunartuya.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderHighlight
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderSoft
import com.lunarentertainment.lunartuya.ui.theme.GlassSurfaceBottom
import com.lunarentertainment.lunartuya.ui.theme.GlassSurfaceTop

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColors: List<Color> = emptyList(),
    isActive: Boolean = false,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val primaryGlowTarget = if (isActive && glowColors.isNotEmpty()) {
        glowColors.first()
    } else {
        Color.Transparent
    }
    val secondaryGlowTarget = if (isActive && glowColors.size > 1) {
        glowColors[1]
    } else {
        primaryGlowTarget
    }

    val animatedPrimaryGlow by animateColorAsState(
        targetValue = primaryGlowTarget,
        animationSpec = tween(durationMillis = 450),
        label = "glass_primary_glow"
    )
    val animatedSecondaryGlow by animateColorAsState(
        targetValue = secondaryGlowTarget,
        animationSpec = tween(durationMillis = 450),
        label = "glass_secondary_glow"
    )

    val borderBrush = if (isActive && glowColors.isNotEmpty()) {
        Brush.linearGradient(
            colors = listOf(
                animatedPrimaryGlow.copy(alpha = 0.65f),
                GlassBorderHighlight.copy(alpha = 0.28f),
                animatedSecondaryGlow.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                GlassBorderHighlight,
                GlassBorderSoft
            )
        )
    }

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            if (isActive && glowColors.isNotEmpty()) {
                animatedPrimaryGlow.copy(alpha = 0.14f)
            } else {
                GlassSurfaceTop
            },
            GlassSurfaceBottom
        )
    )

    val baseModifier = modifier
        .clip(shape)
        .background(Color(0xFF0E1324).copy(alpha = 0.68f))
        .background(fillBrush)
        .drawBehind {
            if (isActive && animatedPrimaryGlow.alpha > 0.01f && size.maxDimension > 0f) {
                val glowRadius = (size.maxDimension * 0.85f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimaryGlow.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.15f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.25f, size.height * 0.15f)
                )
            }
        }
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .let { m ->
            if (onClick != null) m.clickable(onClick = onClick) else m
        }

    Box(modifier = baseModifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}
