package com.lumi.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lumi.core.designsystem.text.ArabicStrings
import com.lumi.core.designsystem.text.EnglishStrings
import com.lumi.core.designsystem.text.LumiStrings
import com.lumi.domain.model.Language

private val LightColors = lightColorScheme(
    primary = LumiPalette.LavenderDeep,
    onPrimary = LumiPalette.Cream,
    primaryContainer = LumiPalette.LavenderSoft,
    onPrimaryContainer = LumiPalette.Ink,
    secondary = LumiPalette.BlushDeep,
    onSecondary = LumiPalette.Cream,
    secondaryContainer = LumiPalette.BlushSoft,
    onSecondaryContainer = LumiPalette.Ink,
    tertiary = LumiPalette.MintDeep,
    onTertiary = LumiPalette.Cream,
    tertiaryContainer = LumiPalette.MintSoft,
    onTertiaryContainer = LumiPalette.Ink,
    background = LumiPalette.Cream,
    onBackground = LumiPalette.Ink,
    surface = LumiPalette.Cream,
    onSurface = LumiPalette.Ink,
    surfaceVariant = LumiPalette.CreamDeep,
    onSurfaceVariant = LumiPalette.InkSoft,
    outline = LumiPalette.InkFaint
)

private val DarkColors = darkColorScheme(
    primary = LumiPalette.Lavender,
    onPrimary = LumiPalette.Night,
    primaryContainer = LumiPalette.NightElevated,
    onPrimaryContainer = LumiPalette.NightInk,
    secondary = LumiPalette.Blush,
    onSecondary = LumiPalette.Night,
    secondaryContainer = LumiPalette.NightElevated,
    onSecondaryContainer = LumiPalette.NightInk,
    tertiary = LumiPalette.Mint,
    onTertiary = LumiPalette.Night,
    tertiaryContainer = LumiPalette.NightElevated,
    onTertiaryContainer = LumiPalette.NightInk,
    background = LumiPalette.Night,
    onBackground = LumiPalette.NightInk,
    surface = LumiPalette.NightSurface,
    onSurface = LumiPalette.NightInk,
    surfaceVariant = LumiPalette.NightElevated,
    onSurfaceVariant = LumiPalette.NightInkSoft,
    outline = LumiPalette.NightInkSoft
)

val LumiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

val LocalLumiStrings = staticCompositionLocalOf<LumiStrings> { EnglishStrings }
val LocalIsArabic = staticCompositionLocalOf { false }

@Composable
fun LumiTheme(
    language: Language = Language.ENGLISH,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val arabic = language == Language.ARABIC
    val fontFamily = if (arabic) ArabicFontFamily else LatinFontFamily
    val colorScheme = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(
        LocalLumiStrings provides if (arabic) ArabicStrings else EnglishStrings,
        LocalIsArabic provides arabic,
        LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = lumiTypography(fontFamily),
            shapes = LumiShapes,
            content = content
        )
    }
}
