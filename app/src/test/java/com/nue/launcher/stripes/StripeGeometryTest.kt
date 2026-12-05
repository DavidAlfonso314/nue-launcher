package com.nue.launcher.stripes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class StripeGeometryTest {

    private val width = 1344f
    private val height = 2992f
    private val config = StripeConfig()

    @Test
    fun `at progress 0 all alphas are 1, all widths equal, and none is widest`() {
        val geometry = computeStripeGeometry(0f, width, height, config)
        assertEquals(config.stripeCount, geometry.stripes.size)
        val firstWidth = geometry.stripes.first().width
        for (stripe in geometry.stripes) {
            assertEquals(1f, stripe.alpha, 1e-6f)
            assertEquals(firstWidth, stripe.width, 1e-3f)
        }
        val maxWidth = geometry.stripes.maxOf { it.width }
        val widestCount = geometry.stripes.count { abs(it.width - maxWidth) < 1e-3f }
        assertEquals(config.stripeCount, widestCount)
    }

    @Test
    fun `at open integer progress values 1 to 5 exactly one stripe is widest`() {
        for (p in 1..5) {
            val geometry = computeStripeGeometry(p.toFloat(), width, height, config)
            val maxWidth = geometry.stripes.maxOf { it.width }
            val widestCount = geometry.stripes.count { abs(it.width - maxWidth) < 1e-3f }
            assertEquals("Expected exactly one widest stripe at progress=$p", 1, widestCount)
        }
    }

    @Test
    fun `widths and alphas are continuous across 0_05 steps from 0 to 5`() {
        val steps = 100
        val maxAllowedWidthJump = 30f
        val maxAllowedAlphaJump = 1e-5f

        var prev = computeStripeGeometry(0f, width, height, config)
        for (step in 1..steps) {
            val progress = step * 0.05f
            val curr = computeStripeGeometry(progress, width, height, config)
            for (i in 0 until config.stripeCount) {
                val dw = abs(curr.stripes[i].width - prev.stripes[i].width)
                val da = abs(curr.stripes[i].alpha - prev.stripes[i].alpha)
                assertTrue("Width jump too large at progress=$progress stripe=$i: $dw", dw <= maxAllowedWidthJump)
                assertTrue("Alpha jump too large at progress=$progress stripe=$i: $da", da <= maxAllowedAlphaJump)
            }
            prev = curr
        }
    }

    @Test
    fun `diagonal anchor point is identical across all progress values`() {
        val baseAnchor = computeStripeGeometry(0f, width, height, config).anchor
        for (step in 1..100) {
            val progress = step * 0.05f
            val anchor = computeStripeGeometry(progress, width, height, config).anchor
            assertEquals(baseAnchor.x, anchor.x, 1e-6f)
            assertEquals(baseAnchor.y, anchor.y, 1e-6f)
        }
    }

    @Test
    fun `all vertices stay inside the screen rect`() {
        val eps = 1e-2f
        for (step in 0..100) {
            val progress = step * 0.05f
            val geometry = computeStripeGeometry(progress, width, height, config)
            for (stripe in geometry.stripes) {
                for (v in stripe.vertices) {
                    assertTrue("x out of bounds at progress=$progress: ${v.x}", v.x >= -eps && v.x <= width + eps)
                    assertTrue("y out of bounds at progress=$progress: ${v.y}", v.y >= -eps && v.y <= height + eps)
                }
            }
        }
    }
}
