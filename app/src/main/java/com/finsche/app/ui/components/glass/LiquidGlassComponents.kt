package com.finsche.app.ui.components.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheDarkCyan
import com.finsche.app.core.theme.FinscheDarkMint
import com.finsche.app.core.theme.FinscheDarkPink
import com.finsche.app.core.theme.FinscheDarkPurple
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheRoyalIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.theme.LiquidGlassMotion
import com.finsche.app.core.theme.LiquidGlassRadii
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.theme.LocalReducedMotion
import com.finsche.app.ui.components.BottomNavTab

/** Glass intensity levels matching Apple Liquid Glass visual hierarchy. */
enum class LiquidGlassLevel {
    /** Low-contrast secondary containers and list rows. */
    Subtle,
    /** Primary content cards and financial summary widgets. */
    Medium,
    /** Dialogs, modal bottom sheets, and elevated popovers. */
    Strong,
    /** Floating bottom navigation dock and detached chrome. */
    Navigation
}

enum class GlassButtonStyle {
    Primary,
    Teal,
    Secondary,
    Destructive
}

/**
 * Refined ambient mesh canvas placed behind the entire app so translucent Liquid Glass
 * cards, dock, dialogs, and sheets subtly refract color and depth in both themes.
 * Applies real-time RenderEffect blur only to this static backdrop layer on API 31+
 * so lazy lists and charts stay locked at smooth 60fps.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val density = LocalDensity.current
    val blurPx = with(density) { tokens.ambientBlurDp.toPx() }

    val blurModifier = remember(blurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = RenderEffect.createBlurEffect(
                    blurPx,
                    blurPx,
                    Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } else {
            Modifier
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvasBase)
    ) {
        // Understated radial ambient glow canvas (clean & calm — never loud neon)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            val w = size.width
            val h = size.height

            // Soft cool blue glow top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.canvasAmbientTop.copy(alpha = if (tokens.isDark) 0.55f else 0.72f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.88f, h * 0.08f)
            )

            // Soft Finsche violet-indigo wash mid-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.canvasAmbientAccent.copy(alpha = if (tokens.isDark) 0.50f else 0.65f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.06f, h * 0.28f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.06f, h * 0.28f)
            )

            // Delicate Finsche teal mist bottom-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.canvasAmbientBottom.copy(alpha = if (tokens.isDark) 0.44f else 0.58f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.86f),
                    radius = w * 0.74f
                ),
                radius = w * 0.74f,
                center = Offset(w * 0.82f, h * 0.86f)
            )
        }

        content()
    }
}

/**
 * Shared modifier rendering translucent glass fill, specular top reflection band,
 * and directional hairline border (crisp top-left catchlight fading bottom-right).
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    level: LiquidGlassLevel = LiquidGlassLevel.Medium,
    tintOverride: Color? = null,
    borderOverride: BorderStroke? = null,
    elevation: Dp? = null
): Modifier = composed {
    val tokens = LocalLiquidGlassTokens.current
    val fillColors = when (level) {
        LiquidGlassLevel.Subtle -> listOf(tokens.subtleFillTop, tokens.subtleFillBottom)
        LiquidGlassLevel.Medium -> listOf(tokens.mediumFillTop, tokens.mediumFillBottom)
        LiquidGlassLevel.Strong -> listOf(tokens.strongFillTop, tokens.strongFillBottom)
        LiquidGlassLevel.Navigation -> listOf(tokens.navFillTop, tokens.navFillBottom)
    }
    val resolvedElevation = elevation ?: when (level) {
        LiquidGlassLevel.Subtle -> if (tokens.isDark) 2.dp else 3.dp
        LiquidGlassLevel.Medium -> if (tokens.isDark) 8.dp else 8.dp
        LiquidGlassLevel.Strong -> 18.dp
        LiquidGlassLevel.Navigation -> 20.dp
    }
    val borderStroke = borderOverride ?: BorderStroke(
        width = if (level == LiquidGlassLevel.Navigation || level == LiquidGlassLevel.Strong) 1.dp else 0.75.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                tokens.borderTopLeft,
                tokens.borderSubtle.copy(alpha = tokens.borderSubtle.alpha * 0.65f),
                tokens.borderBottomRight
            )
        )
    )

    val fillBrush = if (tintOverride != null) {
        Brush.verticalGradient(
            listOf(
                tintOverride.copy(alpha = (tintOverride.alpha * 1.05f).coerceAtMost(1f)),
                tintOverride.copy(alpha = (tintOverride.alpha * 0.82f).coerceAtMost(1f))
            )
        )
    } else {
        Brush.verticalGradient(fillColors)
    }

    this
        .shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = tokens.shadowAmbient,
            spotColor = tokens.shadowSpot,
            clip = false
        )
        .clip(shape)
        .background(fillBrush, shape)
        .drawBehind {
            // Subtle top specular light reflection mimicking curved optical glass
            val sheenHeight = (size.height * 0.38f).coerceAtMost(72.dp.toPx())
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(tokens.specularHighlight, Color.Transparent),
                    startY = 0f,
                    endY = sheenHeight
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, sheenHeight)
            )
        }
        .border(borderStroke, shape)
}

/** Smooth scale feedback on press, honoring system reduced motion preferences. */
fun Modifier.liquidGlassPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.98f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = LiquidGlassMotion.PressSpring,
        label = "glass_press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** General-purpose Liquid Glass surface container. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LiquidGlassRadii.SecondaryCard),
    level: LiquidGlassLevel = LiquidGlassLevel.Subtle,
    tintOverride: Color? = null,
    borderOverride: BorderStroke? = null,
    elevation: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .liquidGlassSurface(
                shape = shape,
                level = level,
                tintOverride = tintOverride,
                borderOverride = borderOverride,
                elevation = elevation
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides onSurface) {
            content()
        }
    }
}

/**
 * Primary reusable Liquid Glass card with optional click handling and spring press micro-interaction.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    level: LiquidGlassLevel = LiquidGlassLevel.Medium,
    cornerRadius: Dp = LiquidGlassRadii.Card,
    tintOverride: Color? = null,
    borderOverride: BorderStroke? = null,
    elevation: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.liquidGlassPressScale(interactionSource, 0.985f)
                else Modifier
            )
            .liquidGlassSurface(
                shape = shape,
                level = level,
                tintOverride = tintOverride,
                borderOverride = borderOverride,
                elevation = elevation
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides onSurface) {
            content()
        }
    }
}

/**
 * Refined Liquid Glass action button with specular top highlight, >= 52dp accessible height,
 * and smooth spring press feedback.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    icon: ImageVector? = null,
    height: Dp = 54.dp
) {
    val tokens = LocalLiquidGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    val backgroundBrush = when {
        !enabled -> Brush.horizontalGradient(
            listOf(
                FinscheAdaptiveColors.mutedText.copy(alpha = 0.28f),
                FinscheAdaptiveColors.mutedText.copy(alpha = 0.22f)
            )
        )
        style == GlassButtonStyle.Primary -> if (tokens.isDark) {
            Brush.linearGradient(listOf(FinscheDarkPurple, Color(0xFF8B5CF6), FinscheDarkPink))
        } else {
            Brush.linearGradient(listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheRoyalIndigo))
        }
        style == GlassButtonStyle.Teal -> if (tokens.isDark) {
            Brush.linearGradient(listOf(FinscheDarkMint, FinscheDarkCyan))
        } else {
            Brush.linearGradient(listOf(FinscheTeal, Color(0xFF28A482)))
        }
        style == GlassButtonStyle.Destructive -> if (tokens.isDark) {
            Brush.linearGradient(listOf(Color(0xFFFB7185), FinscheDarkPink))
        } else {
            Brush.linearGradient(listOf(FinscheExpense, Color(0xFFBF3642)))
        }
        else -> Brush.verticalGradient(
            listOf(tokens.mediumFillTop, tokens.mediumFillBottom)
        )
    }

    val contentColor = when {
        !enabled -> FinscheAdaptiveColors.disabledText
        style == GlassButtonStyle.Secondary -> FinscheAdaptiveColors.heading
        style == GlassButtonStyle.Teal && tokens.isDark -> Color(0xFF0A1F18)
        else -> FinscheWhite
    }

    val borderStroke = when {
        style == GlassButtonStyle.Secondary -> BorderStroke(
            0.85.dp,
            Brush.linearGradient(listOf(tokens.borderTopLeft, tokens.borderBottomRight))
        )
        enabled -> BorderStroke(
            0.8.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f)))
        )
        else -> BorderStroke(0.6.dp, tokens.borderSubtle)
    }

    val shadowColor = when (style) {
        GlassButtonStyle.Primary -> FinschePurplePrimary.copy(alpha = if (enabled) 0.30f else 0f)
        GlassButtonStyle.Teal -> FinscheTeal.copy(alpha = if (enabled) 0.28f else 0f)
        GlassButtonStyle.Destructive -> FinscheExpense.copy(alpha = if (enabled) 0.26f else 0f)
        GlassButtonStyle.Secondary -> tokens.shadowAmbient
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .liquidGlassPressScale(interactionSource, 0.975f)
            .shadow(
                elevation = if (enabled && style != GlassButtonStyle.Secondary) 10.dp else 2.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(backgroundBrush, shape)
            .drawBehind {
                if (enabled && style != GlassButtonStyle.Secondary) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.48f
                        )
                    )
                }
            }
            .border(borderStroke, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Accessible 48dp touch-target Liquid Glass icon button. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color? = null,
    shape: Shape = CircleShape,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedTint = tint ?: FinscheAdaptiveColors.heading
    Box(
        modifier = modifier
            .size(maxOf(size, 44.dp))
            .liquidGlassPressScale(interactionSource, 0.92f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .liquidGlassSurface(
                    shape = shape,
                    level = LiquidGlassLevel.Subtle,
                    elevation = 2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) resolvedTint else FinscheAdaptiveColors.mutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Floating translucent Liquid Glass pill navigation dock with animated selection indicator
 * and jewel-like elevated Add (+) glass button. Safe-area aware via navigationBarsPadding().
 */
@Composable
fun GlassBottomNavigation(
    currentRoute: String?,
    onTabSelected: (BottomNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val dockShape = RoundedCornerShape(LiquidGlassRadii.NavDock)
    val addInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Detached floating translucent capsule dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .liquidGlassSurface(
                    shape = dockShape,
                    level = LiquidGlassLevel.Navigation,
                    elevation = 18.dp
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassNavItem(
                tab = BottomNavTab.HOME,
                selected = currentRoute == BottomNavTab.HOME.route,
                onClick = { onTabSelected(BottomNavTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            GlassNavItem(
                tab = BottomNavTab.BUDGET,
                selected = currentRoute == BottomNavTab.BUDGET.route,
                onClick = { onTabSelected(BottomNavTab.BUDGET) },
                modifier = Modifier.weight(1f)
            )

            // Space for floating centered Add button
            Spacer(modifier = Modifier.width(68.dp))

            GlassNavItem(
                tab = BottomNavTab.INSIGHTS,
                selected = currentRoute == BottomNavTab.INSIGHTS.route,
                onClick = { onTabSelected(BottomNavTab.INSIGHTS) },
                modifier = Modifier.weight(1f)
            )
            GlassNavItem(
                tab = BottomNavTab.PROFILE,
                selected = currentRoute == BottomNavTab.PROFILE.route,
                onClick = { onTabSelected(BottomNavTab.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }

        // Jewel-like central glass gradient (+) action button
        Box(
            modifier = Modifier
                .padding(bottom = 26.dp)
                .size(58.dp)
                .liquidGlassPressScale(addInteraction, 0.90f)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = FinschePurplePrimary.copy(alpha = 0.45f),
                    spotColor = FinscheBlue.copy(alpha = 0.42f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheRoyalIndigo)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.32f, size.height * 0.25f),
                            radius = size.width * 0.55f
                        )
                    )
                }
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.55f else 0.78f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        )
                    ),
                    CircleShape
                )
                .clickable(
                    interactionSource = addInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onAddClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Transaction",
                tint = FinscheWhite,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun GlassNavItem(
    tab: BottomNavTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val activeColor = FinscheAdaptiveColors.indigoAccent
    val targetIconColor = if (selected) activeColor else FinscheAdaptiveColors.mutedText
    val iconColor by animateColorAsState(
        targetValue = targetIconColor,
        animationSpec = tween(if (reducedMotion) 0 else 200),
        label = "nav_color"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            if (tokens.isDark) activeColor.copy(alpha = 0.22f) else activeColor.copy(alpha = 0.12f)
        } else Color.Transparent,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "nav_pill"
    )
    val pillBorderColor by animateColorAsState(
        targetValue = if (selected) {
            if (tokens.isDark) Color.White.copy(alpha = 0.18f) else activeColor.copy(alpha = 0.18f)
        } else Color.Transparent,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "nav_pill_border"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.06f else 1f,
        animationSpec = LiquidGlassMotion.PressSpring,
        label = "nav_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(pillColor)
                .border(0.6.dp, pillBorderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = iconColor,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 10.5.sp,
            color = iconColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Stronger frosted Liquid Glass modal bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = LiquidGlassRadii.Sheet, topEnd = LiquidGlassRadii.Sheet),
        containerColor = tokens.strongFillTop,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDark) 0.56f else 0.34f),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FinscheAdaptiveColors.mutedText.copy(alpha = 0.38f))
            )
        },
        content = content
    )
}

/** Stronger frosted Liquid Glass alert dialog wrapper. */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(LiquidGlassRadii.Dialog),
        containerColor = tokens.strongFillTop,
        titleContentColor = FinscheAdaptiveColors.heading,
        textContentColor = FinscheAdaptiveColors.subText,
        tonalElevation = 0.dp,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

/** Clean translucent Liquid Glass outlined text field matching both Light and Dark themes. */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    shape: Shape = RoundedCornerShape(LiquidGlassRadii.Control)
) {
    val tokens = LocalLiquidGlassTokens.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = FinscheAdaptiveColors.heading,
            unfocusedTextColor = FinscheAdaptiveColors.heading,
            disabledTextColor = FinscheAdaptiveColors.disabledText,
            focusedContainerColor = tokens.inputFill,
            unfocusedContainerColor = tokens.inputFill,
            disabledContainerColor = tokens.inputFill.copy(alpha = 0.5f),
            focusedBorderColor = tokens.inputBorderFocused,
            unfocusedBorderColor = tokens.borderSubtle,
            focusedLabelColor = tokens.inputBorderFocused,
            unfocusedLabelColor = FinscheAdaptiveColors.subText,
            focusedPlaceholderColor = FinscheAdaptiveColors.placeholderText,
            unfocusedPlaceholderColor = FinscheAdaptiveColors.placeholderText,
            focusedLeadingIconColor = tokens.inputBorderFocused,
            unfocusedLeadingIconColor = FinscheAdaptiveColors.mutedText,
            focusedTrailingIconColor = FinscheAdaptiveColors.subText,
            unfocusedTrailingIconColor = FinscheAdaptiveColors.mutedText,
            cursorColor = tokens.inputBorderFocused
        )
    )
}

/** Smooth animated capsule progress bar with specular sheen over a translucent glass track. */
@Composable
fun GlassProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    startColor: Color = FinschePurplePrimary,
    endColor: Color = FinscheTeal,
    trackColor: Color? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val resolvedTrack = trackColor ?: FinscheAdaptiveColors.chartTrack
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 580,
            easing = LiquidGlassMotion.StandardEasing
        ),
        label = "glass_progress"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = resolvedTrack, size = size, cornerRadius = radius)
        val fillWidth = size.width * animatedProgress
        if (fillWidth > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(startColor, endColor)),
                size = Size(fillWidth.coerceAtLeast(size.height), size.height),
                cornerRadius = radius
            )
            // Delicate top highlight across the liquid fill
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                ),
                size = Size(fillWidth.coerceAtLeast(size.height), size.height * 0.5f),
                cornerRadius = radius
            )
        }
    }
}

/** Consistent refined section header with optional subtitle and trailing action. */
@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FinscheAdaptiveColors.heading,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        } else if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = FinscheAdaptiveColors.indigoAccent,
                    fontSize = 13.sp
                )
            }
        }
    }
}

/** Lightweight gentle entrance animation (fade + slight vertical glide), honoring reduced motion. */
@Composable
fun GlassEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else LiquidGlassMotion.EntranceDurationMs,
            delayMillis = if (reducedMotion) 0 else delayMillis,
            easing = LiquidGlassMotion.StandardEasing
        ),
        label = "entrance_alpha"
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 10.dp,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else LiquidGlassMotion.EntranceDurationMs,
            delayMillis = if (reducedMotion) 0 else delayMillis,
            easing = LiquidGlassMotion.StandardEasing
        ),
        label = "entrance_y"
    )

    Box(
        modifier = modifier
            .alpha(alpha)
            .graphicsLayer { translationY = offsetY.toPx() }
    ) {
        content()
    }
}
