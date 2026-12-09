package com.nue.launcher.stripes

const val DEBUG_OVERLAY: Boolean = true

data class StripeConfig(
    val stripeCount: Int = 5,
    val bottomRegionFraction: Float = 1f / 3f,
    val diagonalAngleDegrees: Float = 32f,
    val activeWidthRatio: Float = 2.6f,
    val snapDurationMs: Int = 250,
    val touchJumpDurationMs: Int = 100,
    val swipeUpThresholdDp: Float = 96f,
    val minDragSlopDp: Float = 8f,
    val flingVelocityThresholdDpPerSec: Float = 600f,
    val spanFraction: Float = 0.9f,
    val minSelectionBandDp: Float = 72f,
    val selectionHysteresis: Float = 0.6f,
)
