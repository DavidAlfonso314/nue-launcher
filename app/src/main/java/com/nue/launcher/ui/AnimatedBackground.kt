package com.nue.launcher.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect

@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier,
    isNight: Boolean = false,
) {
    val particles by remember {
        mutableStateOf(
            (1..30).map { i ->
                Particle(
                    x = (Math.random() * 1000).toFloat(),
                    y = (Math.random() * 800).toFloat(),
                    size = (1f + Math.random() * 3f),
                    speedX = (-0.2f + Math.random() * 0.4f),
                    speedY = (-0.3f + Math.random() * -0.1f),
                    alpha = 0.2f + Math.random() * 0.5f,
                    color = if (isNight) {
                        when (i % 4) {
                            0 -> Color(0xFF7C4DFF)
                            1 -> Color(0xFFE040FB)
                            2 -> Color(0xFF536DFE)
                            else -> Color(0xFF448AFF)
                        }
                    } else {
                        when (i % 4) {
                            0 -> Color(0xFFFFB74D)
                            1 -> Color(0xFFFF8A65)
                            2 -> Color(0xFF4FC3F7)
                            else -> Color(0xFF81C784)
                        }
                    },
                )
            }
        )
    }

    var offset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            offset += 0.016f
            if (offset > 1000f) offset = 0f
            delay(16L)
        }
    }

    Box(modifier = modifier.background(
        brush = if (isNight) {
            Brush.verticalGradient(
                listOf(Color(0xFF0D001A), Color(0xFF1A0033), Color(0xFF0A0015)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFF1A1A2E), Color(0xFF16213E), Color(0xFF0F3460)),
            )
        }
    )) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (p in particles) {
                val drawX = (p.x + offset * p.speedX * 50) % (size.width + 100) - 50
                val drawY = (p.y + offset * p.speedY * 50) % (size.height + 100) - 50

                // Glow
                drawCircle(
                    color = p.color.copy(alpha = p.alpha * 0.3f),
                    radius = p.size * 3,
                    center = Offset(drawX, drawY),
                )
                // Core
                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.size,
                    center = Offset(drawX, drawY),
                )
            }
        }
    }
}

data class Particle(
    val x: Float,
    val y: Float,
    val size: Float,
    val speedX: Float,
    val speedY: Float,
    val alpha: Float,
    val color: Color,
)
