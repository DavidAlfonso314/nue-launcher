package com.nue.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nue.launcher.stripes.DEBUG_OVERLAY
import com.nue.launcher.stripes.StripeConfig
import com.nue.launcher.stripes.StripeOverlay
import com.nue.launcher.stripes.activeStripeIndexForProgress
import com.nue.launcher.stripes.progressForFingerPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private val LauncherBackgroundColor = Color(0xFF2B2B2B)

enum class GestureState {
    Closed,
    Dragging,
    Snapping,
    Open,
}

@Composable
fun LauncherScreen(
    homePressCount: Int = 0,
    viewModel: LauncherViewModel = viewModel(),
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var showDebugList by rememberSaveable { mutableStateOf(false) }

    val config = remember { StripeConfig() }
    val progressAnimatable = remember { Animatable(0f) }
    var gestureState by remember { mutableStateOf(GestureState.Closed) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }

    val density = LocalDensity.current
    val minDragSlopPx = with(density) { config.minDragSlopDp.dp.toPx() }
    val swipeUpThresholdPx = with(density) { config.swipeUpThresholdDp.dp.toPx() }
    val flingVelocityThresholdPx = with(density) { config.flingVelocityThresholdDpPerSec.dp.toPx() }

    LaunchedEffect(homePressCount) {
        if (homePressCount > 0) {
            showDebugList = false
            snapJob?.cancel()
            progressAnimatable.snapTo(0f)
            gestureState = GestureState.Closed
        }
    }

    // A launcher must never finish itself on Back.
    BackHandler(enabled = true) {}

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LauncherBackgroundColor)
            .onSizeChanged { canvasSize = it }
            .pointerInput(showDebugList) {
                if (showDebugList) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    val longPressResult = withTimeoutOrNull(longPressTimeout) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                            if (!change.pressed || change.isConsumed) return@withTimeoutOrNull false
                            val moved = (change.position - down.position).getDistance()
                            if (moved > touchSlop) return@withTimeoutOrNull false
                        }
                        @Suppress("UNREACHABLE_CODE")
                        false
                    }
                    if (longPressResult == null) {
                        showDebugList = true
                    }
                }
            }
            .pointerInput(showDebugList, config) {
                if (showDebugList) return@pointerInput

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    if (w <= 0f || h <= 0f) return@awaitEachGesture

                    val bottomRegionTop = h * (1f - config.bottomRegionFraction)
                    if (down.position.y < bottomRegionTop) return@awaitEachGesture

                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var started = false
                    var accumulatedDx = 0f
                    var accumulatedDy = 0f
                    var lastX = down.position.x
                    var lastY = down.position.y
                    val startProgress = progressAnimatable.value

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val delta = change.positionChange()
                        accumulatedDx += delta.x
                        accumulatedDy += delta.y
                        lastX = change.position.x
                        lastY = change.position.y

                        if (!started) {
                            if (abs(accumulatedDy) >= minDragSlopPx && abs(accumulatedDy) > abs(accumulatedDx)) {
                                started = true
                                snapJob?.cancel()
                                gestureState = GestureState.Dragging
                                change.consume()
                                val target = progressForFingerPosition(lastX, lastY, w, h, config)
                                if (startProgress == 0f) {
                                    snapJob = scope.launch {
                                        progressAnimatable.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(
                                                durationMillis = config.touchJumpDurationMs,
                                                easing = FastOutSlowInEasing,
                                            ),
                                        )
                                    }
                                } else {
                                    scope.launch { progressAnimatable.snapTo(target) }
                                }
                            }
                        } else {
                            change.consume()
                            val target = progressForFingerPosition(lastX, lastY, w, h, config)
                            if (snapJob?.isActive != true) {
                                scope.launch { progressAnimatable.snapTo(target) }
                            }
                        }
                    }

                    if (started) {
                        val velocityY = velocityTracker.calculateVelocity().y
                        val totalDragY = lastY - down.position.y
                        val targetProgress = when {
                            totalDragY <= -swipeUpThresholdPx || velocityY <= -flingVelocityThresholdPx -> 0f
                            else -> progressForFingerPosition(lastX, lastY, w, h, config)
                                .roundToInt()
                                .toFloat()
                                .coerceIn(1f, config.stripeCount.toFloat())
                        }

                        snapJob?.cancel()
                        gestureState = GestureState.Snapping
                        snapJob = scope.launch {
                            progressAnimatable.animateTo(
                                targetValue = targetProgress,
                                animationSpec = tween(
                                    durationMillis = config.snapDurationMs,
                                    easing = FastOutSlowInEasing,
                                ),
                            )
                            gestureState = if (targetProgress == 0f) {
                                GestureState.Closed
                            } else {
                                GestureState.Open
                            }
                        }
                    }
                }
            },
    ) {
        if (showDebugList) {
            DebugAppList(
                apps = apps,
                onAppClick = { app ->
                    showDebugList = false
                    viewModel.launchApp(app)
                },
                onToggleVisibility = { showDebugList = false },
            )
        } else {
            StripeOverlay(
                progress = progressAnimatable.value,
                isOpen = gestureState == GestureState.Open,
                config = config,
            )

            if (DEBUG_OVERLAY) {
                val progress = progressAnimatable.value
                val activeIndex = activeStripeIndexForProgress(progress, config.stripeCount)
                Text(
                    text = String.format(
                        Locale.US,
                        "progress: %.2f\nactive: %d\nstate: %s\ncanvas: %dx%d px",
                        progress,
                        activeIndex,
                        gestureState.name,
                        canvasSize.width,
                        canvasSize.height,
                    ),
                    color = Color(0xCCFFFFFF),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
