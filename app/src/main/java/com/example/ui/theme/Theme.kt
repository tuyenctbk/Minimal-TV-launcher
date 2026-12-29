package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.util.Locale

data class AccentThemePalette(
    val key: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
    val onPrimaryLight: Color = Color.White,
    val onPrimaryDark: Color = Color.White
)

val AccentThemePresets: List<AccentThemePalette> = listOf(
    AccentThemePalette(
        key = "INDIGO",
        primaryDark = ElegantIndigo,
        secondaryDark = ElegantIndigoLight,
        primaryLight = ElegantIndigo,
        secondaryLight = Purple40
    ),
    AccentThemePalette(
        key = "OCEAN",
        primaryDark = AccentOceanPrimary,
        secondaryDark = AccentOceanLight,
        primaryLight = AccentOceanDeep,
        secondaryLight = AccentOceanPrimary
    ),
    AccentThemePalette(
        key = "EMERALD",
        primaryDark = AccentEmeraldPrimary,
        secondaryDark = AccentEmeraldLight,
        primaryLight = AccentEmeraldDeep,
        secondaryLight = AccentEmeraldPrimary
    ),
    AccentThemePalette(
        key = "AMBER",
        primaryDark = AccentAmberPrimary,
        secondaryDark = AccentAmberLight,
        primaryLight = AccentAmberDeep,
        secondaryLight = AccentAmberPrimary,
        onPrimaryDark = Color(0xFF1C1917)
    ),
    AccentThemePalette(
        key = "ROSE",
        primaryDark = AccentRosePrimary,
        secondaryDark = AccentRoseLight,
        primaryLight = AccentRoseDeep,
        secondaryLight = AccentRosePrimary
    )
)

fun resolveAccentThemePalette(accentTheme: String): AccentThemePalette {
    val normalized = accentTheme.uppercase(Locale.ROOT)
    return AccentThemePresets.firstOrNull { it.key == normalized } ?: AccentThemePresets.first()
}

private fun buildDarkColorScheme(palette: AccentThemePalette): ColorScheme = darkColorScheme(
    primary = palette.primaryDark,
    secondary = palette.secondaryDark,
    tertiary = ElegantEmerald,
    background = ElegantZincBg,
    surface = ElegantZincSurface,
    surfaceVariant = ElegantZincBorder,
    onPrimary = palette.onPrimaryDark,
    onBackground = Color(0xFFF4F4F5), // zinc-100
    onSurface = Color(0xFFF4F4F5),     // zinc-100
    onSurfaceVariant = Color(0xFFA1A1AA)
)

private fun buildLightColorScheme(palette: AccentThemePalette): ColorScheme = lightColorScheme(
    primary = palette.primaryLight,
    secondary = palette.secondaryLight,
    tertiary = ElegantEmerald,
    background = LivingRoomLightBg,
    surface = LivingRoomLightSurface,
    surfaceVariant = LivingRoomLightSurfaceVariant,
    onPrimary = palette.onPrimaryLight,
    onBackground = LivingRoomLightText,
    onSurface = LivingRoomLightText,
    onSurfaceVariant = LivingRoomLightTextMuted
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    accentTheme: String = "INDIGO",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = resolveAccentThemePalette(accentTheme)
    val colorScheme = if (darkTheme) buildDarkColorScheme(palette) else buildLightColorScheme(palette)

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
