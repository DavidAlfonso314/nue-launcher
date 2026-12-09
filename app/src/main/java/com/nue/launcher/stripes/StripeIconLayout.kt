package com.nue.launcher.stripes

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class IconSlot(
    val index: Int,
    val center: Vertex,
    val iconSize: Float,
)

fun globalIconSize(
    canvasWidth: Float,
    canvasHeight: Float,
    config: StripeConfig = StripeConfig(),
): Float {
    val count = config.stripeCount.coerceAtLeast(1)
    val regionHeight = canvasHeight * config.bottomRegionFraction
    val totalSpan = min(canvasWidth, regionHeight) * config.spanFraction
    val openActiveWidth = totalSpan * (config.activeWidthRatio / ((count - 1) + config.activeWidthRatio))
    return openActiveWidth * 0.36f
}

fun computeFolderIconSlots(
    band: StripeBand,
    itemCount: Int,
    iconSize: Float,
    anchor: Vertex,
    config: StripeConfig = StripeConfig(),
): List<IconSlot> {
    if (itemCount <= 0 || band.vertices.size < 3 || iconSize <= 0f) return emptyList()

    val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
    val nx = sin(theta)
    val ny = cos(theta)
    val dx = cos(theta)
    val dy = -sin(theta)

    val midNormal = (band.sStart + band.sEnd) * 0.5f
    val centerOrigin = Vertex(anchor.x + midNormal * nx, anchor.y + midNormal * ny)

    var tMin = Float.POSITIVE_INFINITY
    var tMax = Float.NEGATIVE_INFINITY
    for (v in band.vertices) {
        val t = (v.x - centerOrigin.x) * dx + (v.y - centerOrigin.y) * dy
        if (t < tMin) tMin = t
        if (t > tMax) tMax = t
    }

    val margin = iconSize * 1.25f
    val usableStart = tMin + margin
    val usableEnd = tMax - margin
    if (usableEnd <= usableStart) {
        val midT = (tMin + tMax) * 0.5f
        return List(itemCount) { i ->
            IconSlot(i, Vertex(centerOrigin.x + midT * dx, centerOrigin.y + midT * dy), iconSize)
        }
    }

    val step = if (itemCount == 1) 0f else (usableEnd - usableStart) / (itemCount - 1)
    val firstT = if (itemCount == 1) (usableStart + usableEnd) * 0.5f else usableStart

    return List(itemCount) { i ->
        val t = firstT + i * step
        IconSlot(
            index = i,
            center = Vertex(centerOrigin.x + t * dx, centerOrigin.y + t * dy),
            iconSize = iconSize,
        )
    }
}

fun computeWhite123Slots(
    whiteBand: StripeBand,
    itemCount: Int,
    iconSize: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    bottomInsetPx: Float = 0f,
): List<IconSlot> {
    val count = minOf(itemCount, 6)
    if (count <= 0 || whiteBand.vertices.size < 3 || iconSize <= 0f) return emptyList()

    val hSpacing = iconSize * 1.15f
    val vSpacing = iconSize * 1.15f
    val bottomSafeY = minOf(
        canvasHeight - bottomInsetPx - iconSize * 0.75f,
        whiteBand.labelAnchor.y + vSpacing,
    )

    val rowCounts = listOf(1, 2, 3)
    val centerX = whiteBand.labelAnchor.x
    val slots = ArrayList<IconSlot>(count)
    var idx = 0
    for (rowIdx in rowCounts.indices) {
        val rowCount = rowCounts[rowIdx]
        val y = bottomSafeY - (2 - rowIdx) * vSpacing
        val rowCenterX = centerX - (rowIdx - 1) * vSpacing * 0.6f
        val rowStartX = rowCenterX - (rowCount - 1) * hSpacing * 0.5f
        for (col in 0 until rowCount) {
            if (idx >= count) break
            val x = rowStartX + col * hSpacing
            slots.add(IconSlot(index = idx, center = Vertex(x, y), iconSize = iconSize))
            idx++
        }
    }
    return slots
}
