package com.example.simplelauncher.actions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Log

    fun launchApp(context: Context, packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) safeStart(context, intent)
    }

    fun openDialer(context: Context) {
        safeStart(context, Intent(Intent.ACTION_DIAL))
    }

    fun openMessages(context: Context) {
        val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)
        safeStart(context, intent)
    }

    /** Opens the clock app of the phone (alarm list). Works on any phone. */
    fun openClock(context: Context) {
        safeStart(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    fun openSystemSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun safeStart(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w("LauncherApps", "No activity found for $intent")
        }
    }


