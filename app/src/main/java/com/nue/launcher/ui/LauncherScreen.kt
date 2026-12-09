package com.nue.launcher.ui

import android.util.Log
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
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
import com.nue.launcher.stripes.DefaultFolderAssignments
import com.nue.launcher.stripes.StripeConfig
import com.nue.launcher.stripes.StripeOverlay
import com.nue.launcher.stripes.activeStripeIndexForSelection
import com.nue.launcher.stripes.computeFolderIconSlots
import com.nue.launcher.stripes.computeStripeGeometry
import com.nue.launcher.stripes.computeTrayGridSlots
import com.nue.launcher.stripes.selectionForFingerPosition
import com.nue.launcher.stripes.stripeIndexAtPoint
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
    val selectionAnimatable = remember { Animatable(0f) }
    val openAmountAnimatable = remember { Animatable(0f) }
    val cornerFillAnimatable = remember { Animatable(0f) }
    val iconAlphaAnimatable = remember { Animatable(0f) }
    var gestureState by remember { mutableStateOf(GestureState.Closed) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var lastReleaseText by remember { mutableStateOf("none") }
    var trayScrollPx by remember { mutableStateOf(0f) }

    val appsByPkg = remember(apps) { apps.associateBy { it.packageName } }
    val iconBitmaps = remember(apps) {
        apps.associate { app ->
            app.packageName to app.icon.toBitmap(width = 128, height = 128).asImageBitmap()
        }
    }

    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }
    var openJob by remember { mutableStateOf<Job?>(null) }

    val density = LocalDensity.current
    val minDragSlopPx = with(density) { config.minDragSlopDp.dp.toPx() }
    val swipeUpThresholdPx = with(density) { config.swipeUpThresholdDp.dp.toPx() }

    LaunchedEffect(homePressCount) {
        if (homePressCount > 0) {
            showDebugList = false
            snapJob?.cancel()
            openJob?.cancel()
            selectionAnimatable.snapTo(0f)
            openAmountAnimatable.snapTo(0f)
            cornerFillAnimatable.snapTo(0f)
            gestureState = GestureState.Closed
        }
    }

    val currentActiveIndex = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
    LaunchedEffect(currentActiveIndex) {
        Log.d("NueSel", "active=$currentActiveIndex")
    }

    val isWhiteSettledOpen = gestureState == GestureState.Open &&
        currentActiveIndex == config.stripeCount - 1 &&
        openAmountAnimatable.value >= 1f - 1e-3f
    LaunchedEffect(isWhiteSettledOpen) {
        cornerFillAnimatable.animateTo(
            targetValue = if (isWhiteSettledOpen) 1f else 0f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        )
    }

    val activeApps = remember(apps, appsByPkg, currentActiveIndex, config.stripeCount) {
        if (currentActiveIndex == config.stripeCount - 1) {
            apps
        } else {
            DefaultFolderAssignments[currentActiveIndex].orEmpty().mapNotNull { appsByPkg[it] }
        }
    }

    val shouldShowIcons = gestureState == GestureState.Open &&
        openAmountAnimatable.value >= 1f - 1e-3f &&
        (currentActiveIndex < config.stripeCount - 1 || cornerFillAnimatable.value >= 1f - 1e-3f)
    LaunchedEffect(shouldShowIcons, currentActiveIndex) {
        if (shouldShowIcons) {
            if (currentActiveIndex != config.stripeCount - 1) trayScrollPx = 0f
            iconAlphaAnimatable.animateTo(1f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
        } else {
            iconAlphaAnimatable.snapTo(0f)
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
                    val inBottomRegion = down.position.y >= bottomRegionTop
                    val trayOpen = gestureState == GestureState.Open &&
                        activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount) == config.stripeCount - 1 &&
                        cornerFillAnimatable.value >= 1f - 1e-3f
                    val trayLayoutForDown = if (trayOpen) {
                        val g = computeStripeGeometry(selectionAnimatable.value, openAmountAnimatable.value, cornerFillAnimatable.value, w, h, config)
                        computeTrayGridSlots(g.stripes.last(), activeApps.size, w, h, trayScrollPx)
                    } else null
                    val inTrayBounds = trayLayoutForDown != null &&
                        down.position.x in trayLayoutForDown.boundsLeft..trayLayoutForDown.boundsRight &&
                        down.position.y in trayLayoutForDown.boundsTop..trayLayoutForDown.boundsBottom

                    val samples = mutableListOf(down.uptimeMillis to down.position.y)

                    var started = false
                    var scrollingTray = false
                    var accumulatedDx = 0f
                    var accumulatedDy = 0f
                    var maxDistance = 0f
                    var lastX = down.position.x
                    var lastY = down.position.y
                    var lastTime = down.uptimeMillis
                    val startOpenAmount = openAmountAnimatable.value
                    var dragActiveIndex: Int? = if (startOpenAmount > 0f) {
                        activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
                    } else {
                        null
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastTime = change.uptimeMillis
                        val dist = (change.position - down.position).getDistance()
                        if (dist > maxDistance) maxDistance = dist
                        if (!change.pressed) {
                            lastY = change.position.y
                            samples.add(lastTime to lastY)
                            break
                        }

                        samples.add(lastTime to change.position.y)
                        val delta = change.positionChange()
                        accumulatedDx += delta.x
                        accumulatedDy += delta.y
                        lastX = change.position.x
                        lastY = change.position.y

                        if (!started && !scrollingTray) {
                            if (inTrayBounds && abs(accumulatedDy) >= minDragSlopPx && abs(accumulatedDy) > abs(accumulatedDx)) {
                                scrollingTray = true
                                change.consume()
                                trayScrollPx = (trayScrollPx - delta.y).coerceIn(0f, trayLayoutForDown!!.maxScrollPx)
                            } else if (inBottomRegion && abs(accumulatedDy) >= minDragSlopPx && abs(accumulatedDy) > abs(accumulatedDx)) {
                                started = true
                                snapJob?.cancel()
                                openJob?.cancel()
                                gestureState = GestureState.Dragging
                                change.consume()
                                val target = selectionForFingerPosition(
                                    fingerX = lastX,
                                    fingerY = lastY,
                                    canvasWidth = w,
                                    canvasHeight = h,
                                    config = config,
                                    density = density.density,
                                    currentActiveIndex = dragActiveIndex,
                                )
                                dragActiveIndex = activeStripeIndexForSelection(target, config.stripeCount)
                                if (startOpenAmount == 0f) {
                                    scope.launch { selectionAnimatable.snapTo(target) }
                                    openJob = scope.launch {
                                        openAmountAnimatable.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                durationMillis = 120,
                                                easing = FastOutSlowInEasing,
                                            ),
                                        )
                                    }
                                } else if (scrollingTray) {
                            change.consume()
                            trayScrollPx = (trayScrollPx - delta.y).coerceIn(0f, trayLayoutForDown!!.maxScrollPx)
                        } else {
                                    snapJob = scope.launch {
                                        selectionAnimatable.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(
                                                durationMillis = config.touchJumpDurationMs,
                                                easing = FastOutSlowInEasing,
                                            ),
                                        )
                                    }
                                }
                            }
                        } else if (scrollingTray) {
                            change.consume()
                            trayScrollPx = (trayScrollPx - delta.y).coerceIn(0f, trayLayoutForDown!!.maxScrollPx)
                        } else {
                            change.consume()
                            val target = selectionForFingerPosition(
                                fingerX = lastX,
                                fingerY = lastY,
                                canvasWidth = w,
                                canvasHeight = h,
                                config = config,
                                density = density.density,
                                currentActiveIndex = dragActiveIndex,
                            )
                            dragActiveIndex = activeStripeIndexForSelection(target, config.stripeCount)
                            if (snapJob?.isActive != true) {
                                scope.launch { selectionAnimatable.snapTo(target) }
                            }
                        }
                    }

                    if (started) {
                        val netUpwardPx = down.position.y - lastY
                        val cutoff = lastTime - 100L
                        val refSample = samples.lastOrNull { it.first <= cutoff } ?: samples.first()
                        val recentUpwardVelocity = lastTime > refSample.first && lastY < refSample.second
                        val shouldClose = netUpwardPx > swipeUpThresholdPx && recentUpwardVelocity

                        if (shouldClose) {
                            val netUpDp = (netUpwardPx / density.density).roundToInt()
                            lastReleaseText = "close (net up ${netUpDp}dp)"
                            snapJob?.cancel()
                            openJob?.cancel()
                            gestureState = GestureState.Snapping
                            openJob = scope.launch {
                                openAmountAnimatable.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = config.snapDurationMs,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                                gestureState = GestureState.Closed
                            }
                        } else {
                            val targetSelection = selectionAnimatable.value
                                .roundToInt()
                                .toFloat()
                                .coerceIn(0f, (config.stripeCount - 1).toFloat())
                            val openActive = activeStripeIndexForSelection(targetSelection, config.stripeCount)
                            lastReleaseText = "open $openActive"
                            snapJob?.cancel()
                            gestureState = GestureState.Snapping
                            snapJob = scope.launch {
                                selectionAnimatable.animateTo(
                                    targetValue = targetSelection,
                                    animationSpec = tween(
                                        durationMillis = config.snapDurationMs,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                                gestureState = GestureState.Open
                            }
                        }
                    } else if (
                        !scrollingTray &&
                        maxDistance <= viewConfiguration.touchSlop &&
                        (lastTime - down.uptimeMillis) < viewConfiguration.longPressTimeoutMillis
                    ) {
                        val geometry = computeStripeGeometry(
                            selection = selectionAnimatable.value,
                            openAmount = openAmountAnimatable.value,
                            cornerFill = cornerFillAnimatable.value,
                            canvasWidth = w,
                            canvasHeight = h,
                            config = config,
                        )
                        val openIdx = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
                        if (iconAlphaAnimatable.value > 0.5f && openIdx in geometry.stripes.indices && activeApps.isNotEmpty()) {
                            val slots = if (openIdx < config.stripeCount - 1) {
                                computeFolderIconSlots(geometry.stripes[openIdx], activeApps.size, config)
                            } else {
                                computeTrayGridSlots(geometry.stripes[openIdx], activeApps.size, w, h, trayScrollPx).slots
                            }
                            val hitSlot = slots.firstOrNull { slot ->
                                val dx = down.position.x - slot.center.x
                                val dy = down.position.y - slot.center.y
                                (dx * dx + dy * dy) <= (slot.iconSize * 0.75f) * (slot.iconSize * 0.75f)
                            }
                            if (hitSlot != null) {
                                val app = activeApps.getOrNull(hitSlot.index)
                                if (app != null) {
                                    viewModel.launchApp(app)
                                    return@awaitEachGesture
                                }
                            }
                        }
                        val hitIndex = stripeIndexAtPoint(down.position.x, down.position.y, geometry)
                        if (hitIndex != null) {
                            val currentOpen = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
                            if (!(gestureState == GestureState.Open && currentOpen == hitIndex)) {
                                val targetSelection = hitIndex.toFloat()
                                lastReleaseText = "tap open $hitIndex"
                                snapJob?.cancel()
                                openJob?.cancel()
                                gestureState = GestureState.Snapping
                                if (openAmountAnimatable.value == 0f) {
                                    openJob = scope.launch {
                                        selectionAnimatable.snapTo(targetSelection)
                                        openAmountAnimatable.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                durationMillis = 120,
                                                easing = FastOutSlowInEasing,
                                            ),
                                        )
                                        gestureState = GestureState.Open
                                    }
                                } else {
                                    snapJob = scope.launch {
                                        selectionAnimatable.animateTo(
                                            targetValue = targetSelection,
                                            animationSpec = tween(
                                                durationMillis = config.snapDurationMs,
                                                easing = FastOutSlowInEasing,
                                            ),
                                        )
                                        gestureState = GestureState.Open
                                    }
                                }
                            }
                        } else if (gestureState == GestureState.Open) {
                            lastReleaseText = "tap close"
                            snapJob?.cancel()
                            openJob?.cancel()
                            gestureState = GestureState.Snapping
                            openJob = scope.launch {
                                openAmountAnimatable.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = config.snapDurationMs,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                                gestureState = GestureState.Closed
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
                selection = selectionAnimatable.value,
                openAmount = openAmountAnimatable.value,
                cornerFill = cornerFillAnimatable.value,
                isOpen = gestureState == GestureState.Open,
                config = config,
                activeApps = activeApps,
                iconBitmaps = iconBitmaps,
                iconAlpha = iconAlphaAnimatable.value,
                trayScrollPx = trayScrollPx,
            )

            if (DEBUG_OVERLAY) {
                val selection = selectionAnimatable.value
                val openAmount = openAmountAnimatable.value
                val cornerFill = cornerFillAnimatable.value
                val activeIndex = activeStripeIndexForSelection(selection, config.stripeCount)
                val visibleIcons = if (iconAlphaAnimatable.value > 0f) activeApps.size else 0
                Text(
                    text = String.format(
                        Locale.US,
                        "selection: %.2f\nopenAmount: %.2f\ncornerFill: %.2f\nactive: %d\nstate: %s\nrelease: %s\nicons: %d",
                        selection,
                        openAmount,
                        cornerFill,
                        activeIndex,
                        gestureState.name,
                        lastReleaseText,
                        visibleIcons,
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
