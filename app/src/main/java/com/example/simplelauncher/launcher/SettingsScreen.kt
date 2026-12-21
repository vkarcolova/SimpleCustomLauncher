package com.example.simplelauncher.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt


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
            onBack = {},
            onBlockApps = {}
        )
    }
}
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onSettingsChange: (LauncherSettings) -> Unit,
    onPickHomeApps: () -> Unit,
    onPickMoreApps: () -> Unit,
    onRenameApps: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onBack: () -> Unit,
    onBlockApps: () -> Unit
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

        SectionTitle("Blokovanie")
        SettingsLink("Blokovanie aplikácií", onBlockApps)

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