package com.soa.homecare.customer.ui.theme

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
    primary = HomeCarePrimaryDark,
    onPrimary = HomeCareDark,
    primaryContainer = HomeCareDark,
    onPrimaryContainer = HomeCarePrimarySoft,
    secondary = HomeCareAccent,
    onSecondary = HomeCareDark,
    tertiary = HomeCareGoldBadge,
    onTertiary = HomeCareDark,
    background = HomeCareBackgroundDark,
    surface = HomeCareSurfaceDark,
    surfaceVariant = HomeCareSurfaceDark,
    onBackground = HomeCareTextOnDark,
    onSurface = HomeCareTextOnDark,
    onSurfaceVariant = HomeCareMutedOnDark,
    outlineVariant = HomeCareBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = HomeCarePrimary,
    onPrimary = Color.White,
    primaryContainer = HomeCarePrimarySoft,
    onPrimaryContainer = HomeCarePrimary,
    secondary = HomeCareAccent,
    onSecondary = HomeCarePrimary,
    tertiary = HomeCareGoldBadge,
    onTertiary = Color.White,
    background = HomeCareBackground,
    surface = HomeCareSurface,
    surfaceVariant = HomeCareSurfaceVariant,
    onBackground = HomeCareTextPrimary,
    onSurface = HomeCareTextPrimary,
    onSurfaceVariant = HomeCareTextMuted,
    outlineVariant = HomeCareBorder
)

@Composable
fun CustomerappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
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