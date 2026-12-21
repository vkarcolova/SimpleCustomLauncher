package com.example.simplelauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.simplelauncher.launcher.AppItem

@Suppress("DEPRECATION")
fun loadInstalledApps(context: Context): List<AppItem> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != context.packageName } // hide our own launcher
        .map { info ->
            AppItem(
                name = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName,
                icon = info.loadIcon(pm).toBitmap(144, 144).asImageBitmap()
            )
        }
        .sortedBy { it.name.lowercase() }
}

fun loadAllInstalledApps(context: Context): List<AppItem> {
    val pm = context.packageManager
    return pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { it.packageName != context.packageName }
        .map { info ->
            AppItem(
                name = info.loadLabel(pm).toString(),
                packageName = info.packageName,
                icon = info.loadIcon(pm).toBitmap(144, 144).asImageBitmap()
            )
        }
        .sortedBy { it.name.lowercase() }
}

/** Keeps the order of [packages]; skips apps that are not installed. */
fun pickApps(all: List<AppItem>, packages: List<String>): List<AppItem> =
    packages.mapNotNull { pkg -> all.firstOrNull { it.packageName == pkg } }
