package com.nue.launcher.stripes

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

data class Vertex(
    val x: Float,
    val y: Float,
)

data class StripeBand(
    val index: Int,
    val vertices: List<Vertex>,
    val width: Float,
    val alpha: Float,
    val labelAnchor: Vertex,
)

data class StripeGeometry(
    val stripes: List<StripeBand>,
    val anchor: Vertex,
    val bottomRegionTop: Float,
)

fun activeStripeIndexForProgress(progress: Float, stripeCount: Int = 5): Int {
    val maxProgress = stripeCount.toFloat()
    val clamped = progress.coerceIn(0f, maxProgress)
    if (clamped <= 1f) return 0
    return floor(clamped - 1f).toInt().coerceIn(0, stripeCount - 1)
}

fun progressForFingerPosition(
    fingerX: Float,
    fingerY: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    config: StripeConfig = StripeConfig(),
): Float {
    val count = config.stripeCount.coerceAtLeast(1)
    if (count == 1 || canvasWidth <= 0f || canvasHeight <= 0f) return 1f

    val regionHeight = canvasHeight * config.bottomRegionFraction
    val bottomRegionTop = canvasHeight - regionHeight
    val anchorX = canvasWidth * 0.5f
    val anchorY = bottomRegionTop + regionHeight * 0.5f

    val totalSpan = min(canvasWidth, regionHeight) * config.spanFraction
    val bandWidth = totalSpan / count
    val firstCenter = -totalSpan * 0.5f + bandWidth * 0.5f
    val lastCenter = totalSpan * 0.5f - bandWidth * 0.5f
    val centerSpan = (lastCenter - firstCenter).coerceAtLeast(1e-4f)

    val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
    val nx = sin(theta)
    val ny = cos(theta)
    val projected = (fingerX - anchorX) * nx + (fingerY - anchorY) * ny

    val t = (projected - firstCenter) / centerSpan
    return (1f + t * (count - 1)).coerceIn(1f, count.toFloat())
}

fun computeStripeGeometry(
    progress: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    config: StripeConfig = StripeConfig(),
): StripeGeometry {
    val count = config.stripeCount.coerceAtLeast(1)
    val clampedProgress = progress.coerceIn(0f, count.toFloat())
    val regionHeight = canvasHeight * config.bottomRegionFraction
    val bottomRegionTop = canvasHeight - regionHeight
    val anchor = Vertex(
        x = canvasWidth * 0.5f,
        y = bottomRegionTop + regionHeight * 0.5f,
    )

    if (canvasWidth <= 0f || canvasHeight <= 0f || regionHeight <= 0f) {
        return StripeGeometry(
            stripes = List(count) { index ->
                StripeBand(
                    index = index,
                    vertices = emptyList(),
                    width = 0f,
                    alpha = 0f,
                    labelAnchor = anchor,
                )
            },
            anchor = anchor,
            bottomRegionTop = bottomRegionTop,
        )
    }

    val alpha = 1f

    // Smoothly interpolate weights: at progress=0 all are 1f (equal); at 1..5 one stripe is widest.
    val weights = FloatArray(count) { 1f }
    if (clampedProgress <= 1f) {
        weights[0] = lerp(1f, config.activeWidthRatio, clampedProgress)
    } else if (count > 1) {
        val activeFloat = (clampedProgress - 1f).coerceIn(0f, (count - 1).toFloat())
        val lowerIdx = floor(activeFloat).toInt().coerceIn(0, count - 2)
        val frac = (activeFloat - lowerIdx).coerceIn(0f, 1f)
        weights[lowerIdx] = lerp(config.activeWidthRatio, 1f, frac)
        weights[lowerIdx + 1] = lerp(1f, config.activeWidthRatio, frac)
    }

    val totalWeight = weights.sum()
    val totalSpan = min(canvasWidth, regionHeight) * config.spanFraction

    val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
    // Unit normal pointing top-left -> bottom-right perpendicular to the diagonal direction (cos theta, -sin theta).
    val nx = sin(theta)
    val ny = cos(theta)

    val screenRect = listOf(
        Vertex(0f, 0f),
        Vertex(canvasWidth, 0f),
        Vertex(canvasWidth, canvasHeight),
        Vertex(0f, canvasHeight),
    )

    val bottomRightCornerDist = (canvasWidth - anchor.x) * nx + (canvasHeight - anchor.y) * ny

    var cursor = -totalSpan * 0.5f
    val stripes = ArrayList<StripeBand>(count)
    for (i in 0 until count) {
        val bandWidth = totalSpan * (weights[i] / totalWeight)
        val sStart = cursor
        val sEnd = if (i == count - 1) {
            maxOf(cursor + bandWidth, bottomRightCornerDist + 1f)
        } else {
            cursor + bandWidth
        }
        cursor += bandWidth

        val clipped = clipPolygonToBand(
            polygon = screenRect,
            origin = anchor,
            nx = nx,
            ny = ny,
            sMin = sStart,
            sMax = sEnd,
        )
        val labelAnchor = computeCentroid(clipped, anchor)
        stripes.add(
            StripeBand(
                index = i,
                vertices = clipped,
                width = bandWidth,
                alpha = alpha,
                labelAnchor = labelAnchor,
            ),
        )
    }

    return StripeGeometry(
        stripes = stripes,
        anchor = anchor,
        bottomRegionTop = bottomRegionTop,
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun clipPolygonToBand(
    polygon: List<Vertex>,
    origin: Vertex,
    nx: Float,
    ny: Float,
    sMin: Float,
    sMax: Float,
): List<Vertex> {
    val afterMin = clipAgainstHalfPlane(polygon) { v ->
        ((v.x - origin.x) * nx + (v.y - origin.y) * ny) - sMin
    }
    if (afterMin.isEmpty()) return emptyList()
    return clipAgainstHalfPlane(afterMin) { v ->
        sMax - ((v.x - origin.x) * nx + (v.y - origin.y) * ny)
    }
}

private inline fun clipAgainstHalfPlane(
    polygon: List<Vertex>,
    signedDistance: (Vertex) -> Float,
): List<Vertex> {
    if (polygon.isEmpty()) return emptyList()
    val output = ArrayList<Vertex>(polygon.size + 2)
    var prev = polygon.last()
    var prevDist = signedDistance(prev)

    for (curr in polygon) {
        val currDist = signedDistance(curr)
        val currInside = currDist >= 0f
        val prevInside = prevDist >= 0f

        if (currInside) {
            if (!prevInside) {
                output.add(intersect(prev, curr, prevDist, currDist))
            }
            output.add(curr)
        } else if (prevInside) {
            output.add(intersect(prev, curr, prevDist, currDist))
        }

        prev = curr
        prevDist = currDist
    }
    return output
}

private fun intersect(a: Vertex, b: Vertex, da: Float, db: Float): Vertex {
    val denom = da - db
    if (denom == 0f) return a
    val t = (da / denom).coerceIn(0f, 1f)
    return Vertex(
        x = a.x + (b.x - a.x) * t,
        y = a.y + (b.y - a.y) * t,
    )
}

private fun computeCentroid(vertices: List<Vertex>, fallback: Vertex): Vertex {
    if (vertices.isEmpty()) return fallback
    var sx = 0f
    var sy = 0f
    for (v in vertices) {
        sx += v.x
        sy += v.y
    }
    return Vertex(sx / vertices.size, sy / vertices.size)
}
