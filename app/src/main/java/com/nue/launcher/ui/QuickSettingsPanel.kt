package com.nue.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class QsToggle(
    val id: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    var enabled: Boolean,
    val activeColor: Color = Color(0xFFE53935),
)

@Composable
fun QuickSettingsPanel(
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
) {
    var wifi by remember { mutableStateOf(false) }
    var bluetooth by remember { mutableStateOf(false) }
    var flashlight by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(false) }
    var nfc by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf(false) }
    var darkMode by remember { mutableStateOf(true) }

    val toggles = listOf(
        QsToggle("wifi", "Wi-Fi", Icons.Default.Wifi, wifi) { wifi = it },
        QsToggle("bluetooth", "Bluetooth", Icons.Default.Bluetooth, bluetooth) { bluetooth = it },
        QsToggle("flashlight", "Flashlight", Icons.Default.FlashlightOn, flashlight) { flashlight = it },
        QsToggle("dnd", "Do Not Disturb", Icons.Default.DoNotDisturb, dnd) { dnd = it },
        QsToggle("autoRotate", "Auto Rotate", Icons.Default.AutoFixHigh, autoRotate) { autoRotate = it },
        QsToggle("nfc", "NFC", Icons.Default.Nfc, nfc) { nfc = it },
        QsToggle("location", "Location", Icons.Default.LocationOn, location) { location = it },
        QsToggle("darkMode", "Dark Mode", Icons.Default.DarkMode, darkMode) { darkMode = it },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable { onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Quick Settings",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[0], onClick = { toggles[0].enabled = !toggles[0].enabled }, isActive = toggles[0].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[1], onClick = { toggles[1].enabled = !toggles[1].enabled }, isActive = toggles[1].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[2], onClick = { toggles[2].enabled = !toggles[2].enabled }, isActive = toggles[2].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[3], onClick = { toggles[3].enabled = !toggles[3].enabled }, isActive = toggles[3].enabled)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[4], onClick = { toggles[4].enabled = !toggles[4].enabled }, isActive = toggles[4].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[5], onClick = { toggles[5].enabled = !toggles[5].enabled }, isActive = toggles[5].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[6], onClick = { toggles[6].enabled = !toggles[6].enabled }, isActive = toggles[6].enabled)
                QsToggleItem(modifier = Modifier.weight(1f), toggle = toggles[7], onClick = { toggles[7].enabled = !toggles[7].enabled }, isActive = toggles[7].enabled)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Brightness", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun QsToggleItem(
    modifier: Modifier = Modifier,
    toggle: QsToggle,
    onClick: () -> Unit,
    isActive: Boolean,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isActive) toggle.activeColor.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(200),
        label = "bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isActive) toggle.activeColor else Color.White.copy(alpha = 0.6f),
        animationSpec = tween(200),
        label = "icon",
    )
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .background(color = backgroundColor, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = toggle.icon, contentDescription = toggle.label, tint = iconTint, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = toggle.label, color = iconTint, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
