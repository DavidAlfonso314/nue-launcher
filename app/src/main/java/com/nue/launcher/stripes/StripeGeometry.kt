package com.nue.launcher.stripes

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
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

fun activeStripeIndexForSelection(selection: Float, stripeCount: Int = 5): Int =
    selection.roundToInt().coerceIn(0, (stripeCount - 1).coerceAtLeast(0))

fun selectionForFingerPosition(
    fingerX: Float,
    fingerY: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    config: StripeConfig = StripeConfig(),
    density: Float = 1f,
    currentActiveIndex: Int? = null,
): Float {
    val count = config.stripeCount.coerceAtLeast(1)
    if (count == 1 || canvasWidth <= 0f || canvasHeight <= 0f) return 0f

    val regionHeight = canvasHeight * config.bottomRegionFraction
    val bottomRegionTop = canvasHeight - regionHeight
    val anchorX = canvasWidth * 0.5f
    val anchorY = bottomRegionTop + regionHeight * 0.5f

    val visualSpan = min(canvasWidth, regionHeight) * config.spanFraction
    val minBandPx = config.minSelectionBandDp * density
    val bandWidth = maxOf(visualSpan / count, minBandPx)
    val totalSpan = bandWidth * count
    val firstCenter = -totalSpan * 0.5f + bandWidth * 0.5f
    val lastCenter = totalSpan * 0.5f - bandWidth * 0.5f
    val centerSpan = (lastCenter - firstCenter).coerceAtLeast(1e-4f)

    val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
    val nx = sin(theta)
    val ny = cos(theta)
    val projected = (fingerX - anchorX) * nx + (fingerY - anchorY) * ny

    val t = (projected - firstCenter) / centerSpan
    val rawSelection = (t * (count - 1)).coerceIn(0f, (count - 1).toFloat())

    if (currentActiveIndex == null) return rawSelection

    val curr = currentActiveIndex.coerceIn(0, count - 1).toFloat()
    val h = config.selectionHysteresis.coerceIn(0.5f, 0.99f)
    return when {
        rawSelection > curr && rawSelection < curr + h ->
            rawSelection.coerceAtMost(curr + 0.49f)
        rawSelection < curr && rawSelection > curr - h ->
            rawSelection.coerceAtLeast(curr - 0.49f)
        else -> rawSelection
    }
}

fun computeStripeGeometry(
    selection: Float,
    openAmount: Float,
    cornerFill: Float = 0f,
    canvasWidth: Float,
    canvasHeight: Float,
    config: StripeConfig = StripeConfig(),
): StripeGeometry {
    val count = config.stripeCount.coerceAtLeast(1)
    val clampedSelection = selection.coerceIn(0f, (count - 1).toFloat())
    val clampedOpen = openAmount.coerceIn(0f, 1f)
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
    val rawWidths = FloatArray(count) { i ->
        val activation = clampedOpen * maxOf(0f, 1f - abs(clampedSelection - i))
        1f + (config.activeWidthRatio - 1f) * activation
    }
    val sumRaw = rawWidths.sum().coerceAtLeast(1e-4f)

    val totalSpan = min(canvasWidth, regionHeight) * config.spanFraction
    val cornerFactor = cornerFill.coerceIn(0f, 1f)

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
        val bandWidth = totalSpan * (rawWidths[i] / sumRaw)
        val sStart = cursor
        val sEnd = if (i == count - 1) {
            val extendedEnd = maxOf(cursor + bandWidth, bottomRightCornerDist + 1f)
            lerp(cursor + bandWidth, extendedEnd, cornerFactor)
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

fun isPointInPolygon(x: Float, y: Float, vertices: List<Vertex>): Boolean {
    if (vertices.size < 3) return false
    val eps = 1e-3f
    var inside = false
    var j = vertices.lastIndex
    for (i in vertices.indices) {
        val a = vertices[j]
        val b = vertices[i]
        // Check if (x, y) lies on segment a-b.
        val cross = (b.x - a.x) * (y - a.y) - (b.y - a.y) * (x - a.x)
        if (kotlin.math.abs(cross) <= eps) {
            val minX = minOf(a.x, b.x) - eps
            val maxX = maxOf(a.x, b.x) + eps
            val minY = minOf(a.y, b.y) - eps
            val maxY = maxOf(a.y, b.y) + eps
            if (x in minX..maxX && y in minY..maxY) return true
        }
        val intersects = ((b.y > y) != (a.y > y)) &&
            (x < (a.x - b.x) * (y - b.y) / (a.y - b.y) + b.x)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

fun stripeIndexAtPoint(x: Float, y: Float, geometry: StripeGeometry): Int? {
    for (band in geometry.stripes) {
        if (band.alpha > 0f && band.vertices.size >= 3 && isPointInPolygon(x, y, band.vertices)) {
            return band.index
        }
    }
    return null
}
