package com.novaisland.pro.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Island identity green, used when the device has no wallpaper-based palette. */
val IslandGreen = Color(0xFF00E676)

private val FallbackLight = lightColorScheme(
    primary = Color(0xFF006C4C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF89F8C7),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4D6357),
    background = Color(0xFFF5FBF6),
    surface = Color(0xFFF5FBF6),
    surfaceVariant = Color(0xFFDBE5DD),
    onSurface = Color(0xFF171D19),
    onSurfaceVariant = Color(0xFF404943)
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFF6DDBAC),
    onPrimary = Color(0xFF003825),
    primaryContainer = Color(0xFF005138),
    onPrimaryContainer = Color(0xFF89F8C7),
    secondary = Color(0xFFB4CCBC),
    background = Color(0xFF0F1511),
    surface = Color(0xFF0F1511),
    surfaceVariant = Color(0xFF404943),
    onSurface = Color(0xFFDEE4DE),
    onSurfaceVariant = Color(0xFFBFC9C2)
)

/**
 * Material You theme: wallpaper colours on Android 12+ when enabled, otherwise the island palette.
 */
@Composable
fun NovaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(darkTheme, dynamicColor) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            darkTheme -> FallbackDark
            else -> FallbackLight
        }
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** True when the device can provide wallpaper-based colours. */
fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
