package com.finsche.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalFinscheDarkTheme = compositionLocalOf { false }

/** Theme-aware helpers so semantic brand surfaces and headings stay legible in both Light & Dark modes. */
object FinscheAdaptiveColors {
    val heading: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFF1F5F9) else FinscheNavy

    val subText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF94A3B8) else FinscheTextSecondary

    val mutedText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF7B8BA6) else FinscheTextMuted

    val tealSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF15362F) else FinscheTealSoft

    val tealText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheTeal else FinscheTealDark

    val expenseSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF3A1E24) else FinscheExpenseSoft

    val expenseText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFF87171) else FinscheExpense

    val blueSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF1B2B45) else FinscheBlueSoft

    val indigoSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF252452) else FinscheIndigoSoft

    val purpleSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF2C1F4A) else FinschePurpleSoft

    val violetSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF281E4E) else FinscheVioletSoft

    val violetAccent: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFA78BFA) else FinschePurpleVibrant

    val indigoAccent: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF818CF8) else FinschePurplePrimary

    val positiveText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF34D399) else FinschePositiveGreen

    val positiveSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF10342A) else Color(0xFFE6F9F2)

    val lavenderChip: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF222044) else FinscheLavenderSurface

    val cardBorder: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkBorder else FinscheBorder

    val warningSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF3A2D15) else FinscheWarningSoft

    val warningText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFD97706)

    val chartTrack: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF23284B) else Color(0xFFE9EDF7)
}

private val LightColors = lightColorScheme(
    primary = FinschePurplePrimary,
    onPrimary = FinscheWhite,
    primaryContainer = FinscheVioletSoft,
    onPrimaryContainer = FinscheNavy,
    secondary = FinscheTeal,
    onSecondary = FinscheWhite,
    secondaryContainer = FinscheTealSoft,
    onSecondaryContainer = FinscheTealDark,
    tertiary = FinscheBlue,
    onTertiary = FinscheWhite,
    tertiaryContainer = FinscheBlueSoft,
    onTertiaryContainer = FinscheNavy,
    background = FinscheBackground,
    onBackground = FinscheTextPrimary,
    surface = FinscheWhite,
    onSurface = FinscheTextPrimary,
    surfaceVariant = FinscheSurfaceVariant,
    onSurfaceVariant = FinscheTextSecondary,
    outline = FinscheBorder,
    error = FinscheExpense,
    onError = FinscheWhite,
    errorContainer = FinscheExpenseSoft,
    onErrorContainer = FinscheExpense
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = FinscheNavyDeep,
    primaryContainer = FinscheNavy,
    onPrimaryContainer = FinscheWhite,
    secondary = FinscheViolet,
    onSecondary = FinscheWhite,
    tertiary = FinscheTeal,
    onTertiary = FinscheNavyDeep,
    background = FinscheDarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = FinscheDeepSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = FinscheDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = FinscheDarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF1F0A0A)
)

val FinscheShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FinscheTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalFinscheDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = FinscheTypography,
            shapes = FinscheShapes,
            content = content
        )
    }
}
