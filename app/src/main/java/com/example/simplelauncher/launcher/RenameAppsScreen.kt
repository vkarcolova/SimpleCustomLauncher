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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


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