package com.example.simplelauncher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// ---------- Config ----------
// Package names differ between phones. Run the app and check Logcat
// (filter: LauncherApps) to see the real package names on a phone.
// Apps that are not installed are simply skipped.

const val MAX_HOME_APPS = 6

/** How long the settings button has to be held (milliseconds). */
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

/** Google Play stays only in "Všetky appky". */
val morePackages = listOf(
    "com.android.chrome",
    "com.google.android.gm",
    "com.google.android.apps.photos",
    "com.google.android.calendar"
)

enum class Screen { HOME, MORE, ALL, GUIDES, SETTINGS, PICK_HOME, PICK_MORE, RENAME }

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var settings by remember { mutableStateOf(loadSettings(context)) }
            val updateSettings = { new: LauncherSettings ->
                settings = new
                saveSettings(context, new)
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            MaterialTheme(colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()) {
                // Bigger text: multiply the font scale of the phone
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, density.fontScale * settings.fontScale)
                ) {
                    // Transparent surface: the system wallpaper shows through (see themes.xml)
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        val tint = (settings.bgColor?.let { Color(it) } ?: MaterialTheme.colorScheme.background)
                            .copy(alpha = settings.bgOpacity)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tint)
                                .systemBarsPadding()
                        ) {
                            LauncherContent(settings = settings, onSettingsChange = updateSettings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LauncherContent(settings: LauncherSettings, onSettingsChange: (LauncherSettings) -> Unit) {
    val context = LocalContext.current

    // Original apps from the phone (original names)
    val allApps = remember { loadInstalledApps(context) }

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
            Screen.PICK_HOME, Screen.PICK_MORE, Screen.RENAME -> Screen.SETTINGS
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
            onSettingsHold = { screen = Screen.SETTINGS }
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
            onBack = { screen = Screen.HOME }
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

// ---------- Saved settings (SharedPreferences) ----------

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

fun withCustomNames(apps: List<AppItem>, names: Map<String, String>): List<AppItem> =
    apps.map { app ->
        val custom = names[app.packageName]
        if (custom != null) app.copy(name = custom) else app
    }

// ---------- Installed apps & actions ----------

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

/** Keeps the order of [packages]; skips apps that are not installed. */
fun pickApps(all: List<AppItem>, packages: List<String>): List<AppItem> =
    packages.mapNotNull { pkg -> all.firstOrNull { it.packageName == pkg } }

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
    safeStart(context, Intent(android.provider.Settings.ACTION_SETTINGS))
}

fun safeStart(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w("LauncherApps", "No activity found for $intent")
    }
}

// ---------- Clock ----------

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val dateFormatter =
    DateTimeFormatter.ofPattern("EEEE d. MMMM", Locale.forLanguageTag("sk-SK"))

@Composable
fun rememberCurrentTime(): State<LocalDateTime> =
    produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000)
        }
    }

@Composable
fun ClockHeader(onClick: () -> Unit) {
    val now by rememberCurrentTime()
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(now.format(timeFormatter), fontSize = 56.sp, fontWeight = FontWeight.Medium)
        Text(now.format(dateFormatter), fontSize = 18.sp)
    }
}

// ---------- Main screens ----------

@Composable
fun HomeScreen(
    apps: List<AppItem>,
    columns: Int,
    onAppClick: (AppItem) -> Unit,
    onMoreClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onGuidesClick: () -> Unit,
    onClockClick: () -> Unit,
    onSettingsTap: () -> Unit,
    onSettingsHold: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clock in the middle, settings button in the top right corner
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                ClockHeader(onClick = onClockClick)
            }
            HoldButton(
                onTap = onSettingsTap,
                onHold = onSettingsHold,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Nastavenia")
            }
        }
        Spacer(Modifier.height(16.dp))

        // Tiles + "Ďalšie appky" scroll together, so large fonts never push things off screen
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            apps.chunked(columns).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        AppTile(
                            app = app,
                            onClick = { onAppClick(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowApps.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onMoreClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Ďalšie appky", fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BottomButton("Telefón", onPhoneClick, Modifier.weight(1f))
            BottomButton("Správy", onMessagesClick, Modifier.weight(1f))
            BottomButton("Návody", onGuidesClick, Modifier.weight(1f))
        }
    }
}

/**
 * Button that does nothing on a short tap (only [onTap], e.g. a hint)
 * and fires [onHold] after being held for [SETTINGS_HOLD_MS].
 */
@Composable
fun HoldButton(
    onTap: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(48.dp)
            .pointerInput(onHold) {
                detectTapGestures(
                    onPress = {
                        val job = scope.launch {
                            delay(SETTINGS_HOLD_MS)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onHold()
                        }
                        tryAwaitRelease()
                        job.cancel()
                    },
                    onTap = { onTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun BottomButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
fun MoreAppsScreen(
    apps: List<AppItem>,
    columns: Int,
    onAppClick: (AppItem) -> Unit,
    onAllAppsClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Ďalšie appky", onBack)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(apps) { app -> AppTile(app = app, onClick = { onAppClick(app) }) }
            // Last item spans the whole row: the button to the full list
            item(span = { GridItemSpan(maxLineSpan) }) {
                Button(
                    onClick = onAllAppsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("Všetky appky", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun AllAppsScreen(apps: List<AppItem>, onAppClick: (AppItem) -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Všetky appky", onBack)
        Spacer(Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(apps) { app -> AppRow(app = app, onClick = { onAppClick(app) }) }
        }
    }
}

@Composable
fun GuidesScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Návody", onBack)
        Spacer(Modifier.height(24.dp))
        Text("Návody pridáme čoskoro.", fontSize = 18.sp)
    }
}

// ---------- Settings screens ----------

private data class SwatchOption(val label: String, val color: Int)

private val colorSwatches = listOf(
    SwatchOption("Biela", 0xFFFFFFFF.toInt()),
    SwatchOption("Čierna", 0xFF000000.toInt()),
    SwatchOption("Modrá", 0xFFBBDEFB.toInt()),
    SwatchOption("Zelená", 0xFFC8E6C9.toInt()),
    SwatchOption("Žltá", 0xFFFFF9C4.toInt()),
    SwatchOption("Tmavomodrá", 0xFF0D1B2A.toInt())
)

private val fontOptions = listOf(
    "Normálne" to 1.0f,
    "Veľké" to 1.25f,
    "Veľmi veľké" to 1.5f
)

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onSettingsChange: (LauncherSettings) -> Unit,
    onPickHomeApps: () -> Unit,
    onPickMoreApps: () -> Unit,
    onRenameApps: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader("Nastavenia", onBack)

        SectionTitle("Appky")
        SettingsLink("Appky na domovskej obrazovke", onPickHomeApps)
        Spacer(Modifier.height(8.dp))
        SettingsLink("Ďalšie appky", onPickMoreApps)
        Spacer(Modifier.height(8.dp))
        SettingsLink("Názvy appiek", onRenameApps)

        SectionTitle("Režim")
        OptionRow("Podľa telefónu", settings.themeMode == ThemeMode.SYSTEM) {
            onSettingsChange(settings.copy(themeMode = ThemeMode.SYSTEM))
        }
        OptionRow("Svetlý", settings.themeMode == ThemeMode.LIGHT) {
            onSettingsChange(settings.copy(themeMode = ThemeMode.LIGHT))
        }
        OptionRow("Tmavý", settings.themeMode == ThemeMode.DARK) {
            onSettingsChange(settings.copy(themeMode = ThemeMode.DARK))
        }

        SectionTitle("Veľkosť písma")
        fontOptions.forEach { (label, scale) ->
            OptionRow(label, settings.fontScale == scale) {
                onSettingsChange(settings.copy(fontScale = scale))
            }
        }

        SectionTitle("Ikony")
        OptionRow("Dva stĺpce (väčšie)", settings.columns == 2) {
            onSettingsChange(settings.copy(columns = 2))
        }
        OptionRow("Tri stĺpce", settings.columns == 3) {
            onSettingsChange(settings.copy(columns = 3))
        }

        SectionTitle("Pozadie")
        Text("Farba", fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        // "Auto" + color swatches, 4 per row
        val swatchItems: List<SwatchOption?> = listOf(null) + colorSwatches
        swatchItems.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { option ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        ColorSwatch(
                            label = option?.label ?: "Auto",
                            color = option?.let { Color(it.color) },
                            selected = settings.bgColor == option?.color,
                            onClick = { onSettingsChange(settings.copy(bgColor = option?.color)) }
                        )
                    }
                }
                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Krytie pozadia: ${(settings.bgOpacity * 100).roundToInt()} %", fontSize = 16.sp)
        Text("0 % = vidno len tapetu telefónu, 100 % = plná farba", fontSize = 12.sp)
        Slider(
            value = settings.bgOpacity,
            onValueChange = { onSettingsChange(settings.copy(bgOpacity = it)) },
            valueRange = 0f..1f
        )

        SectionTitle("Systém")
        SettingsLink("Systémové nastavenia telefónu", onOpenSystemSettings)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SectionTitle(text: String) {
    Spacer(Modifier.height(20.dp))
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
fun SettingsLink(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(label, fontSize = 16.sp)
    }
}

@Composable
fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 18.sp)
    }
}

/** [color] == null means "Auto" (the color of the current light/dark mode). */
@Composable
fun ColorSwatch(label: String, color: Color?, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color ?: MaterialTheme.colorScheme.background)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        )
        Text(label, fontSize = 12.sp, maxLines = 1)
    }
}

/** Pick apps with checkboxes. [maxApps] == null means no limit. Order of picking = order shown. */
@Composable
fun PickAppsScreen(
    title: String,
    allApps: List<AppItem>,
    initiallySelected: List<String>,
    maxApps: Int?,
    onSave: (List<String>) -> Unit,
    onCancel: () -> Unit
) {
    var selected by remember { mutableStateOf(initiallySelected) }
    val limit = maxApps ?: Int.MAX_VALUE

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader(title, onCancel)
        Spacer(Modifier.height(8.dp))
        Text(
            if (maxApps != null) "Vybrané: ${selected.size} / $maxApps" else "Vybrané: ${selected.size}",
            fontSize = 18.sp
        )
        if (selected.size >= limit) {
            Text("Je vybraných maximum. Najprv jednu appku odznač.", fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(allApps) { app ->
                val isSelected = app.packageName in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = when {
                                isSelected -> selected - app.packageName
                                selected.size < limit -> selected + app.packageName
                                else -> selected
                            }
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isSelected, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    if (app.icon != null) {
                        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(app.name, fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onSave(selected) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Uložiť", fontSize = 18.sp)
        }
    }
}

/** List of all apps; tap one to rename it. [allApps] must have the ORIGINAL names. */
@Composable
fun RenameAppsScreen(
    allApps: List<AppItem>,
    customNames: Map<String, String>,
    onAppClick: (AppItem) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Názvy appiek", onBack)
        Text("Ťuknutím na appku zmeníš jej názov.", fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(allApps) { app ->
                val custom = customNames[app.packageName]
                // The dialog should start with the name that is shown now
                val shownApp = if (custom != null) app.copy(name = custom) else app
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAppClick(shownApp) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (app.icon != null) {
                        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(shownApp.name, fontSize = 18.sp)
                        if (custom != null) {
                            Text("Pôvodne: ${app.name}", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RenameAppDialog(app: AppItem, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(app.packageName) { mutableStateOf(app.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Premenovať appku") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text("Prázdne pole vráti pôvodný názov.", fontSize = 14.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }) { Text("Uložiť") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Zrušiť") }
        }
    )
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack) { Text("← Späť", fontSize = 18.sp) }
        Spacer(Modifier.width(8.dp))
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------- Reusable pieces ----------

@Composable
fun AppTile(app: AppItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = app.name,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AppRow(app: AppItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (app.icon != null) {
            Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(app.name, fontSize = 18.sp)
    }
}

// ---------- Previews (fake data) ----------

private val previewApps = listOf(
    AppItem("Foto", "a"), AppItem("Galéria", "b"), AppItem("WhatsApp", "c"),
    AppItem("Mapy", "d"), AppItem("Budík", "e"), AppItem("YouTube", "f")
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    MaterialTheme {
        HomeScreen(
            apps = previewApps,
            columns = 3,
            onAppClick = {},
            onMoreClick = {},
            onPhoneClick = {},
            onMessagesClick = {},
            onGuidesClick = {},
            onClockClick = {},
            onSettingsTap = {},
            onSettingsHold = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    MaterialTheme {
        SettingsScreen(
            settings = LauncherSettings(),
            onSettingsChange = {},
            onPickHomeApps = {},
            onPickMoreApps = {},
            onRenameApps = {},
            onOpenSystemSettings = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PickAppsScreenPreview() {
    MaterialTheme {
        PickAppsScreen(
            title = "Appky na domovskej",
            allApps = previewApps,
            initiallySelected = listOf("a", "b"),
            maxApps = MAX_HOME_APPS,
            onSave = {},
            onCancel = {}
        )
    }
}