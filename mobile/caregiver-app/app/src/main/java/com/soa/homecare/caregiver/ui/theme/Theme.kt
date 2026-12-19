package com.soa.homecare.caregiver.ui.theme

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

private val CaregiverDarkColorScheme = darkColorScheme(
    primary = CaregiverPrimaryDark,
    onPrimary = CaregiverDark,
    primaryContainer = CaregiverDark,
    onPrimaryContainer = CaregiverPrimarySoft,
    secondary = CaregiverAccent,
    onSecondary = CaregiverDark,
    tertiary = CaregiverGoldBadge,
    onTertiary = CaregiverDark,
    background = CaregiverBackgroundDark,
    surface = CaregiverSurfaceDark,
    surfaceVariant = CaregiverSurfaceDark,
    onBackground = CaregiverTextOnDark,
    onSurface = CaregiverTextOnDark,
    onSurfaceVariant = CaregiverMutedOnDark,
    outlineVariant = CaregiverBorderDark
)

private val CaregiverLightColorScheme = lightColorScheme(
    primary = CaregiverPrimary,
    onPrimary = Color.White,
    primaryContainer = CaregiverPrimarySoft,
    onPrimaryContainer = CaregiverDark,
    secondary = CaregiverAccent,
    onSecondary = CaregiverDark,
    tertiary = CaregiverGoldBadge,
    onTertiary = Color.White,
    background = CaregiverBackground,
    surface = CaregiverSurface,
    surfaceVariant = CaregiverSurfaceVariant,
    onBackground = CaregiverTextPrimary,
    onSurface = CaregiverTextPrimary,
    onSurfaceVariant = CaregiverTextMuted,
    outlineVariant = CaregiverBorder
)

@Composable
fun CaregiverDashboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CaregiverDarkColorScheme
        else -> CaregiverLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CaregiverTypography,
        content = content
    )
}