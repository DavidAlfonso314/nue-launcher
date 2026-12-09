package com.nue.launcher.stripes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class StripeGeometryTest {

    private val width = 1344f
    private val height = 2992f
    private val config = StripeConfig()

    private fun normalOffsets(geom: StripeGeometry): Pair<Float, Float> {
        val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
        val nx = sin(theta)
        val ny = cos(theta)
        val redMin = geom.stripes.first().vertices.minOf { (it.x - geom.anchor.x) * nx + (it.y - geom.anchor.y) * ny }
        val whiteMax = geom.stripes.last().vertices.maxOf { (it.x - geom.anchor.x) * nx + (it.y - geom.anchor.y) * ny }
        return redMin to whiteMax
    }

    @Test
    fun `at openAmount 0 all alphas are 1, all widths equal, and none is widest`() {
        val geometry = computeStripeGeometry(0f, 0f, 0f, width, height, config)
        assertEquals(config.stripeCount, geometry.stripes.size)
        val firstWidth = geometry.stripes.first().width
        for (stripe in geometry.stripes) {
            assertEquals(1f, stripe.alpha, 1e-6f)
            assertEquals(firstWidth, stripe.width, 1e-3f)
        }
    }

    @Test
    fun `at openAmount 1 integer selections 0 to 4 exactly one stripe is widest`() {
        for (s in 0 until config.stripeCount) {
            val geometry = computeStripeGeometry(s.toFloat(), 1f, 0f, width, height, config)
            val maxWidth = geometry.stripes.maxOf { it.width }
            val widestCount = geometry.stripes.count { abs(it.width - maxWidth) < 1e-3f }
            assertEquals("Expected exactly one widest stripe at selection=$s", 1, widestCount)
        }
    }

    @Test
    fun `red top edge and white bottom edge are fixed across selection and openAmount`() {
        val base = normalOffsets(computeStripeGeometry(0f, 0f, 0f, width, height, config))
        for (openAmount in listOf(0f, 0.25f, 0.5f, 1f)) {
            for (step in 0..80) {
                val sel = step * 0.05f
                val geom = computeStripeGeometry(sel, openAmount, 0f, width, height, config)
                val (redTop, whiteBottom) = normalOffsets(geom)
                assertEquals(base.first, redTop, 0.01f)
                assertEquals(base.second, whiteBottom, 0.01f)
            }
        }
    }

    @Test
    fun `touch-down openAmount sweep 0 to 1 is monotonic with zero non-selected activation`() {
        val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
        val nx = sin(theta)
        val ny = cos(theta)
        for (k in 0 until config.stripeCount) {
            var prevEdges: List<Float>? = null
            var prevDirs: List<Int>? = null
            for (step in 0..20) {
                val openAmount = step * 0.05f
                val geom = computeStripeGeometry(k.toFloat(), openAmount, 0f, width, height, config)
                val edges = geom.stripes.map { band ->
                    band.vertices.minOf { (it.x - geom.anchor.x) * nx + (it.y - geom.anchor.y) * ny }
                }
                if (prevEdges != null) {
                    val dirs = edges.indices.map { i ->
                        val d = edges[i] - prevEdges!![i]
                        when {
                            d > 1e-3f -> 1
                            d < -1e-3f -> -1
                            else -> 0
                        }
                    }
                    if (prevDirs != null) {
                        for (i in dirs.indices) {
                            if (dirs[i] != 0 && prevDirs!![i] != 0) {
                                assertEquals("Edge $i reversed at k=$k openAmount=$openAmount", prevDirs!![i], dirs[i])
                            }
                        }
                    }
                    prevDirs = dirs.mapIndexed { i, d -> if (d != 0) d else prevDirs?.get(i) ?: 0 }
                }
                prevEdges = edges
            }
        }
    }

    @Test
    fun `all widths positive across selection 0 to 4 at openAmount 1`() {
        for (step in 0..80) {
            val sel = step * 0.05f
            val geom = computeStripeGeometry(sel, 1f, 0f, width, height, config)
            for (stripe in geom.stripes) {
                assertTrue("Width must be positive at sel=$sel", stripe.width > 0f)
            }
        }
    }

    @Test
    fun `hysteresis prevents flipping near band boundary`() {
        val density = 3f
        val regionHeight = height * config.bottomRegionFraction
        val bottomRegionTop = height - regionHeight
        val anchorX = width * 0.5f
        val anchorY = bottomRegionTop + regionHeight * 0.5f
        val visualSpan = minOf(width, regionHeight) * config.spanFraction
        val bandWidth = maxOf(visualSpan / config.stripeCount, config.minSelectionBandDp * density)
        val theta = config.diagonalAngleDegrees * (PI.toFloat() / 180f)
        val nx = sin(theta)
        val ny = cos(theta)

        val boundaryOffset = -1.5f * bandWidth
        val sPast = selectionForFingerPosition(
            fingerX = anchorX + (boundaryOffset + 0.05f * bandWidth) * nx,
            fingerY = anchorY + (boundaryOffset + 0.05f * bandWidth) * ny,
            canvasWidth = width,
            canvasHeight = height,
            config = config,
            density = density,
            currentActiveIndex = 0,
        )
        assertEquals(0, activeStripeIndexForSelection(sPast, config.stripeCount))

        val sBefore = selectionForFingerPosition(
            fingerX = anchorX + (boundaryOffset - 0.05f * bandWidth) * nx,
            fingerY = anchorY + (boundaryOffset - 0.05f * bandWidth) * ny,
            canvasWidth = width,
            canvasHeight = height,
            config = config,
            density = density,
            currentActiveIndex = 1,
        )
        assertEquals(1, activeStripeIndexForSelection(sBefore, config.stripeCount))
    }

    @Test
    fun `isPointInPolygon handles inside, outside, and edge points`() {
        val square = listOf(Vertex(0f, 0f), Vertex(10f, 0f), Vertex(10f, 10f), Vertex(0f, 10f))
        assertTrue(isPointInPolygon(5f, 5f, square))
        assertTrue(!isPointInPolygon(15f, 5f, square))
        assertTrue(isPointInPolygon(0f, 5f, square))
    }

    @Test
    fun `white polygon excludes bottom-right corner when cornerFill is 0 and includes it when 1`() {
        for (s in listOf(3f, 3.5f, 4f)) {
            val geom = computeStripeGeometry(s, 1f, 0f, width, height, config)
            assertTrue(!isPointInPolygon(width, height, geom.stripes.last().vertices))
        }
        val openWhite = computeStripeGeometry(4f, 1f, 1f, width, height, config)
        assertTrue(isPointInPolygon(width, height, openWhite.stripes.last().vertices))
    }

    @Test
    fun `tap hit-test finds stripe above bottom-third line`() {
        val geometry = computeStripeGeometry(0f, 0f, 0f, width, height, config)
        val orangeTopVertex = geometry.stripes[1].vertices.minByOrNull { it.y }!!
        val testX = orangeTopVertex.x
        val testY = orangeTopVertex.y + 10f
        assertTrue(testY < geometry.bottomRegionTop)
        assertEquals(1, stripeIndexAtPoint(testX, testY, geometry))
    }

    @Test
    fun `folder icon slots stay inside stripe polygon for stripes 0 to 3`() {
        for (idx in 0..3) {
            val geom = computeStripeGeometry(idx.toFloat(), 1f, 0f, width, height, config)
            val band = geom.stripes[idx]
            val slots = computeFolderIconSlots(band, 4, config)
            assertEquals(4, slots.size)
            for (slot in slots) {
                assertTrue(
                    "Slot ${slot.index} outside stripe $idx at (${slot.center.x}, ${slot.center.y})",
                    isPointInPolygon(slot.center.x, slot.center.y, band.vertices),
                )
            }
        }
    }

    @Test
    fun `tray grid slots stay inside white corner polygon`() {
        val geom = computeStripeGeometry(4f, 1f, 1f, width, height, config)
        val whiteBand = geom.stripes[4]
        val layout = computeTrayGridSlots(whiteBand, 16, width, height)
        assertTrue(layout.slots.isNotEmpty())
        for (slot in layout.slots) {
            assertTrue(
                "Tray slot ${slot.index} outside white polygon at (${slot.center.x}, ${slot.center.y})",
                isPointInPolygon(slot.center.x, slot.center.y, whiteBand.vertices),
            )
        }
    }
}
