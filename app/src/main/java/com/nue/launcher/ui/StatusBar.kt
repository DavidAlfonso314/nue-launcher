package com.nue.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatusBar(modifier: Modifier = Modifier) {
    var currentTime by remember { mutableStateOf(formatTime(Calendar.getInstance())) }
    var currentSecond by remember { mutableStateOf(Calendar.getInstance().get(Calendar.SECOND)) }
    var batteryLevel by remember { mutableIntStateOf(87) }
    var weatherTemp by remember { mutableStateOf(72) }
    var weatherIcon by remember { mutableStateOf("☀️") }
    var notificationCount by remember { mutableIntStateOf(3) }
    var isNight by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            currentTime = formatTime(cal)
            currentSecond = cal.get(Calendar.SECOND)
            isNight = cal.get(Calendar.HOUR_OF_DAY) < 6 || cal.get(Calendar.HOUR_OF_DAY) >= 20
            weatherTemp = if (isNight) 65 else 72
            weatherIcon = if (isNight) "🌙" else "☀️"
            delay(1000L)
        }
    }

    val accentColor by animateColorAsState(
        targetValue = if (isNight) Color(0xFF7C4DFF) else Color(0xFFFFB74D),
        animationSpec = tween(500),
        label = "accent",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(Color(0x44000000))
            .statusBarBackgroundGradient(isNight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left side - clock with date
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = currentTime,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Right side - system icons
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (notificationCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(accentColor, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = notificationCount.toString(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                // WiFi icon
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "WiFi",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(13.dp),
                )
                // Battery
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "$batteryLevel%",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                    )
                    Icon(
                        imageVector = Icons.Default.BatteryFull,
                        contentDescription = "Battery",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.statusBarBackgroundGradient(isNight: Boolean): Modifier {
    return background(
        brush = Brush.horizontalGradient(
            colors = if (isNight) {
                listOf(Color(0xFF1A0033).copy(alpha = 0.8f), Color.Transparent)
            } else {
                listOf(Color(0xFFFF6F00).copy(alpha = 0.3f), Color.Transparent)
            }
        )
    )
}

private fun formatTime(calendar: Calendar): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(calendar.time)
}