package com.finsche.app.core.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalFinscheDarkTheme = compositionLocalOf { false }
val LocalReducedMotion = compositionLocalOf { false }

/** Centralized Liquid Glass spacing, radii, and motion tokens. */
object LiquidGlassSpacing {
    val ScreenHorizontal: Dp = 16.dp
    val SectionGap: Dp = 20.dp
    val CardGap: Dp = 12.dp
    val CardPadding: Dp = 16.dp
    val CompactPadding: Dp = 12.dp
}

object LiquidGlassRadii {
    val Card: Dp = 22.dp
    val SecondaryCard: Dp = 18.dp
    val Control: Dp = 14.dp
    val Chip: Dp = 12.dp
    val Sheet: Dp = 28.dp
    val Dialog: Dp = 26.dp
    val NavDock: Dp = 30.dp
}

object LiquidGlassMotion {
    const val ThemeDurationMs = 260
    const val ScreenDurationMs = 280
    const val EntranceDurationMs = 320
    val PressSpring = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    val StandardSpring = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    val StandardEasing = FastOutSlowInEasing
}

/**
 * Centralized translucent Liquid Glass surface, border, reflection, and ambient canvas tokens.
 * Both Light Mode (frosted porcelain/alabaster) and Dark Mode (layered obsidian charcoal)
 * stay balanced, subtle, and high-contrast.
 */
@Immutable
data class LiquidGlassTokens(
    val isDark: Boolean,
    val canvasBase: Color,
    val canvasAmbientTop: Color,
    val canvasAmbientBottom: Color,
    val canvasAmbientAccent: Color,
    // Surface fills by glass intensity level
    val subtleFillTop: Color,
    val subtleFillBottom: Color,
    val mediumFillTop: Color,
    val mediumFillBottom: Color,
    val strongFillTop: Color,
    val strongFillBottom: Color,
    val navFillTop: Color,
    val navFillBottom: Color,
    // Specular reflection sheen & hairline glass borders
    val borderTopLeft: Color,
    val borderBottomRight: Color,
    val borderSubtle: Color,
    val specularHighlight: Color,
    val innerGlow: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color,
    // Textfield & chip glass surfaces
    val inputFill: Color,
    val inputBorderFocused: Color,
    val divider: Color,
    // Blur radius (applied selectively on API 31+ ambient background layers)
    val ambientBlurDp: Dp
)

private val LightGlassTokens = LiquidGlassTokens(
    isDark = false,
    canvasBase = Color(0xFFF3F5FA),
    canvasAmbientTop = Color(0xFFCDE2FA),
    canvasAmbientBottom = Color(0xFFCDEFE6),
    canvasAmbientAccent = Color(0xFFDFD8FA),
    subtleFillTop = Color(0xC7FFFFFF),
    subtleFillBottom = Color(0xA6FFFFFF),
    mediumFillTop = Color(0xE0FFFFFF),
    mediumFillBottom = Color(0xC2F7F9FE),
    strongFillTop = Color(0xF5FFFFFF),
    strongFillBottom = Color(0xEBF4F7FD),
    navFillTop = Color(0xE8FFFFFF),
    navFillBottom = Color(0xD4F6F8FD),
    borderTopLeft = Color(0xF5FFFFFF),
    borderBottomRight = Color(0x52C9D2E6),
    borderSubtle = Color(0x99CFD7E8),
    specularHighlight = Color(0xA6FFFFFF),
    innerGlow = Color(0x3DFFFFFF),
    shadowAmbient = Color(0x141A2444),
    shadowSpot = Color(0x121A2444),
    inputFill = Color(0xBDFFFFFF),
    inputBorderFocused = FinschePurplePrimary,
    divider = Color(0x70CDD6E8),
    ambientBlurDp = 64.dp
)

private val DarkGlassTokens = LiquidGlassTokens(
    isDark = true,
    canvasBase = FinscheDarkBg,                // #101114
    canvasAmbientTop = Color(0xFF2A1940),      // Subtle purple ambient glow
    canvasAmbientBottom = Color(0xFF102A2E),   // Subtle cyan-mint ambient glow
    canvasAmbientAccent = Color(0xFF2D1628),   // Subtle pink ambient glow
    subtleFillTop = Color(0xF01B1D21),         // #1B1D21 card layer
    subtleFillBottom = Color(0xE0151619),      // #151619 secondary depth
    mediumFillTop = Color(0xF51B1D21),         // #1B1D21 primary card
    mediumFillBottom = Color(0xEC18191D),
    strongFillTop = Color(0xFA22242A),         // #22242A elevated sheet/dialog
    strongFillBottom = Color(0xF51B1D21),
    navFillTop = Color(0xF517181C),            // #17181C bottom navigation
    navFillBottom = Color(0xEC141518),
    borderTopLeft = Color(0x2EFFFFFF),         // Fine crisp top-left glass rim
    borderBottomRight = Color(0x0DFFFFFF),
    borderSubtle = Color(0x1CFFFFFF),
    specularHighlight = Color(0x1AFFFFFF),
    innerGlow = Color(0x12FFFFFF),
    shadowAmbient = Color(0x73000000),
    shadowSpot = Color(0x5C000000),
    inputFill = FinscheDarkInputBg,            // #252730
    inputBorderFocused = FinscheDarkPurple,    // #A855F7
    divider = Color(0x1AFFFFFF),
    ambientBlurDp = 84.dp
)

val LocalLiquidGlassTokens = compositionLocalOf { LightGlassTokens }

/** Theme-aware helpers so semantic brand surfaces and headings stay legible in both Light & Dark modes. */
object FinscheAdaptiveColors {
    val heading: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextPrimary else FinscheTextPrimary

    val subText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextSecondary else FinscheTextSecondary

    val mutedText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextMuted else FinscheTextMuted

    val disabledText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextDisabled else Color(0xFF9BA4B5)

    val placeholderText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextPlaceholder else FinscheTextMuted

    val tealSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x2462E6B5) else FinscheTealSoft

    val tealText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkMint else FinscheTealDark

    val expenseSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24EC4899) else FinscheExpenseSoft

    val expenseText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkCoralPink else FinscheExpense

    val blueSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x245798F7) else FinscheBlueSoft

    val cyanSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x2438D9D6) else Color(0xFFE0F7F7)

    val cyanText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkCyan else Color(0xFF0E9F9C)

    val orangeSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24FFAD42) else FinscheWarningSoft

    val orangeText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkOrange else FinscheWarning

    val indigoSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24A855F7) else FinscheIndigoSoft

    val purpleSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24A855F7) else FinschePurpleSoft

    val violetSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24A855F7) else FinscheVioletSoft

    val violetAccent: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkPurple else FinschePurpleVibrant

    val indigoAccent: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFC084FC) else FinschePurplePrimary

    val positiveText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkMint else FinschePositiveGreen

    val positiveSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x2262E6B5) else Color(0xFFE6F8F1)

    val lavenderChip: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkSurfaceVariant else Color(0xB8EEF1FA)

    val cardBorder: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x1CFFFFFF) else Color(0xA6D5DDEC)

    val warningSoft: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x24F6CB62) else FinscheWarningSoft

    val warningText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkYellow else FinscheWarning

    val chartTrack: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0x1FFFFFFF) else Color(0xFFDDE3F0)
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
    background = Color(0xFFF3F5FA),
    onBackground = FinscheTextPrimary,
    surface = Color(0xE8FFFFFF),
    onSurface = FinscheTextPrimary,
    surfaceVariant = Color(0xFFEAEFF8),
    onSurfaceVariant = FinscheTextSecondary,
    outline = Color(0xFFC9D2E6),
    error = FinscheExpense,
    onError = FinscheWhite,
    errorContainer = FinscheExpenseSoft,
    onErrorContainer = FinscheExpense
)

private val DarkColors = darkColorScheme(
    primary = FinscheDarkPurple,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2B2138),
    onPrimaryContainer = FinscheDarkTextPrimary,
    secondary = FinscheDarkMint,
    onSecondary = Color(0xFF0A1F18),
    secondaryContainer = Color(0xFF172B24),
    onSecondaryContainer = FinscheDarkMint,
    tertiary = FinscheDarkCyan,
    onTertiary = Color(0xFF082223),
    tertiaryContainer = Color(0xFF15292B),
    onTertiaryContainer = FinscheDarkCyan,
    background = FinscheDarkBg,                // #101114
    onBackground = FinscheDarkTextPrimary,     // #F5F5F7
    surface = FinscheDeepSurface,              // #1B1D21
    onSurface = FinscheDarkTextPrimary,        // #F5F5F7
    surfaceVariant = FinscheDarkSurfaceVariant,// #22242A
    onSurfaceVariant = FinscheDarkTextSecondary,// #B5B7C0
    outline = FinscheDarkBorder,               // #2C2F38
    outlineVariant = Color(0x1CFFFFFF),
    error = FinscheDarkCoralPink,
    onError = Color(0xFF240710)
)

val FinscheShapes = Shapes(
    small = RoundedCornerShape(LiquidGlassRadii.Chip),
    medium = RoundedCornerShape(LiquidGlassRadii.SecondaryCard),
    large = RoundedCornerShape(LiquidGlassRadii.Card),
    extraLarge = RoundedCornerShape(LiquidGlassRadii.Sheet)
)

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun FinscheTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val targetScheme = if (darkTheme) DarkColors else LightColors
    val spec = tween<Color>(
        durationMillis = if (reducedMotion) 0 else LiquidGlassMotion.ThemeDurationMs,
        easing = LiquidGlassMotion.StandardEasing
    )

    // Smooth theme transitions across backgrounds, surfaces, and typography
    val bg by animateColorAsState(targetScheme.background, spec, label = "theme_bg")
    val onBg by animateColorAsState(targetScheme.onBackground, spec, label = "theme_on_bg")
    val surface by animateColorAsState(targetScheme.surface, spec, label = "theme_surface")
    val onSurface by animateColorAsState(targetScheme.onSurface, spec, label = "theme_on_surface")
    val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, spec, label = "theme_sv")
    val onSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, spec, label = "theme_osv")
    val outline by animateColorAsState(targetScheme.outline, spec, label = "theme_outline")

    val animatedScheme = targetScheme.copy(
        background = bg,
        onBackground = onBg,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline
    )

    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(
        LocalFinscheDarkTheme provides darkTheme,
        LocalLiquidGlassTokens provides glassTokens,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = FinscheTypography,
            shapes = FinscheShapes,
            content = content
        )
    }
}
