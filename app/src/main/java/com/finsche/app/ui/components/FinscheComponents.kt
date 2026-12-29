package com.finsche.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheBorder
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheRoyalIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTextMuted
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.core.theme.FinscheViolet
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.theme.LiquidGlassRadii
import com.finsche.app.ui.components.glass.GlassBottomNavigation
import com.finsche.app.ui.components.glass.GlassButton
import com.finsche.app.ui.components.glass.GlassButtonStyle
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.GlassDialog
import com.finsche.app.ui.components.glass.GlassIconButton
import com.finsche.app.ui.components.glass.LiquidGlassLevel

enum class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BUDGET("budget", "Budget", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    INSIGHTS("insights", "Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun FinscheBottomBar(
    currentRoute: String?,
    onTabSelected: (BottomNavTab) -> Unit,
    onAddClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    GlassBottomNavigation(
        currentRoute = currentRoute,
        onTabSelected = onTabSelected,
        onAddClick = onAddClick,
        modifier = modifier
    )
}

@Composable
fun FinscheSubTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            size = 40.dp
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = FinscheAdaptiveColors.heading,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        actions()
    }
}

@Composable
fun FinscheCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        level = LiquidGlassLevel.Medium,
        cornerRadius = LiquidGlassRadii.Card,
        contentPadding = contentPadding
    ) {
        content()
    }
}

@Composable
fun PrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useTealGradient: Boolean = false,
    icon: ImageVector? = null
) {
    GlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = if (useTealGradient) GlassButtonStyle.Teal else GlassButtonStyle.Primary,
        icon = icon
    )
}

@Composable
fun CategoryIconBadge(
    categoryName: String,
    color: Color,
    sizeDp: Int = 42
) {
    val icon = categoryIconForName(categoryName)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = categoryName,
            tint = color,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

fun categoryIconForName(name: String): ImageVector {
    val key = name.lowercase()
    return when {
        key.contains("coffee") || key.contains("tea") || key.contains("cafe") || key.contains("beverage") || key.contains("drink") || key.contains("juice") -> Icons.Rounded.LocalCafe
        key.contains("grocer") || key.contains("supermarket") || key.contains("mart") || key.contains("veg") -> Icons.Rounded.ShoppingCart
        key.contains("food") || key.contains("dining") || key.contains("mess") || key.contains("lunch") || key.contains("dinner") || key.contains("breakfast") || key.contains("snack") || key.contains("meal") || key.contains("restaurant") -> Icons.Rounded.Restaurant
        key.contains("petrol") || key.contains("fuel") || key.contains("diesel") -> Icons.Rounded.LocalGasStation
        key.contains("parking") -> Icons.Rounded.LocalParking
        key.contains("maint") || key.contains("repair") || key.contains("service") -> Icons.Rounded.Build
        key.contains("insur") -> Icons.Rounded.VerifiedUser
        key.contains("vehicle") || key.contains("local") || key.contains("car") || key.contains("cab") || key.contains("auto") || key.contains("uber") || key.contains("taxi") -> Icons.Rounded.DirectionsCar
        key.contains("health") || key.contains("med") || key.contains("doctor") || key.contains("hosp") || key.contains("pharm") -> Icons.Rounded.MedicalServices
        key.contains("gym") || key.contains("fit") || key.contains("workout") || key.contains("sport") -> Icons.Rounded.FitnessCenter
        key.contains("pet") || key.contains("dog") || key.contains("cat") -> Icons.Rounded.Pets
        key.contains("clean") || key.contains("laundry") || key.contains("maid") -> Icons.Rounded.CleaningServices
        key.contains("music") || key.contains("concert") || key.contains("spotify") -> Icons.Rounded.MusicNote
        key.contains("game") || key.contains("gaming") -> Icons.Rounded.SportsEsports
        key.contains("subscri") || key.contains("netflix") || key.contains("ott") -> Icons.Rounded.Subscriptions
        key.contains("event") || key.contains("party") || key.contains("festival") -> Icons.Rounded.Celebration
        key.contains("entertain") || key.contains("movie") || key.contains("cinema") -> Icons.Rounded.Movie
        key.contains("train") || key.contains("rail") || key.contains("metro") -> Icons.Rounded.Train
        key.contains("flight") || key.contains("air") -> Icons.Rounded.Flight
        key.contains("transport") || key.contains("travel") || key.contains("bus") || key.contains("trip") -> Icons.Rounded.DirectionsBus
        key.contains("stay") || key.contains("hotel") || key.contains("hostel") -> Icons.Rounded.Hotel
        key.contains("electric") || key.contains("power") || key.contains("light") -> Icons.Rounded.Bolt
        key.contains("water") -> Icons.Rounded.WaterDrop
        key.contains("gas") || key.contains("lpg") -> Icons.Rounded.LocalFireDepartment
        key.contains("wifi") || key.contains("internet") || key.contains("broadband") -> Icons.Rounded.Wifi
        key.contains("bill") || key.contains("util") || key.contains("tax") || key.contains("fee") -> Icons.AutoMirrored.Rounded.ReceiptLong
        key.contains("comm") || key.contains("phone") || key.contains("mobile") || key.contains("recharge") -> Icons.Rounded.PhoneAndroid
        key.contains("house") || key.contains("rent") || key.contains("home") -> Icons.Rounded.Home
        key.contains("cloth") || key.contains("fashion") || key.contains("wear") || key.contains("shoe") -> Icons.Rounded.Checkroom
        key.contains("electron") || key.contains("gadget") || key.contains("device") || key.contains("laptop") || key.contains("computer") -> Icons.Rounded.Devices
        key.contains("book") || key.contains("novel") -> Icons.AutoMirrored.Rounded.MenuBook
        key.contains("edu") || key.contains("course") || key.contains("college") || key.contains("tuition") || key.contains("school") -> Icons.Rounded.School
        key.contains("shop") || key.contains("store") || key.contains("amazon") || key.contains("flipkart") -> Icons.Rounded.ShoppingBag
        key.contains("salary") || key.contains("wage") || key.contains("job") -> Icons.Rounded.Work
        key.contains("free") || key.contains("client") -> Icons.Rounded.LaptopMac
        key.contains("business") || key.contains("profit") -> Icons.Rounded.Storefront
        key.contains("gift") -> Icons.Rounded.CardGiftcard
        key.contains("donat") || key.contains("charity") -> Icons.Rounded.VolunteerActivism
        key.contains("refund") || key.contains("cashback") -> Icons.Rounded.Replay
        key.contains("sip") || key.contains("invest") || key.contains("stock") || key.contains("mutual") -> Icons.AutoMirrored.Rounded.TrendingUp
        key.contains("pension") || key.contains("atal") || key.contains("emi") || key.contains("loan") || key.contains("bank") -> Icons.Rounded.AccountBalance
        key.contains("fixed") || key.contains("deposit") || key.contains("fd") -> Icons.Rounded.Lock
        key.contains("chitty") || key.contains("saving") || key.contains("fund") || key.contains("emergency") -> Icons.Rounded.Savings
        key.contains("transfer") -> Icons.Rounded.SwapHoriz
        key.contains("settle") -> Icons.Rounded.VerifiedUser
        key.contains("other") || key.contains("misc") -> Icons.Rounded.MoreHoriz
        else -> Icons.Rounded.Category
    }
}

fun categoryColorForName(name: String): Color {
    val key = name.lowercase()
    return when {
        key.contains("food") || key.contains("mess") || key.contains("dining") || key.contains("lunch") || key.contains("dinner") -> FinscheExpense
        key.contains("coffee") || key.contains("tea") || key.contains("beverage") || key.contains("gas") || key.contains("electric") -> Color(0xFFF59E0B)
        key.contains("grocer") || key.contains("donat") || key.contains("charity") -> Color(0xFF10B981)
        key.contains("vehicle") || key.contains("petrol") || key.contains("local") || key.contains("car") || key.contains("electron") -> FinscheBlue
        key.contains("health") || key.contains("salary") || key.contains("sip") || key.contains("gym") || key.contains("fit") -> FinscheTeal
        key.contains("entertain") || key.contains("movie") || key.contains("music") || key.contains("game") || key.contains("chitty") || key.contains("subscri") -> Color(0xFF7C3AED)
        key.contains("bill") || key.contains("stay") || key.contains("hotel") || key.contains("fee") || key.contains("tax") -> Color(0xFFF59E0B)
        key.contains("house") || key.contains("rent") || key.contains("train") || key.contains("pension") || key.contains("mobile") || key.contains("wifi") -> Color(0xFF6366F1)
        key.contains("cloth") || key.contains("gift") || key.contains("event") || key.contains("beauty") || key.contains("pet") -> Color(0xFFEC4899)
        key.contains("flight") || key.contains("transport") || key.contains("travel") || key.contains("bus") || key.contains("water") || key.contains("refund") -> Color(0xFF06B6D4)
        key.contains("shop") -> Color(0xFFF97316)
        key.contains("edu") || key.contains("book") -> Color(0xFF3B82F6)
        key.contains("transfer") -> FinscheBlue
        key.contains("settle") -> FinscheTeal
        else -> {
            // Deterministic vibrant color for any custom category name
            val palette = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFF06B6D4), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899))
            palette[kotlin.math.abs(key.hashCode()) % palette.size]
        }
    }
}

fun categoryColorHexForName(name: String): String {
    val c = categoryColorForName(name)
    return String.format("#%02X%02X%02X", (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
}

fun categoryIconKeyForName(name: String): String {
    val key = name.lowercase()
    return when {
        key.contains("coffee") || key.contains("tea") || key.contains("beverage") -> "local_cafe"
        key.contains("grocer") -> "shopping_cart"
        key.contains("food") || key.contains("mess") || key.contains("dining") -> "restaurant"
        key.contains("petrol") || key.contains("fuel") -> "local_gas_station"
        key.contains("gym") || key.contains("fit") -> "fitness_center"
        key.contains("pet") -> "pets"
        key.contains("music") -> "music_note"
        key.contains("game") -> "sports_esports"
        key.contains("subscri") -> "subscriptions"
        key.contains("electric") || key.contains("power") -> "bolt"
        key.contains("water") -> "water_drop"
        key.contains("gas") -> "local_fire_department"
        key.contains("wifi") || key.contains("internet") -> "wifi"
        key.contains("vehicle") || key.contains("car") -> "directions_car"
        key.contains("health") || key.contains("med") -> "medical_services"
        key.contains("movie") || key.contains("entertain") -> "movie"
        key.contains("train") -> "train"
        key.contains("flight") -> "flight"
        key.contains("travel") || key.contains("bus") || key.contains("transport") -> "directions_bus"
        key.contains("hotel") || key.contains("stay") -> "hotel"
        key.contains("bill") || key.contains("fee") -> "receipt_long"
        key.contains("mobile") || key.contains("phone") -> "phone_android"
        key.contains("house") || key.contains("rent") -> "home"
        key.contains("cloth") -> "checkroom"
        key.contains("electron") || key.contains("laptop") -> "devices"
        key.contains("book") || key.contains("edu") -> "school"
        key.contains("shop") -> "shopping_bag"
        key.contains("gift") -> "card_giftcard"
        key.contains("donat") -> "volunteer_activism"
        key.contains("salary") -> "work"
        key.contains("saving") || key.contains("fund") -> "savings"
        else -> "category"
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    FinscheCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(FinscheAdaptiveColors.indigoSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = FinscheAdaptiveColors.heading, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = FinscheAdaptiveColors.subText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = onAction) {
                    Text(actionLabel, color = FinscheAdaptiveColors.indigoAccent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = FinscheAdaptiveColors.heading) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = FinscheAdaptiveColors.subText) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) FinscheExpense else FinschePurplePrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmText, color = FinscheWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FinscheAdaptiveColors.subText)
            }
        }
    )
}
