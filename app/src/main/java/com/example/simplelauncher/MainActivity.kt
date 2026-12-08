package com.example.simplelauncher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Config ----------
// Package names differ between phones. Run the app and check Logcat
// (filter: LauncherApps) to see the real package names on a phone.
// Apps that are not installed are simply skipped.

const val MAX_HOME_APPS = 6

/** Default home apps, used until the user picks their own in the app. */
val homePackages = listOf(
    "com.sec.android.app.camera",
    "com.sec.android.gallery3d",
    "com.whatsapp",
    "com.google.android.apps.maps",
    "com.sec.android.app.clockpackage",
    "com.google.android.youtube"
)

/** Apps on the "Ďalšie appky" screen. Google Play stays only in "Všetky appky". */
val morePackages = listOf(
    "com.android.chrome",
    "com.google.android.gm",
    "com.google.android.apps.photos",
    "com.google.android.calendar"
)

enum class Screen { HOME, MORE, ALL, GUIDES, EDIT_HOME }

data class AppItem(
    val name: String,
    val packageName: String,
    val icon: ImageBitmap? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                        val context = LocalContext.current
                        val allApps = remember { loadInstalledApps(context) }
                        // Saved choice if there is one, otherwise the defaults above
                        var homePackageList by remember {
                            mutableStateOf(loadHomePackages(context) ?: homePackages)
                        }
                        val homeApps = remember(allApps, homePackageList) {
                            pickApps(allApps, homePackageList)
                        }
                        val moreApps = remember(allApps) { pickApps(allApps, morePackages) }
                        var screen by remember { mutableStateOf(Screen.HOME) }
                        var showEditDialog by remember { mutableStateOf(false) }

                        // Prints package names to Logcat so you can fill in the lists above
                        LaunchedEffect(Unit) {
                            allApps.forEach { Log.d("LauncherApps", "${it.name} -> ${it.packageName}") }
                        }

                        // Back goes one level up; on the home screen it does nothing (we are the launcher)
                        BackHandler(enabled = screen != Screen.HOME) {
                            screen = if (screen == Screen.ALL) Screen.MORE else Screen.HOME
                        }

                        val openApp = { app: AppItem -> launchApp(context, app.packageName) }

                        when (screen) {
                            Screen.HOME -> HomeScreen(
                                apps = homeApps,
                                onAppClick = openApp,
                                onMoreClick = { screen = Screen.MORE },
                                onPhoneClick = { openDialer(context) },
                                onMessagesClick = { openMessages(context) },
                                onGuidesClick = { screen = Screen.GUIDES },
                                onGuidesLongClick = { showEditDialog = true }
                            )
                            Screen.MORE -> MoreAppsScreen(
                                apps = moreApps,
                                onAppClick = openApp,
                                onAllAppsClick = { screen = Screen.ALL },
                                onBack = { screen = Screen.HOME }
                            )
                            Screen.ALL -> AllAppsScreen(
                                apps = allApps,
                                onAppClick = openApp,
                                onBack = { screen = Screen.MORE }
                            )
                            Screen.GUIDES -> GuidesScreen(onBack = { screen = Screen.HOME })
                            Screen.EDIT_HOME -> EditHomeAppsScreen(
                                allApps = allApps,
                                initiallySelected = homeApps.map { it.packageName },
                                onSave = { selected ->
                                    saveHomePackages(context, selected)
                                    homePackageList = selected
                                    screen = Screen.HOME
                                },
                                onCancel = { screen = Screen.HOME }
                            )
                        }

                        if (showEditDialog) {
                            AlertDialog(
                                onDismissRequest = { showEditDialog = false },
                                title = { Text("Zmeniť appky?") },
                                text = { Text("Prajete si zmeniť appky na domovskej obrazovke?") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showEditDialog = false
                                        screen = Screen.EDIT_HOME
                                    }) { Text("Áno") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showEditDialog = false }) { Text("Nie") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- Saved settings (SharedPreferences) ----------

private const val PREFS_NAME = "launcher_prefs"
private const val KEY_HOME_PACKAGES = "home_packages"

/** Returns null when the user has not saved a choice yet. */
fun loadHomePackages(context: Context): List<String>? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(KEY_HOME_PACKAGES, null)
        ?.split(",")
        ?.filter { it.isNotBlank() }
}

fun saveHomePackages(context: Context, packages: List<String>) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_HOME_PACKAGES, packages.joinToString(",")).apply()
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
fun ClockHeader() {
    val now by rememberCurrentTime()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(now.format(timeFormatter), fontSize = 56.sp, fontWeight = FontWeight.Medium)
        Text(now.format(dateFormatter), fontSize = 18.sp)
    }
}

// ---------- Screens ----------

@Composable
fun HomeScreen(
    apps: List<AppItem>,
    onAppClick: (AppItem) -> Unit,
    onMoreClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onGuidesClick: () -> Unit,
    onGuidesLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ClockHeader()
        Spacer(Modifier.height(24.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(apps) { app -> AppTile(app = app, onClick = { onAppClick(app) }) }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onMoreClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Ďalšie appky", fontSize = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BottomButton("Telefón", onPhoneClick, Modifier.weight(1f))
            BottomButton("Správy", onMessagesClick, Modifier.weight(1f))
            // Tap = guides, long press = change home apps
            BottomButton("Návody", onGuidesClick, Modifier.weight(1f), onLongClick = onGuidesLongClick)
        }
    }
}

/** Button-like box that supports both tap and long press. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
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
    onAppClick: (AppItem) -> Unit,
    onAllAppsClick: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Ďalšie appky", onBack)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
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

/** Lets the admin pick up to [MAX_HOME_APPS] apps. Order of picking = order on the home screen. */
@Composable
fun EditHomeAppsScreen(
    allApps: List<AppItem>,
    initiallySelected: List<String>,
    onSave: (List<String>) -> Unit,
    onCancel: () -> Unit
) {
    var selected by remember { mutableStateOf(initiallySelected) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Vybrať appky", onCancel)
        Spacer(Modifier.height(8.dp))
        Text("Vybrané: ${selected.size} / $MAX_HOME_APPS", fontSize = 18.sp)
        if (selected.size >= MAX_HOME_APPS) {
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
                                selected.size < MAX_HOME_APPS -> selected + app.packageName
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
fun AppTile(app: AppItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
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
            onAppClick = {},
            onMoreClick = {},
            onPhoneClick = {},
            onMessagesClick = {},
            onGuidesClick = {},
            onGuidesLongClick = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun EditHomeAppsScreenPreview() {
    MaterialTheme {
        EditHomeAppsScreen(
            allApps = previewApps,
            initiallySelected = listOf("a", "b"),
            onSave = {},
            onCancel = {}
        )
    }
}