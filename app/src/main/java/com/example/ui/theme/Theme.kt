package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF5252),                 // Vibrant Coral Chili Red
    onPrimary = Color(0xFF5D0002),
    primaryContainer = Color(0xFF3E1110),
    onPrimaryContainer = Color(0xFFFFDADE),
    secondary = Color(0xFFFFA726),               // Warm Chili Amber/Turmeric
    onSecondary = Color(0xFF5C2C16),
    secondaryContainer = Color(0xFF421D0F),
    onSecondaryContainer = Color(0xFFFFDCC9),
    tertiary = InboundGreen,
    background = Color(0xFF1A1110),               // Deep Dark Soil Roast
    surface = Color(0xFF261A19),
    onBackground = Color(0xFFECE0DF),
    onSurface = Color(0xFFECE0DF),
    surfaceVariant = Color(0xFF3D3231),
    onSurfaceVariant = Color(0xFFD6C1BE),
    outline = Color(0xFF7D6C6A)
)

private val LightColorScheme = lightColorScheme(
    primary = HighDensityPrimary,
    secondary = HighDensitySecondary,
    tertiary = InboundGreen,
    background = HighDensityBackground,
    surface = HighDensitySurface,
    onPrimary = HighDensityOnPrimary,
    onSecondary = HighDensityOnSecondary,
    onTertiary = Color.White,
    onBackground = HighDensityOnBackground,
    onSurface = HighDensityOnSurface,
    primaryContainer = HighDensityPrimaryContainer,
    onPrimaryContainer = HighDensityOnPrimaryContainer,
    secondaryContainer = HighDensitySecondaryContainer,
    onSecondaryContainer = HighDensityOnSecondaryContainer,
    surfaceVariant = HighDensitySurfaceVariant,
    onSurfaceVariant = HighDensityOnSurfaceVariant,
    outline = HighDensityOutline,
    error = HighDensityError,
    errorContainer = HighDensityErrorContainer,
    onError = HighDensityOnError,
    onErrorContainer = HighDensityOnErrorContainer
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disable dynamic colors so our customized Mirchi Red styling remains consistent
    content: @Composable () -> Unit,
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
