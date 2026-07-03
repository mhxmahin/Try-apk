package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val SleekColorScheme = darkColorScheme(
    primary = SleekPurpleAccent,
    onPrimary = SleekPurpleDark,
    primaryContainer = SleekPurpleDark,
    onPrimaryContainer = SleekPurpleAccent,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = SleekBackground,
    onBackground = SleekTextPrimary,
    surface = SleekSurface,
    onSurface = SleekTextPrimary,
    surfaceVariant = SleekSurfaceVariant,
    onSurfaceVariant = SleekTextSecondary,
    outline = SleekBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for Sleek Interface
    dynamicColor: Boolean = false, // Disable dynamic colors so our Sleek color theme is strictly applied
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SleekColorScheme else SleekColorScheme

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
