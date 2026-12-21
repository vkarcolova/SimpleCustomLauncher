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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simplelauncher.data.BlockSettings

/** Lets the user pick which apps the blocker should block. Changes are saved immediately. */
@Composable
fun BlockAppsScreen(allApps: List<AppItem>, onBack: () -> Unit) {
    val context = LocalContext.current
    var blocked by remember { mutableStateOf(BlockSettings.getBlockedPackages(context)) }
    var query by remember { mutableStateOf("") }

    val visibleApps = allApps.filter {
        it.name.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Blokovanie appiek", onBack)
        Text("Zaškrtnuté appky sa po otvorení zablokujú.", fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text("Hľadať") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(visibleApps, key = { it.packageName }) { app ->
                val isBlocked = app.packageName in blocked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val updated = if (isBlocked) {
                                blocked - app.packageName
                            } else {
                                blocked + app.packageName
                            }
                            blocked = updated
                            BlockSettings.setBlockedPackages(context, updated)
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isBlocked, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    if (app.icon != null) {
                        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(app.name, fontSize = 18.sp)
                }
            }
        }
    }
}