package com.nue.launcher.stripes

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class IconSlot(
    val index: Int,
    val center: Vertex,
    val iconSize: Float,
)

data class TrayGridLayout(
    val slots: List<IconSlot>,
    val boundsLeft: Float,
    val boundsTop: Float,
    val boundsRight: Float,
    val boundsBottom: Float,
    val maxScrollPx: Float,
)

fun computeFolderIconSlots(
    band: StripeBand,
    itemCount: Int,
    config: StripeConfig = StripeConfig(),
): List<IconSlot> {
    if (itemCount <= 0 || band.vertices.size < 3 || band.width <= 0f) return emptyList()

    val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
    val dx = cos(theta)
    val dy = -sin(theta)
    val origin = band.labelAnchor

    var tMin = Float.POSITIVE_INFINITY
    var tMax = Float.NEGATIVE_INFINITY
    for (v in band.vertices) {
        val t = (v.x - origin.x) * dx + (v.y - origin.y) * dy
        if (t < tMin) tMin = t
        if (t > tMax) tMax = t
    }

    val iconSize = band.width * 0.42f
    val margin = iconSize * 0.9f
    val usableStart = tMin + margin
    val usableEnd = tMax - margin
    if (usableEnd <= usableStart) {
        return List(itemCount) { i -> IconSlot(i, origin, iconSize) }
    }

    val usableSpan = usableEnd - usableStart
    val step = if (itemCount == 1) 0f else min(usableSpan / itemCount, iconSize * 1.9f)
    val groupSpan = step * (itemCount - 1)
    val mid = (usableStart + usableEnd) * 0.5f
    val firstT = mid - groupSpan * 0.5f

    return List(itemCount) { i ->
        val t = firstT + i * step
        IconSlot(
            index = i,
            center = Vertex(origin.x + t * dx, origin.y + t * dy),
            iconSize = iconSize,
        )
    }
}

fun computeTrayGridSlots(
    whiteBand: StripeBand,
    itemCount: Int,
    canvasWidth: Float,
    canvasHeight: Float,
    scrollOffsetPx: Float = 0f,
    columns: Int = 4,
): TrayGridLayout {
    if (itemCount <= 0 || whiteBand.vertices.size < 3 || canvasWidth <= 0f || canvasHeight <= 0f) {
        return TrayGridLayout(emptyList(), 0f, 0f, 0f, 0f, 0f)
    }

    val minX = whiteBand.vertices.minOf { it.x }
    val maxX = whiteBand.vertices.maxOf { it.x }
    val minY = whiteBand.vertices.minOf { it.y }
    val maxY = whiteBand.vertices.maxOf { it.y }

    val pad = min(canvasWidth, canvasHeight) * 0.04f
    val boundsLeft = (minX + (maxX - minX) * 0.35f).coerceAtLeast(pad)
    val boundsRight = (maxX - pad).coerceAtLeast(boundsLeft + 1f)
    val boundsTop = (minY + (maxY - minY) * 0.35f).coerceAtLeast(pad)
    val boundsBottom = (maxY - pad).coerceAtLeast(boundsTop + 1f)

    val gridWidth = boundsRight - boundsLeft
    val cellWidth = gridWidth / columns.coerceAtLeast(1)
    val iconSize = (cellWidth * 0.52f).coerceAtLeast(1f)
    val rowHeight = iconSize * 1.65f

    val rows = ceil(itemCount.toFloat() / columns).toInt()
    val totalContentHeight = rows * rowHeight
    val visibleHeight = boundsBottom - boundsTop
    val maxScrollPx = (totalContentHeight - visibleHeight).coerceAtLeast(0f)
    val clampedScroll = scrollOffsetPx.coerceIn(0f, maxScrollPx)

    val slots = ArrayList<IconSlot>(itemCount)
    for (i in 0 until itemCount) {
        val col = i % columns
        val row = i / columns
        val cx = boundsLeft + cellWidth * (col + 0.5f)
        val cy = boundsTop + rowHeight * (row + 0.5f) - clampedScroll
        if (cy + iconSize * 0.5f >= boundsTop &&
            cy - iconSize * 0.5f <= boundsBottom &&
            isPointInPolygon(cx, cy, whiteBand.vertices)
        ) {
            slots.add(IconSlot(index = i, center = Vertex(cx, cy), iconSize = iconSize))
        }
    }

    return TrayGridLayout(
        slots = slots,
        boundsLeft = boundsLeft,
        boundsTop = boundsTop,
        boundsRight = boundsRight,
        boundsBottom = boundsBottom,
        maxScrollPx = maxScrollPx,
    )
}
