package com.novaisland.pro.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val IslandGreen = Color(0xFF4ADE80)

private val FallbackLight = lightColorScheme(
    primary = Color(0xFF087E8B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EEF0),
    onPrimaryContainer = Color(0xFF12383D),
    secondary = Color(0xFF53666A),
    secondaryContainer = Color(0xFFE5EAEB),
    onSecondaryContainer = Color(0xFF263438),
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFF7F8FA),
    surfaceVariant = Color(0xFFE9EDF0),
    onSurface = Color(0xFF20272B),
    onSurfaceVariant = Color(0xFF596469),
    surfaceContainer = Color(0xFFEEF1F3),
    surfaceContainerHigh = Color(0xFFE8ECEF),
    surfaceContainerHighest = Color(0xFFE1E6E9),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF601410)
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFF75D6DC),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF164B50),
    onPrimaryContainer = Color(0xFFC5F2F3),
    secondary = Color(0xFFB8C9CB),
    secondaryContainer = Color(0xFF35474A),
    onSecondaryContainer = Color(0xFFD9E5E6),
    background = Color(0xFF111719),
    surface = Color(0xFF111719),
    surfaceVariant = Color(0xFF3D494C),
    onSurface = Color(0xFFE1E8E9),
    onSurfaceVariant = Color(0xFFB9C5C7),
    surfaceContainer = Color(0xFF1B2326),
    surfaceContainerHigh = Color(0xFF242E31),
    surfaceContainerHighest = Color(0xFF303B3E),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF601410),
    onErrorContainer = Color(0xFFF9DEDC)
)

/** A restrained neutral palette keeps NOVA readable; Material You remains an explicit option. */
@Composable
fun NovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> FallbackDark
        else -> FallbackLight
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
