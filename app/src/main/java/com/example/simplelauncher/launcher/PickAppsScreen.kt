package com.example.simplelauncher.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp



private val previewApps = listOf(
    AppItem("Foto", "a"), AppItem("Galéria", "b"), AppItem("WhatsApp", "c"),
    AppItem("Mapy", "d"), AppItem("Budík", "e"), AppItem("YouTube", "f")
)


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

    var query by remember { mutableStateOf("") }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        label = { Text("Hľadať") },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))

    val visibleApps = allApps.filter {
        it.name.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
    }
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