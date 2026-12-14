package com.nue.launcher.data

import androidx.compose.ui.graphics.Color

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: android.graphics.drawable.Drawable,
    val category: AppCategory = AppCategory.OTHER,
)

enum class AppCategory {
    COMMUNICATION, SOCIAL, PRODUCTIVITY, MEDIA, UTILITY, GAMES, OTHER
}

data class LauncherSettings(
    val stripeCount: Int = 5,
    val diagonalAngleDegrees: Float = 32f,
    val hapticFeedback: Boolean = true,
    val showClock: Boolean = true,
    val gestureSensitivity: Float = 0.5f, // 0.0 to 1.0
    val quickSettingsWifi: Boolean = false,
    val quickSettingsBluetooth: Boolean = false,
    val quickSettingsFlashlight: Boolean = false,
    val quickSettingsDnd: Boolean = false,
    val quickSettingsAutoRotate: Boolean = false,
    val quickSettingsNfc: Boolean = false,
    val quickSettingsLocation: Boolean = false,
    val darkMode: Boolean = true,
    val activeStripeLabels: List<String> = listOf(
        "Communication",
        "Social",
        "Productivity",
        "Media",
        "Favorites"
    ),
)
