package com.nue.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var stripeCount by remember { mutableIntStateOf(5) }
    var hapticFeedback by remember { mutableStateOf(true) }
    var showClock by remember { mutableStateOf(true) }
    var qsWifi by remember { mutableStateOf(false) }
    var qsBt by remember { mutableStateOf(false) }
    var qsFlash by remember { mutableStateOf(false) }
    var lockEnabled by remember { mutableStateOf(false) }
    var particleEffect by remember { mutableStateOf(true) }
    var animationSpeed by remember { mutableIntStateOf(5) }

    Scaffold(topBar = {
        TopAppBar(title = { Text(\"Settings\", color = Color.White) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = \"Back\", tint = Color.White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1A1A1A)))
    }, containerColor = Color(0xFF0A0A0A)) { paddingValues ->
        Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(paddingValues).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = \"Appearance\", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            SettingsCard {
                SettingsRow(icon = Icons.Default.Menu, title = \"Stripes\", value = \"\") { stripeCount = if (stripeCount < 7) stripeCount + 1 else 5 }
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsToggle(icon = Icons.Default.Schedule, title = \"Clock\", checked = showClock) { showClock = it }
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsToggle(icon = Icons.Default.BurstMode, title = \"Particles\", checked = particleEffect) { particleEffect = it }
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsRow(icon = Icons.Default.Speed, title = \"Animations\", value = \"\") { animationSpeed = if (animationSpeed < 10) animationSpeed + 1 else 1 }
            }
            Text(text = \"Security\", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            SettingsCard { SettingsToggle(icon = Icons.Default.Lock, title = \"Lock Screen\", checked = lockEnabled) { lockEnabled = it } }
            Text(text = \"Interaction\", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            SettingsCard { SettingsToggle(icon = Icons.Default.Vibration, title = \"Haptic Feedback\", checked = hapticFeedback) { hapticFeedback = it } }
            Text(text = \"Quick Settings\", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            SettingsCard {
                SettingsToggle(icon = Icons.Default.Wifi, title = \"Wi-Fi\", checked = qsWifi) { qsWifi = it }
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsToggle(icon = Icons.Default.Bluetooth, title = \"Bluetooth\", checked = qsBt) { qsBt = it }
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsToggle(icon = Icons.Default.FlashlightOn, title = \"Flashlight\", checked = qsFlash) { qsFlash = it }
            }
            Text(text = \"About\", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            SettingsCard {
                SettingsRow(icon = Icons.Default.Info, title = \"Version\", value = \"2.1.0\")
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsRow(icon = Icons.Default.Code, title = \"Built with\", value = \"Kotlin + Compose\")
                Spacer(modifier = Modifier.height(4.dp)); Divider(color = Color.White.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(4.dp))
                SettingsRow(icon = Icons.Default.Devices, title = \"Platform\", value = \"Android\")
            }
        }
    }
}

@Composable
private fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), color = Color(0xFF1A1A1A), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SettingsRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, onValueChange: () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onValueChange), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.weight(1f))
        Text(text = value, color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
    }
}

@Composable
private fun SettingsToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
