package com.example.simplelauncher.launcher
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.simplelauncher.data.loadSettings
import com.example.simplelauncher.data.saveSettings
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
