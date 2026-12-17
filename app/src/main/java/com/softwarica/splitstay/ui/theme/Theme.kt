package com.softwarica.splitstay.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = SplitStayTeal,
    onPrimary = Color.White,
    primaryContainer = SplitStayMint,
    onPrimaryContainer = SplitStayInk,
    secondary = SplitStayTeal,
    onSecondary = Color.White,
    secondaryContainer = SplitStayMint,
    onSecondaryContainer = SplitStayInk,
    tertiary = SplitStayAmber,
    onTertiary = SplitStayInk,
    background = SplitStayCream,
    onBackground = SplitStayInk,
    surface = SplitStaySurface,
    onSurface = SplitStayInk,
    surfaceVariant = SplitStaySurfaceVariant,
    onSurfaceVariant = SplitStayMuted,
    outline = SplitStayLine,
    outlineVariant = SplitStayLine,
    error = SplitStayError,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SplitStayMint,
    onPrimary = SplitStayInk,
    primaryContainer = SplitStayTeal,
    onPrimaryContainer = Color.White,
    secondary = SplitStayMint,
    onSecondary = SplitStayInk,
    secondaryContainer = SplitStayTeal,
    onSecondaryContainer = Color.White,
    tertiary = SplitStayAmber,
    onTertiary = SplitStayInk,
    background = SplitStayCream,
    onBackground = SplitStayInk,
    surface = SplitStaySurface,
    onSurface = SplitStayInk,
    surfaceVariant = SplitStaySurfaceVariant,
    onSurfaceVariant = SplitStayMuted,
    outline = SplitStayLine,
    outlineVariant = SplitStayLine,
    error = SplitStayError,
    onError = Color.White
)

@Composable
fun SplitStayTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
