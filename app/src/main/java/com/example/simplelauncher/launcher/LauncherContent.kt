package com.example.simplelauncher.launcher

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.simplelauncher.actions.launchApp
import com.example.simplelauncher.actions.openClock
import com.example.simplelauncher.actions.openDialer
import com.example.simplelauncher.actions.openMessages
import com.example.simplelauncher.actions.openSystemSettings
import com.example.simplelauncher.data.KEY_HOME_PACKAGES
import com.example.simplelauncher.data.KEY_MORE_PACKAGES
import com.example.simplelauncher.data.loadAllInstalledApps
import com.example.simplelauncher.data.loadCustomNames
import com.example.simplelauncher.data.loadInstalledApps
import com.example.simplelauncher.data.loadPackageList
import com.example.simplelauncher.data.pickApps
import com.example.simplelauncher.data.saveCustomNames
import com.example.simplelauncher.data.savePackageList




@Composable
fun LauncherContent(settings: LauncherSettings, onSettingsChange: (LauncherSettings) -> Unit) {
    val context = LocalContext.current

    // Original apps from the phone (original names)
    val allApps = remember { loadInstalledApps(context) }
    val allInstalledApps = remember { loadAllInstalledApps(context) }
    // Saved choices
    var homePackageList by remember {
        mutableStateOf(loadPackageList(context, KEY_HOME_PACKAGES) ?: homePackages)
    }
    var morePackageList by remember {
        mutableStateOf(loadPackageList(context, KEY_MORE_PACKAGES) ?: morePackages)
    }
    var customNames by remember { mutableStateOf(loadCustomNames(context)) }

    // What is shown to the user (with custom names applied)
    val homeApps = remember(allApps, homePackageList, customNames) {
        withCustomNames(pickApps(allApps, homePackageList), customNames)
    }
    val moreApps = remember(allApps, morePackageList, customNames) {
        withCustomNames(pickApps(allApps, morePackageList), customNames)
    }
    val shownAllApps = remember(allApps, customNames) {
        withCustomNames(allApps, customNames)
    }

    var screen by remember { mutableStateOf(Screen.HOME) }
    var appToRename by remember { mutableStateOf<AppItem?>(null) }

    // Prints package names to Logcat (handy for default lists above)
    LaunchedEffect(Unit) {
        allApps.forEach { Log.d("LauncherApps", "${it.name} -> ${it.packageName}") }
    }

    // Back goes one level up; on the home screen it does nothing (we are the launcher)
    BackHandler(enabled = screen != Screen.HOME) {
        screen = when (screen) {
            Screen.ALL -> Screen.MORE
            Screen.PICK_HOME, Screen.PICK_MORE, Screen.RENAME, Screen.BLOCK_APPS -> Screen.SETTINGS
            else -> Screen.HOME
        }
    }

    val openApp = { app: AppItem -> launchApp(context, app.packageName) }

    when (screen) {
        Screen.HOME -> HomeScreen(
            apps = homeApps,
            columns = settings.columns,
            onAppClick = openApp,
            onMoreClick = { screen = Screen.MORE },
            onPhoneClick = { openDialer(context) },
            onMessagesClick = { openMessages(context) },
            onGuidesClick = { screen = Screen.GUIDES },
            onClockClick = { openClock(context) },
            onSettingsTap = {
                Toast.makeText(context, "Pre nastavenia podržte dlhšie", Toast.LENGTH_SHORT).show()
            },
            onSettingsHold = { screen = Screen.SETTINGS },

        )
        Screen.MORE -> MoreAppsScreen(
            apps = moreApps,
            columns = settings.columns,
            onAppClick = openApp,
            onAllAppsClick = { screen = Screen.ALL },
            onBack = { screen = Screen.HOME }
        )
        Screen.ALL -> AllAppsScreen(
            apps = shownAllApps,
            onAppClick = openApp,
            onBack = { screen = Screen.MORE }
        )
        Screen.GUIDES -> GuidesScreen(onBack = { screen = Screen.HOME })
        Screen.SETTINGS -> SettingsScreen(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onPickHomeApps = { screen = Screen.PICK_HOME },
            onPickMoreApps = { screen = Screen.PICK_MORE },
            onRenameApps = { screen = Screen.RENAME },
            onOpenSystemSettings = { openSystemSettings(context) },
            onBack = { screen = Screen.HOME },
            onBlockApps = { screen = Screen.BLOCK_APPS },

            )
        Screen.PICK_HOME -> PickAppsScreen(
            title = "Appky na domovskej",
            allApps = allApps,
            initiallySelected = homeApps.map { it.packageName },
            maxApps = MAX_HOME_APPS,
            onSave = { selected ->
                savePackageList(context, KEY_HOME_PACKAGES, selected)
                homePackageList = selected
                screen = Screen.SETTINGS
            },
            onCancel = { screen = Screen.SETTINGS }
        )
        Screen.PICK_MORE -> PickAppsScreen(
            title = "Ďalšie appky",
            allApps = allApps,
            initiallySelected = moreApps.map { it.packageName },
            maxApps = null,
            onSave = { selected ->
                savePackageList(context, KEY_MORE_PACKAGES, selected)
                morePackageList = selected
                screen = Screen.SETTINGS
            },
            onCancel = { screen = Screen.SETTINGS }
        )
        Screen.RENAME -> RenameAppsScreen(
            allApps = allApps,
            customNames = customNames,
            onAppClick = { app -> appToRename = app },
            onBack = { screen = Screen.SETTINGS }
        )
        Screen.BLOCK_APPS -> BlockAppsScreen(
            allApps = allInstalledApps,
            onBack = { screen = Screen.SETTINGS }
        )
    }

    appToRename?.let { app ->
        RenameAppDialog(
            app = app,
            onSave = { newName ->
                val updated = if (newName.isBlank()) {
                    customNames - app.packageName // empty = back to original name
                } else {
                    customNames + (app.packageName to newName)
                }
                saveCustomNames(context, updated)
                customNames = updated
                appToRename = null
            },
            onDismiss = { appToRename = null }
        )
    }
}


fun withCustomNames(apps: List<AppItem>, names: Map<String, String>): List<AppItem> =
    apps.map { app ->
        val custom = names[app.packageName]
        if (custom != null) app.copy(name = custom) else app
    }
