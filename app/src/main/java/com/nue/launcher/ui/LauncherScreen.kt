package com.nue.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nue.launcher.data.AppInfo
import com.nue.launcher.stripes.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val LauncherBackgroundColor = Color(0xFF0A0A0A)

enum class LauncherMode {
    Home, QuickSettings, AppDrawer, Settings,
}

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
    var launcherMode by remember { mutableStateOf(LauncherMode.Home) }
    var settingsOpen by remember { mutableStateOf(false) }
    var gestureState by remember { mutableStateOf(GestureState.Closed) }
    val selectionAnimatable = remember { Animatable(0f) }
    val openAmountAnimatable = remember { Animatable(0f) }
    val iconAlphaAnimatable = remember { Animatable(0f) }
    var gestureState by remember { mutableStateOf(GestureState.Closed) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var lastReleaseText by remember { mutableStateOf("none") }

    val config = remember { StripeConfig() }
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
    val bottomInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()

    LaunchedEffect(homePressCount) {
        if (homePressCount > 0) {
            launcherMode = LauncherMode.Home
            settingsOpen = false
            showDebugList = false
            snapJob?.cancel()
            openJob?.cancel()
            selectionAnimatable.snapTo(0f)
            openAmountAnimatable.snapTo(0f)
            gestureState = GestureState.Closed
        }
    }

    val currentActiveIndex = activeStripeIndexForSelection(selectionAnimatable.value, config.stripeCount)
    LaunchedEffect(currentActiveIndex) {
        Log.d("NueSel", "active=$currentActiveIndex")
    }

    val activeApps = remember(apps, appsByPkg, currentActiveIndex, config.stripeCount) {
        if (currentActiveIndex == config.stripeCount - 1) {
            apps.take(6)
        } else {
            DefaultFolderAssignments[currentActiveIndex].orEmpty().mapNotNull { appsByPkg[it] }
        }
    }

    val shouldShowIcons = gestureState == GestureState.Open &&
        openAmountAnimatable.value >= 1f - 1e-3f
    LaunchedEffect(shouldShowIcons, currentActiveIndex) {
        if (shouldShowIcons) {
            iconAlphaAnimatable.animateTo(1f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
        } else {
            iconAlphaAnimatable.snapTo(0f)
        }
    }

    // Back handler - exit overlays first, then launcher never finishes
    BackHandler(enabled = launcherMode != LauncherMode.Home) { launcherMode = LauncherMode.Home }
    BackHandler(enabled = settingsOpen) { settingsOpen = false }
    // A launcher must never finish itself on Back.
    BackHandler(enabled = true) {}

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LauncherBackgroundColor)
            .onSizeChanged { canvasSize = it },
    ) {
        // Status bar at top
        StatusBar(modifier = Modifier.align(Alignment.TopCenter))
        // Overlay panels
        if (launcherMode == LauncherMode.QuickSettings) {
            QuickSettingsPanel(onDismiss = { launcherMode = LauncherMode.Home })
        }
        if (launcherMode == LauncherMode.AppDrawer) {
            AppDrawer(
                apps = apps, iconBitmaps = iconBitmaps,
                onAppClick = { app -> launcherMode = LauncherMode.Home; viewModel.launchApp(app) },
                onDismiss = { launcherMode = LauncherMode.Home },
            )
        }
        if (settingsOpen) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xCC000000)).clickable { settingsOpen = false },
            ) {
                Surface(
                    modifier = Modifier.align(Alignment.Center).fillMaxSize().padding(32.dp),
                    color = Color(0xFF1A1A1A), shape = RoundedCornerShape(24.dp),
                ) { SettingsScreen(onBack = { settingsOpen = false }) }
            }
        }
        StripeOverlay(
            selection = selectionAnimatable.value, openAmount = openAmountAnimatable.value,
            isOpen = gestureState == GestureState.Open, config = config,
            activeApps = activeApps, iconBitmaps = iconBitmaps,
            iconAlpha = iconAlphaAnimatable.value, bottomInsetPx = bottomInsetPx,
        )
        GestureLayer(
            config = config, density = density,
            selectionAnimatable = selectionAnimatable, openAmountAnimatable = openAmountAnimatable,
            iconAlphaAnimatable = iconAlphaAnimatable, gestureState = gestureState,
            onGestureStateChange = { gestureState = it },
            onModeChange = { launcherMode = it },
            onSettingsToggle = { settingsOpen = !settingsOpen },
            onAppClick = { viewModel.launchApp(it) },
            activeApps = activeApps, iconBitmaps = iconBitmaps,
            apps = apps, canvasSize = canvasSize, bottomInsetPx = bottomInsetPx,
            snapJob = snapJob, onSnapJobChange = { snapJob = it },
            openJob = openJob, onOpenJobChange = { openJob = it },
            onReleaseText = { lastReleaseText = it },
        )
    }
}
