package com.soa.homecare.caregiver.ui.theme

import android.os.Build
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
    primary = Color(0xFF1B5E3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F4EC),
    onPrimaryContainer = Color(0xFF1B5E3A),
    secondary = Color(0xFF9BE7C4),
    onSecondary = Color(0xFF124228),
    tertiary = CaregiverGoldBadge,
    onTertiary = Color.White,
    background = Color(0xFFF6F8F7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFFAFAFA),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF6B7280),
    outline = Color(0xFFE5E7EB),
    outlineVariant = Color(0xFFE5E7EB)
)

@Composable
fun CaregiverDashboardTheme(
    darkTheme: Boolean = false,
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