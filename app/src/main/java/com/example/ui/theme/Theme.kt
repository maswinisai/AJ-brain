package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BrainAccentColors(
    val aiAccent: Color,
    val aiContainer: Color,
    val workAccent: Color,
    val workContainer: Color,
    val personalAccent: Color,
    val personalContainer: Color,
    val vaultAccent: Color,
    val vaultContainer: Color,
    val projectAccent: Color,
    val projectContainer: Color,
    val urgentAccent: Color,
    val urgentContainer: Color,
    val hairlineBorder: Color,
    val cardElevated: Color
)

private val LightAccents = BrainAccentColors(
    aiAccent = TealAiLight,
    aiContainer = TealContainerLight,
    workAccent = CeruleanPrimary,
    workContainer = CeruleanContainerLight,
    personalAccent = AmberPersonalLight,
    personalContainer = AmberContainerLight,
    vaultAccent = EmeraldVaultLight,
    vaultContainer = EmeraldContainerLight,
    projectAccent = IndigoProjectLight,
    projectContainer = IndigoContainerLight,
    urgentAccent = CrimsonUrgentLight,
    urgentContainer = CrimsonContainerLight,
    hairlineBorder = HairlineLight,
    cardElevated = CrispWhite
)

private val DarkAccents = BrainAccentColors(
    aiAccent = TealAiDark,
    aiContainer = TealContainerDark,
    workAccent = CeruleanBright,
    workContainer = CeruleanContainerDark,
    personalAccent = AmberPersonalDark,
    personalContainer = AmberContainerDark,
    vaultAccent = EmeraldVaultDark,
    vaultContainer = EmeraldContainerDark,
    projectAccent = IndigoProjectDark,
    projectContainer = IndigoContainerDark,
    urgentAccent = CrimsonUrgentDark,
    urgentContainer = CrimsonContainerDark,
    hairlineBorder = SlateBorderDark,
    cardElevated = SlateCardDark
)

val LocalBrainAccents = staticCompositionLocalOf { LightAccents }

private val AJLightColorScheme = lightColorScheme(
    primary = CeruleanPrimary,
    onPrimary = CrispWhite,
    primaryContainer = CeruleanContainerLight,
    onPrimaryContainer = SlateInk,
    secondary = TealAiLight,
    onSecondary = CrispWhite,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = Color(0xFF064E4B),
    tertiary = AmberPersonalLight,
    onTertiary = CrispWhite,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF5C2804),
    background = AlabasterBg,
    onBackground = CharcoalText,
    surface = CrispWhite,
    onSurface = CharcoalText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedTextLight,
    outline = HairlineLight,
    outlineVariant = Color(0xFFEDF2F7),
    error = CrimsonUrgentLight,
    onError = CrispWhite,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AJDarkColorScheme = darkColorScheme(
    primary = CeruleanBright,
    onPrimary = SlateObsidian,
    primaryContainer = CeruleanContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = TealAiDark,
    onSecondary = SlateObsidian,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = AmberPersonalDark,
    onTertiary = SlateObsidian,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = SlateObsidian,
    onBackground = Color(0xFFF1F5F9),
    surface = SlateMidnight,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateCardDark,
    onSurfaceVariant = SlateMutedDark,
    outline = SlateBorderDark,
    outlineVariant = Color(0xFF1C2740),
    error = CrimsonUrgentDark,
    onError = SlateObsidian,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val AJBrainShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Composable
fun AJBrainTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) AJDarkColorScheme else AJLightColorScheme
    val accents = if (useDark) DarkAccents else LightAccents

    CompositionLocalProvider(LocalBrainAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AJBrainTypography,
            shapes = AJBrainShapes,
            content = content
        )
    }
}

object BrainTheme {
    val accents: BrainAccentColors
        @Composable
        get() = LocalBrainAccents.current
}
