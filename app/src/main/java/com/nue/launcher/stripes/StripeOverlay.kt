package com.nue.launcher.stripes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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

    Canvas(modifier = modifier.fillMaxSize()) {
        val geometry = computeStripeGeometry(
            selection = selection,
            openAmount = openAmount,
            canvasWidth = size.width,
            canvasHeight = size.height,
            config = config,
        )

        for (band in geometry.stripes) {
            if (band.alpha <= 0f || band.vertices.size < 3) continue
            val spec = DefaultStripeVisuals[band.index % DefaultStripeVisuals.size]

            val path = Path().apply {
                val first = band.vertices.first()
                moveTo(first.x, first.y)
                for (i in 1 until band.vertices.size) lineTo(band.vertices[i].x, band.vertices[i].y)
                close()
            }

            val spec = DefaultStripeVisuals[band.index % DefaultStripeVisuals.size]
            val minY = band.vertices.minOfOrNull { it.y } ?: 0f
            val maxY = band.vertices.maxOfOrNull { it.y } ?: 0f
            val brush = LinearGradientBrush(listOf(spec.startColor, spec.endColor), start = Offset(0f, minY), end = Offset(0f, maxY))

            // Glow behind active stripe
            if (band.index == activeIndex && openAmount > 0f) {
                drawPath(path = path, brush = brush.copy(alpha = 0.25f * openAmount), style = DrawingStyle.Stroke(width = 24f))
                drawPath(path = path, brush = brush.copy(alpha = 0.12f * openAmount), style = DrawingStyle.Stroke(width = 48f))
            }
            // Shadow
            val shadowPath = Path().apply {
                val f = band.vertices.first()
                moveTo(f.x, f.y + 3f)
                for (v in band.vertices) lineTo(v.x, v.y + 3f)
                close()
            }
            drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.25f))
            // Main stripe
            drawPath(path = path, brush = brush.copy(alpha = band.alpha))
            // Border highlight
            drawPath(path = path, color = Color.White.copy(alpha = 0.06f), style = DrawingStyle.Stroke(width = 1f))
        }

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
                            drawCircle(color = Color.White.copy(alpha = 0.12f * iconAlpha), radius = half * 1.1f, center = Offset(slot.center.x, slot.center.y))
                            if (bmp != null) {
                                drawImage(image = bmp, dstOffset = IntOffset((slot.center.x - half).toInt(), (slot.center.y - half).toInt()), dstSize = IntSize(slot.iconSize.toInt(), slot.iconSize.toInt()), alpha = iconAlpha)
                            }
                            val lr = textMeasurer.measure(text = app.label, style = TextStyle(color = spec.labelColor.copy(alpha = iconAlpha), fontSize = 10.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            drawText(textLayoutResult = lr, topLeft = Offset(slot.center.x - lr.size.width * 0.5f, slot.center.y + half + 3f))
                        }
                    }
                } else {
                    val measured = textMeasurer.measure(text = spec.name, style = TextStyle(color = spec.labelColor.copy(alpha = activeBand.alpha), fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    drawText(textLayoutResult = measured, topLeft = Offset(activeBand.labelAnchor.x - measured.size.width * 0.5f, activeBand.labelAnchor.y - measured.size.height * 0.5f))
                }
            }
        }
    }
}
