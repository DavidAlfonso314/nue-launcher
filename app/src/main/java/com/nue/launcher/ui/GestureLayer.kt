package com.nue.launcher.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nue.launcher.data.AppInfo
import com.nue.launcher.stripes.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GestureLayer(
    config: StripeConfig, density: androidx.compose.ui.platform.Density,
    selectionAnimatable: Animatable<Float, androidx.animation.AnimationVector1D>,
    openAmountAnimatable: Animatable<Float, androidx.animation.AnimationVector1D>,
    iconAlphaAnimatable: Animatable<Float, androidx.animation.AnimationVector1D>,
    gestureState: GestureState,
    onGestureStateChange: (GestureState) -> Unit,
    onModeChange: (LauncherMode) -> Unit,
    onSettingsToggle: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    activeApps: List<AppInfo>, iconBitmaps: Map<String, ImageBitmap>,
    apps: List<AppInfo>, canvasSize: IntSize, bottomInsetPx: Float,
    snapJob: Job?, onSnapJobChange: (Job?) -> Unit,
    openJob: Job?, onOpenJobChange: (Job?) -> Unit,
    onReleaseText: (String) -> Unit,
) {
    val w = canvasSize.width.toFloat()
    val h = canvasSize.height.toFloat()
    val scope = rememberCoroutineScope()
    val minDragSlopPx = with(density) { config.minDragSlopDp.dp.toPx() }
    val swipeUpThresholdPx = with(density) { config.swipeUpThresholdDp.dp.toPx() }
    Box(modifier = Modifier.fillMaxSize()) {
        // Bottom region drag gesture - swipe between stripes
        Box(modifier = Modifier.fillMaxSize().pointerInput(config, gestureState) {
            if (gestureState != GestureState.Open && gestureState != GestureState.Dragging) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val bottomRegionTop = h * (1f - config.bottomRegionFraction)
                val inBottomRegion = down.position.y >= bottomRegionTop
                if (!inBottomRegion) return@awaitEachGesture
                var started = false; var accumulatedDy = 0f; var lastX = down.position.x; var lastY = down.position.y
                val startOpenAmount = openAmountAnimatable.value
                var dragActiveIndex: Int? = if (startOpenAmount > 0f) activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount) else null
                var samples = mutableListOf(down.uptimeMillis to down.position.y)
                var maxDistance = 0f; var lastTime = down.uptimeMillis
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    lastTime = change.uptimeMillis
                    val dist = (change.position - down.position).getDistance()
                    if (dist > maxDistance) maxDistance = dist
                    if (!change.pressed) { lastY = change.position.y; samples.add(lastTime to lastY); break }
                    samples.add(lastTime to change.position.y)
                    val delta = change.positionChange()
                    accumulatedDy += delta.y
                    lastX = change.position.x; lastY = change.position.y
                    if (!started) {
                        if (abs(accumulatedDy) >= minDragSlopPx && abs(accumulatedDy) > (delta.x.let { kotlin.math.abs(it) })) {
                            started = true; snapJob?.cancel(); openJob?.cancel()
                            onGestureStateChange(GestureState.Dragging); change.consume()
                            val target = selectionForFingerPosition(lastX, lastY, w, h, config, density.density, dragActiveIndex)
                            dragActiveIndex = activeStripeIndexForSelection(target, config.stripeCount)
                            if (startOpenAmount == 0f) {
                                scope.launch { selectionAnimatable.snapTo(target) }
                                onOpenJobChange(scope.launch { openAmountAnimatable.animateTo(1f, tween(120, easing = FastOutSlowInEasing)) })
                            } else {
                                onSnapJobChange(scope.launch { selectionAnimatable.animateTo(target, tween(config.touchJumpDurationMs, easing = FastOutSlowInEasing)) })
                            }
                        }
                    } else {
                        change.consume()
                        val target = selectionForFingerPosition(lastX, lastY, w, h, config, density.density, dragActiveIndex)
                        dragActiveIndex = activeStripeIndexForSelection(target, config.stripeCount)
                        if (snapJob?.isActive != true) scope.launch { selectionAnimatable.snapTo(target) }
                    }
                }
                if (started) {
                    val netUpwardPx = down.position.y - lastY
                    val cutoff = lastTime - 100L
                    val refSample = samples.lastOrNull { it.first <= cutoff } ?: samples.first()
                    val shouldClose = netUpwardPx > swipeUpThresholdPx && lastTime > refSample.first && lastY < refSample.second
                    if (shouldClose) {
                        onReleaseText("close")
                        snapJob?.cancel(); openJob?.cancel(); onGestureStateChange(GestureState.Snapping)
                        onOpenJobChange(scope.launch { openAmountAnimatable.animateTo(0f, tween(config.snapDurationMs, easing = FastOutSlowInEasing)); onGestureStateChange(GestureState.Closed) })
                    } else {
                        val targetSel = selectionAnimatable.value.roundToInt().toFloat().coerceIn(0f, (config.stripeCount - 1).toFloat())
                        onReleaseText("open $targetSel"); snapJob?.cancel(); onGestureStateChange(GestureState.Snapping)
                        onSnapJobChange(scope.launch { selectionAnimatable.animateTo(targetSel, tween(config.snapDurationMs, easing = FastOutSlowInEasing)); onGestureStateChange(GestureState.Open) })
                    }
                }
            }
        })
        // Tap/long-press layer
        Box(modifier = Modifier.fillMaxSize().pointerInput(config, gestureState) {
            if (gestureState != GestureState.Closed) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val touchSlop = viewConfiguration.touchSlop
                val lpTimeout = viewConfiguration.longPressTimeoutMillis
                val lpResult = withTimeoutOrNull(lpTimeout) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                        if (!change.pressed || change.isConsumed) return@withTimeoutOrNull false
                        if ((change.position - down.position).getDistance() > touchSlop) return@withTimeoutOrNull false
                    }
                    false
                }
                if (lpResult == null) { onSettingsToggle(); return@awaitEachGesture }
                val bottomRegionTop = h * (1f - config.bottomRegionFraction)
                if (down.position.y < bottomRegionTop * 0.7f) {
                    val ev = awaitPointerEvent(); val ch = ev.changes.firstOrNull { it.id == down.id }
                    if (ch != null && ch.position.y < down.position.y - 100f) onModeChange(LauncherMode.QuickSettings)
                    return@awaitEachGesture
                }
                if (down.position.y in (bottomRegionTop * 0.7f..h * 0.7f)) {
                    val ev = awaitPointerEvent(); val ch = ev.changes.firstOrNull { it.id == down.id }
                    if (ch != null && ch.position.y < down.position.y - 80f) { onModeChange(LauncherMode.AppDrawer); return@awaitEachGesture }
                }
                val geom = computeStripeGeometry(selectionAnimatable.value, openAmountAnimatable.value, w, h, config)
                val openIdx = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
                if (iconAlphaAnimatable.value > 0.5f && openIdx in geom.stripes.indices && activeApps.isNotEmpty()) {
                    val iconSize = globalIconSize(w, h, config)
                    val slots = if (openIdx < config.stripeCount - 1) computeFolderIconSlots(geom.stripes[openIdx], activeApps.size, iconSize, geom.anchor, config)
                    else computeWhite123Slots(geom.stripes[openIdx], activeApps.size, iconSize, w, h, bottomInsetPx)
                    val hitSlot = slots.firstOrNull { slot ->
                        val dx = down.position.x - slot.center.x; val dy = down.position.y - slot.center.y
                        (dx * dx + dy * dy) <= (slot.iconSize * 0.75f) * (slot.iconSize * 0.75f)
                    }
                    if (hitSlot != null) { val app = activeApps.getOrNull(hitSlot.index); if (app != null) { onAppClick(app); return@awaitEachGesture } }
                }
                val hitIndex = stripeIndexAtPoint(down.position.x, down.position.y, geom)
                if (hitIndex != null) {
                    val curOpen = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
                    if (!(gestureState == GestureState.Open && curOpen == hitIndex)) {
                        val targetSel = hitIndex.toFloat()
                        onReleaseText("tap open"); snapJob?.cancel(); openJob?.cancel(); onGestureStateChange(GestureState.Snapping)
                        if (openAmountAnimatable.value == 0f) {
                            onOpenJobChange(scope.launch { selectionAnimatable.snapTo(targetSel); openAmountAnimatable.animateTo(1f, tween(120, easing = FastOutSlowInEasing)); onGestureStateChange(GestureState.Open) })
                        } else {
                            onSnapJobChange(scope.launch { selectionAnimatable.animateTo(targetSel, tween(config.snapDurationMs, easing = FastOutSlowInEasing)); onGestureStateChange(GestureState.Open) })
                        }
                    }
                } else if (gestureState == GestureState.Open) {
                    onReleaseText("tap close"); snapJob?.cancel(); openJob?.cancel()
                    onGestureStateChange(GestureState.Snapping)
                    onOpenJobChange(scope.launch { openAmountAnimatable.animateTo(0f, tween(config.snapDurationMs, easing = FastOutSlowInEasing)); onGestureStateChange(GestureState.Closed) })
                }
            }
        })
    }
}