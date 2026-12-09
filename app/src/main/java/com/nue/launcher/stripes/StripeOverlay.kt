package com.nue.launcher.stripes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

data class StripeVisualSpec(
    val name: String,
    val fillColor: Color,
    val labelColor: Color,
)

val DefaultStripeVisuals: List<StripeVisualSpec> = listOf(
    StripeVisualSpec(name = "Red", fillColor = Color(0xFFE53935), labelColor = Color.White),
    StripeVisualSpec(name = "Orange", fillColor = Color(0xFFFB8C00), labelColor = Color.White),
    StripeVisualSpec(name = "Green", fillColor = Color(0xFF43A047), labelColor = Color.White),
    StripeVisualSpec(name = "Blue", fillColor = Color(0xFF1E88E5), labelColor = Color.White),
    StripeVisualSpec(name = "White", fillColor = Color(0xFFF5F5F5), labelColor = Color(0xFF1A1A1A)),
)

@Composable
fun StripeOverlay(
    selection: Float,
    openAmount: Float,
    cornerFill: Float,
    isOpen: Boolean,
    config: StripeConfig,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val activeIndex = activeStripeIndexForSelection(selection, config.stripeCount)

    Canvas(modifier = modifier.fillMaxSize()) {
        val geometry = computeStripeGeometry(
            selection = selection,
            openAmount = openAmount,
            cornerFill = cornerFill,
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
                for (i in 1 until band.vertices.size) {
                    val v = band.vertices[i]
                    lineTo(v.x, v.y)
                }
                close()
            }

            drawPath(
                path = path,
                color = spec.fillColor.copy(alpha = band.alpha),
            )
        }

        if (isOpen && activeIndex in geometry.stripes.indices) {
            val activeBand = geometry.stripes[activeIndex]
            if (activeBand.alpha > 0f && activeBand.vertices.size >= 3) {
                val spec = DefaultStripeVisuals[activeIndex % DefaultStripeVisuals.size]
                val measured = textMeasurer.measure(
                    text = spec.name,
                    style = TextStyle(
                        color = spec.labelColor.copy(alpha = activeBand.alpha),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = activeBand.labelAnchor.x - measured.size.width * 0.5f,
                        y = activeBand.labelAnchor.y - measured.size.height * 0.5f,
                    ),
                )
            }
        }
    }
}
