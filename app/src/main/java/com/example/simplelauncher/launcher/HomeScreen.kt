package com.example.simplelauncher.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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



private val previewApps = listOf(
    AppItem("Foto", "a"), AppItem("Galéria", "b"), AppItem("WhatsApp", "c"),
    AppItem("Mapy", "d"), AppItem("Budík", "e"), AppItem("YouTube", "f")
)


