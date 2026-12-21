package com.example.simplelauncher.data

import android.content.Context

object BlockSettings {

    private const val PREFS_NAME = "block_settings"
    private const val KEY_BLOCKED = "blocked_packages"

    // Test default, used until the user edits the list in settings
    private val defaultBlocked = setOf("com.google.android.apps.photos")

    fun getBlockedPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_BLOCKED, null) ?: return defaultBlocked
        return saved.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun setBlockedPackages(context: Context, packages: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BLOCKED, packages.joinToString(","))
            .apply()
    }
}