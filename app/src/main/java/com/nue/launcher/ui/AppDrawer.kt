package com.nue.launcher.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nue.launcher.data.AppCategory
import com.nue.launcher.data.AppInfo
import androidx.compose.foundation.Image as ComposeImage

@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    iconBitmaps: Map<String, ImageBitmap>,
    onAppClick: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val categories = remember(apps) { AppCategory.values().toList() }
    val categoryTabs = listOf(AppCategory? to "All") + categories.map { it to it.name }

    val filteredApps = remember(apps, searchQuery, selectedCategory) {
        var result = if (searchQuery.isBlank()) apps else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
        if (selectedCategory != null) result = result.filter { it.category == selectedCategory }
        result
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(200)) + expandVertically(
            animationSpec = tween(250),
            expandFrom = Alignment.Bottom,
        ),
        exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(
            animationSpec = tween(200),
            shrinkTowards = Alignment.Bottom,
        ),
    ) {
        Box(modifier = modifier.fillMaxSize().background(Color(0xDD000000))) {
            Column {
                // Search bar
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.1f), shape = RoundedCornerShape(24.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(value = searchQuery, onValueChange = { searchQuery = it }, textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.weight(1f))
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Category tabs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val tabLabels = listOf("All" to null) + categories.map { it to it }
                    tabLabels.forEach { (label, cat) ->
                        val isActive = (cat == null && selectedCategory == null) || selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .background(
                                    if (isActive) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                                    RoundedCornerShape(16.dp),
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }

                // App list
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (filteredApps.isEmpty()) {
                        item { Text(text = "No apps found", color = Color.White.copy(alpha = 0.5f), fontSize = 16.sp, modifier = Modifier.padding(16.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                    } else {
                        itemsIndexed(filteredApps, key = { _, app -> "/" }) { _, app ->
                            AppDrawerItem(app = app, iconBitmap = iconBitmaps[app.packageName], onClick = { onAppClick(app) })
                        }
                    }
                }

                // Dismiss tap area
                Box(modifier = Modifier.fillMaxWidth().weight(1f).clickable { onDismiss() })
            }

            // Close button
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(40.dp)) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White.copy(alpha = 0.15f)) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun AppDrawerItem(app: AppInfo, iconBitmap: ImageBitmap?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconBitmap != null) {
            ComposeImage(bitmap = iconBitmap, contentDescription = null, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(text = app.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(text = app.category.name, color = Color.White.copy(alpha = 0.3f), fontSize = 10.sp)
        }
    }
}
