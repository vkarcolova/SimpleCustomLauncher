package com.example.simplelauncher.launcher

import androidx.compose.ui.graphics.ImageBitmap

const val MAX_HOME_APPS = 6
const val SETTINGS_HOLD_MS = 1500L

/** Defaults, used until the user picks their own in the settings. */
val homePackages = listOf(
    "com.sec.android.app.camera",
    "com.sec.android.gallery3d",
    "com.whatsapp",
    "com.google.android.apps.maps",
    "com.sec.android.app.clockpackage",
    "com.google.android.youtube"
)
val morePackages = listOf(
    "com.android.chrome",
    "com.google.android.gm",
    "com.google.android.apps.photos",
    "com.google.android.calendar"
)

enum class Screen { HOME, MORE, ALL, GUIDES, SETTINGS, PICK_HOME, PICK_MORE, RENAME, BLOCK_APPS }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1.0f,
    val columns: Int = 3,
    val bgColor: Int? = null,   // null = automatic (follows light/dark mode)
    val bgOpacity: Float = 0.8f // 0 = only the wallpaper, 1 = solid color
)

data class AppItem(
    val name: String,
    val packageName: String,
    val icon: ImageBitmap? = null
)