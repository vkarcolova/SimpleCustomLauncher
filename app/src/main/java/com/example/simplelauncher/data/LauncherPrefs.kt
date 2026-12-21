package com.example.simplelauncher.data

import android.content.Context
import com.example.simplelauncher.launcher.LauncherSettings
import com.example.simplelauncher.launcher.ThemeMode
import org.json.JSONException
import org.json.JSONObject
import kotlin.apply
import kotlin.collections.remove


private const val PREFS_NAME = "launcher_prefs"

const val KEY_HOME_PACKAGES = "home_packages"
const val KEY_MORE_PACKAGES = "more_packages"

private const val KEY_CUSTOM_NAMES = "custom_names"
private const val KEY_THEME = "theme_mode"
private const val KEY_FONT_SCALE = "font_scale"
private const val KEY_COLUMNS = "columns"
private const val KEY_BG_COLOR = "bg_color"
private const val KEY_BG_OPACITY = "bg_opacity"

private fun prefs(context: Context) =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)


/** Returns null when nothing has been saved yet. */
fun loadPackageList(context: Context, key: String): List<String>? =
    prefs(context).getString(key, null)
        ?.split(",")
        ?.filter { it.isNotBlank() }

fun savePackageList(context: Context, key: String, packages: List<String>) {
    prefs(context).edit().putString(key, packages.joinToString(",")).apply()
}

/** Map: package name -> custom name. Stored as a small JSON string. */
fun loadCustomNames(context: Context): Map<String, String> {
    val json = prefs(context).getString(KEY_CUSTOM_NAMES, null) ?: return emptyMap()
    return try {
        val obj = JSONObject(json)
        obj.keys().asSequence().associateWith { key -> obj.getString(key) }
    } catch (e: JSONException) {
        emptyMap()
    }
}

fun saveCustomNames(context: Context, names: Map<String, String>) {
    val obj = JSONObject()
    names.forEach { (packageName, name) -> obj.put(packageName, name) }
    prefs(context).edit().putString(KEY_CUSTOM_NAMES, obj.toString()).apply()
}

fun loadSettings(context: Context): LauncherSettings {
    val p = prefs(context)
    val d = LauncherSettings()
    return LauncherSettings(
        themeMode = runCatching { ThemeMode.valueOf(p.getString(KEY_THEME, "") ?: "") }
            .getOrDefault(d.themeMode),
        fontScale = p.getFloat(KEY_FONT_SCALE, d.fontScale),
        columns = p.getInt(KEY_COLUMNS, d.columns),
        bgColor = if (p.contains(KEY_BG_COLOR)) p.getInt(KEY_BG_COLOR, 0) else null,
        bgOpacity = p.getFloat(KEY_BG_OPACITY, d.bgOpacity)
    )
}

fun saveSettings(context: Context, s: LauncherSettings) {
    val editor = prefs(context).edit()
    editor.putString(KEY_THEME, s.themeMode.name)
    editor.putFloat(KEY_FONT_SCALE, s.fontScale)
    editor.putInt(KEY_COLUMNS, s.columns)
    editor.putFloat(KEY_BG_OPACITY, s.bgOpacity)
    val color = s.bgColor
    if (color != null) editor.putInt(KEY_BG_COLOR, color) else editor.remove(KEY_BG_COLOR)
    editor.apply()
}
