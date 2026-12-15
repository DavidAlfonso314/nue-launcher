package com.nue.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LockScreen(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isUnlocked by remember { mutableStateOf(false) }
    var pattern by remember { mutableStateOf(List(9) { false }) }
    var isDrawing by remember { mutableStateOf(false) }
    var currentPattern by remember { mutableStateOf<List<Int>>() } (emptyList())
    val patternLength = currentPattern.size
    val canUnlock = patternLength >= 4
    val scope = rememberCoroutineScope()

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            delay(300L)
            onUnlock()
        }
    }

    val pulse by animateFloatAsState(
        targetValue = if (isUnlocked) 1f else 0.8f + 0.2f * sin(System.currentTimeMillis() / 1000f * 3f),
        animationSpec = spring(dampingRatio = 0.9f),
        label = "pulse",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (isUnlocked) return@detectTapGestures
                    // Unlock on tap anywhere if pattern is long enough
                    if (patternLength >= 4) {
                        isUnlocked = true
                    }
                }
            },
    ) {
        // Animated background particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0..50) {
                val x = (size.width * (i % 10) / 10f) + sin(System.currentTimeMillis() / 2000f + i) * 20f
                val y = (size.height * (i / 10) / 10f) + cos(System.currentTimeMillis() / 1500f + i) * 30f
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f + 0.05f * sin(System.currentTimeMillis() / 1000f + i)),
                    radius = 1f + Math.random() * 2f,
                    center = Offset(x, y),
                )
            }
        }

        // Content
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(80.dp))

            // Time
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatLockTime(),
                    color = Color.White,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Light,
                )
                Text(
                    text = formatLockDate(),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 16.sp,
                )
            }

            // Pattern unlock dots
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Lock icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (canUnlock) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (canUnlock) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Text(
                    text = if (canUnlock) "Swipe up to unlock" else "Draw pattern with 4+ dots",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                )

                // Pattern dots grid
                PatternGrid(pattern = pattern, currentPattern = currentPattern, onPointClick = { idx ->
                    if (!isUnlocked) {
                        if (!currentPattern.contains(idx)) {
                            currentPattern = currentPattern + idx
                        }
                    }
                })
            }

            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}

@Composable
private fun PatternGrid(pattern: List<Boolean>, currentPattern: List<Int>, onPointClick: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(3) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(3) { col ->
                    val idx = row * 3 + col
                    val isActive = currentPattern.contains(idx)
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(
                                if (isActive) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.2f),
                                CircleShape,
                            )
                            .pointerInput(Unit) {
                                detectTapGestures { onPointClick(idx) }
                            },
                    )
                }
            }
        }
    }
}

private fun formatLockTime(): String {
    val sdf = SimpleDateFormat("h:mm", Locale.getDefault())
    return sdf.format(Calendar.getInstance().time)
}

private fun formatLockDate(): String {
    val sdf = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    return sdf.format(Calendar.getInstance().time)
}
