package com.nue.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

data class NotificationItem(
    val id: String,
    val app: String,
    val title: String,
    val message: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val time: String,
    val accent: Color,
)

@Composable
fun NotificationPanel(
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val notifications = remember {
        listOf(
            NotificationItem("1", "Messages", "Sarah", "Hey! Are you coming to the party tonight? 🎉", Icons.Default.Message, "2m", Color(0xFF4CAF50)),
            NotificationItem("2", "Gmail", "Google", "Your security code is 847291. Don't share this code.", Icons.Default.Email, "5m", Color(0xFF2196F3)),
            NotificationItem("3", "WhatsApp", "John", "Check out this photo I took!", Icons.Default.Photo, "12m", Color(0xFF4CAF50)),
            NotificationItem("4", "Calendar", "Meeting", "Design review in 30 minutes", Icons.Default.Event, "28m", Color(0xFF2196F3)),
        )
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(
            animationSpec = tween(200),
            shrinkTowards = Alignment.Top,
        ),
    ) {
        Box(modifier = modifier.fillMaxSize().background(Color(0xCC000000)).clickable { onDismiss() }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Notifications",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${notifications.size} new",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                    )
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        NotificationCard(notif = notif)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(notif: NotificationItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1E1E1E),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = notif.icon,
                contentDescription = null,
                tint = notif.accent,
                modifier = Modifier.size(36.dp).background(notif.accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp)).padding(6.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = notif.app, color = notif.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(text = notif.time, color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)
                }
                Text(text = notif.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
                Text(text = notif.message, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
