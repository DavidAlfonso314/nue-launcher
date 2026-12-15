package com.nue.launcher.stripes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawingStyle
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.nue.launcher.data.AppInfo
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.math.cos

data class StripeVisualSpec(
    val name: String,
    val startColor: Color,
    val endColor: Color,
    val labelColor: Color,
)

val DefaultStripeVisuals: List<StripeVisualSpec> = listOf(
    StripeVisualSpec("Red", Color(0xFFE53935), Color(0xFFB71C1C), Color.White),
    StripeVisualSpec("Orange", Color(0xFFFFB74D), Color(0xFFF57C00), Color.White),
    StripeVisualSpec("Green", Color(0xFF66BB6A), Color(0xFF2E7D32), Color.White),
    StripeVisualSpec("Blue", Color(0xFF42A5F5), Color(0xFF1565C0), Color.White),
    StripeVisualSpec("White", Color(0xFFE0E0E0), Color(0xFFBDBDBD), Color(0xFF212121)),
)

@Composable
fun StripeOverlay(
    selection: Float,
    openAmount: Float,
    isOpen: Boolean,
    config: StripeConfig,
    modifier: Modifier = Modifier,
    activeApps: List<AppInfo> = emptyList(),
    iconBitmaps: Map<String, ImageBitmap> = emptyMap(),
    iconAlpha: Float = 0f,
    bottomInsetPx: Float = 0f,
) {
    val textMeasurer = rememberTextMeasurer()
    val activeIndex = activeStripeIndexForSelection(selection, config.stripeCount)
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            time += 0.02f
            delay(16L)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val geometry = computeStripeGeometry(
            selection = selection,
            openAmount = openAmount,
            canvasWidth = size.width,
            canvasHeight = size.height,
            config = config,
        )

        // Animated background particles behind stripes
        for (i in 0..20) {
            val px = size.width * ((i * 7 + time * 30) % 100) / 100f
            val py = size.height * ((i * 13 + sin(time + i) * 20) % 100) / 100f
            val alpha = 0.03f + 0.03f * sin(time * 2 + i)
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = 1.5f + sin(time + i * 0.5f) * 1f,
                center = Offset(px, py),
            )
        }

        for (band in geometry.stripes) {
            if (band.alpha <= 0f || band.vertices.size < 3) continue
            val spec = DefaultStripeVisuals[band.index % DefaultStripeVisuals.size]

            val path = Path().apply {
                val first = band.vertices.first()
                moveTo(first.x, first.y)
                for (i in 1 until band.vertices.size) lineTo(band.vertices[i].x, band.vertices[i].y)
                close()
            }

            val minY = band.vertices.minOfOrNull { it.y } ?: 0f
            val maxY = band.vertices.maxOfOrNull { it.y } ?: 0f
            val brush = LinearGradientBrush(listOf(spec.startColor, spec.endColor), start = Offset(0f, minY), end = Offset(0f, maxY))

            // Animated glow behind active stripe
            if (band.index == activeIndex && openAmount > 0f) {
                val glowAlpha = 0.15f * openAmount * (0.8f + 0.2f * sin(time * 3))
                drawPath(path = path, brush = brush.copy(alpha = glowAlpha), style = DrawingStyle.Stroke(width = 32f))
                drawPath(path = path, brush = brush.copy(alpha = glowAlpha * 0.6f), style = DrawingStyle.Stroke(width = 60f))
                drawPath(path = path, brush = brush.copy(alpha = glowAlpha * 0.3f), style = DrawingStyle.Stroke(width = 90f))
            }

            // Shadow beneath stripe
            val shadowPath = Path().apply {
                val f = band.vertices.first()
                moveTo(f.x, f.y + 4f)
                for (v in band.vertices) lineTo(v.x, v.y + 4f)
                close()
            }
            drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.3f))

            // Main stripe with subtle animated gradient
            val animatedBrush = LinearGradientBrush(
                listOf(
                    spec.startColor.copy(alpha = band.alpha * (0.9f + 0.1f * sin(time + band.index))),
                    spec.endColor.copy(alpha = band.alpha * (0.9f + 0.1f * sin(time + band.index + 1))),
                ),
                start = Offset(0f, minY),
                end = Offset(0f, maxY),
            )
            drawPath(path = path, brush = animatedBrush)

            // Top border highlight
            drawPath(path = path, color = Color.White.copy(alpha = 0.1f * band.alpha), style = DrawingStyle.Stroke(width = 1.5f))
            // Bottom border subtle
            drawPath(path = path, color = Color.Black.copy(alpha = 0.15f), style = DrawingStyle.Stroke(width = 1f))
        }

        // Icons or labels on active stripe
        if (isOpen && activeIndex in geometry.stripes.indices) {
            val activeBand = geometry.stripes[activeIndex]
            if (activeBand.alpha > 0f && activeBand.vertices.size >= 3) {
                val spec = DefaultStripeVisuals[activeIndex % DefaultStripeVisuals.size]
                if (iconAlpha > 0f && activeApps.isNotEmpty()) {
                    val iconSize = globalIconSize(size.width, size.height, config)
                    val slots = if (activeIndex < config.stripeCount - 1) {
                        computeFolderIconSlots(activeBand, activeApps.size, iconSize, geometry.anchor, config)
                    } else {
                        computeWhite123Slots(activeBand, activeApps.size, iconSize, size.width, size.height, bottomInsetPx)
                    }
                    val clip = Path().apply {
                        val f = activeBand.vertices.first()
                        moveTo(f.x, f.y)
                        for (v in activeBand.vertices) lineTo(v.x, v.y)
                        close()
                    }
                    clipPath(clip) {
                        for (slot in slots) {
                            val app = activeApps.getOrNull(slot.index) ?: continue
                            val bmp = iconBitmaps[app.packageName]
                            val half = slot.iconSize * 0.5f
                            // Animated icon background with subtle pulse
                            val pulseAlpha = 0.12f * iconAlpha * (0.85f + 0.15f * sin(time * 2 + slot.index))
                            drawCircle(color = Color.White.copy(alpha = pulseAlpha), radius = half * 1.15f, center = Offset(slot.center.x, slot.center.y))
                            // Icon
                            if (bmp != null) {
                                drawImage(image = bmp, dstOffset = IntOffset((slot.center.x - half).toInt(), (slot.center.y - half).toInt()), dstSize = IntSize(slot.iconSize.toInt(), slot.iconSize.toInt()), alpha = iconAlpha)
                            }
                            // Label with subtle glow
                            val measured = textMeasurer.measure(text = app.label, style = TextStyle(color = spec.labelColor.copy(alpha = iconAlpha * (0.85f + 0.15f * sin(time + slot.index))), fontSize = 10.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // Glow behind text
                            drawText(textLayoutResult = measured, topLeft = Offset(slot.center.x - measured.size.width * 0.5f - 1f, slot.center.y + half + 2f), style = DrawingStyle.Fill, alpha = 0.3f)
                            drawText(textLayoutResult = measured, topLeft = Offset(slot.center.x - measured.size.width * 0.5f, slot.center.y + half + 3f))
                        }
                    }
                } else {
                    // Animated label
                    val measured = textMeasurer.measure(text = spec.name, style = TextStyle(color = spec.labelColor.copy(alpha = activeBand.alpha * (0.8f + 0.2f * sin(time * 2))), fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    drawText(textLayoutResult = measured, topLeft = Offset(activeBand.labelAnchor.x - measured.size.width * 0.5f, activeBand.labelAnchor.y - measured.size.height * 0.5f))
                }
            }
        }
    }
}
