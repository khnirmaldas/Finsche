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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    ambientColor = FinscheNavy.copy(alpha = 0.08f)
                ),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            border = BorderStroke(0.5.dp, FinscheAdaptiveColors.cardBorder.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(72.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    tab = BottomNavTab.HOME,
                    selected = currentRoute == BottomNavTab.HOME.route,
                    onClick = { onTabSelected(BottomNavTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    tab = BottomNavTab.BUDGET,
                    selected = currentRoute == BottomNavTab.BUDGET.route,
                    onClick = { onTabSelected(BottomNavTab.BUDGET) },
                    modifier = Modifier.weight(1f)
                )

                // Center slot for elevated floating purple Add button
                Spacer(modifier = Modifier.width(74.dp))

                BottomNavItem(
                    tab = BottomNavTab.INSIGHTS,
                    selected = currentRoute == BottomNavTab.INSIGHTS.route,
                    onClick = { onTabSelected(BottomNavTab.INSIGHTS) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    tab = BottomNavTab.PROFILE,
                    selected = currentRoute == BottomNavTab.PROFILE.route,
                    onClick = { onTabSelected(BottomNavTab.PROFILE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Elevated purple gradient Add (+) button properly anchored above system navigation insets
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .size(62.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = FinschePurplePrimary.copy(alpha = 0.45f),
                    spotColor = FinscheViolet.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheRoyalIndigo)
                    )
                )
                .clickable(onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Transaction",
                tint = FinscheWhite,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: BottomNavTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = FinscheAdaptiveColors.indigoAccent
    val color = if (selected) activeColor else FinscheAdaptiveColors.mutedText
    val pillBg = if (selected) activeColor.copy(alpha = 0.14f) else Color.Transparent

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(pillBg)
                .padding(horizontal = 16.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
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
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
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
    Surface(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = FinscheNavy.copy(alpha = 0.05f), spotColor = FinscheNavy.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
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
    val brush = if (useTealGradient) {
        Brush.horizontalGradient(listOf(FinscheTeal, Color(0xFF2EA483)))
    } else {
        Brush.horizontalGradient(listOf(FinscheNavy, FinscheRoyalIndigo))
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = FinscheTextMuted.copy(alpha = 0.35f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(if (enabled) brush else Brush.horizontalGradient(listOf(FinscheTextMuted, FinscheTextMuted))),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = FinscheWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = FinscheWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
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
        key.contains("coffee") || key.contains("tea") || key.contains("cafe") || key.contains("beverage") || key.contains("drink") || key.contains("juice") -> Icons.Filled.LocalCafe
        key.contains("grocer") || key.contains("supermarket") || key.contains("mart") || key.contains("veg") -> Icons.Filled.ShoppingCart
        key.contains("food") || key.contains("dining") || key.contains("mess") || key.contains("lunch") || key.contains("dinner") || key.contains("breakfast") || key.contains("snack") || key.contains("meal") || key.contains("restaurant") -> Icons.Filled.Restaurant
        key.contains("petrol") || key.contains("fuel") || key.contains("diesel") -> Icons.Filled.LocalGasStation
        key.contains("parking") -> Icons.Filled.LocalParking
        key.contains("maint") || key.contains("repair") || key.contains("service") -> Icons.Filled.Build
        key.contains("insur") -> Icons.Filled.VerifiedUser
        key.contains("vehicle") || key.contains("local") || key.contains("car") || key.contains("cab") || key.contains("auto") || key.contains("uber") || key.contains("taxi") -> Icons.Filled.DirectionsCar
        key.contains("health") || key.contains("med") || key.contains("doctor") || key.contains("hosp") || key.contains("pharm") -> Icons.Filled.MedicalServices
        key.contains("gym") || key.contains("fit") || key.contains("workout") || key.contains("sport") -> Icons.Filled.FitnessCenter
        key.contains("pet") || key.contains("dog") || key.contains("cat") -> Icons.Filled.Pets
        key.contains("clean") || key.contains("laundry") || key.contains("maid") -> Icons.Filled.CleaningServices
        key.contains("music") || key.contains("concert") || key.contains("spotify") -> Icons.Filled.MusicNote
        key.contains("game") || key.contains("gaming") -> Icons.Filled.SportsEsports
        key.contains("subscri") || key.contains("netflix") || key.contains("ott") -> Icons.Filled.Subscriptions
        key.contains("event") || key.contains("party") || key.contains("festival") -> Icons.Filled.Celebration
        key.contains("entertain") || key.contains("movie") || key.contains("cinema") -> Icons.Filled.Movie
        key.contains("train") || key.contains("rail") || key.contains("metro") -> Icons.Filled.Train
        key.contains("flight") || key.contains("air") -> Icons.Filled.Flight
        key.contains("transport") || key.contains("travel") || key.contains("bus") || key.contains("trip") -> Icons.Filled.DirectionsBus
        key.contains("stay") || key.contains("hotel") || key.contains("hostel") -> Icons.Filled.Hotel
        key.contains("electric") || key.contains("power") || key.contains("light") -> Icons.Filled.Bolt
        key.contains("water") -> Icons.Filled.WaterDrop
        key.contains("gas") || key.contains("lpg") -> Icons.Filled.LocalFireDepartment
        key.contains("wifi") || key.contains("internet") || key.contains("broadband") -> Icons.Filled.Wifi
        key.contains("bill") || key.contains("util") || key.contains("tax") || key.contains("fee") -> Icons.AutoMirrored.Filled.ReceiptLong
        key.contains("comm") || key.contains("phone") || key.contains("mobile") || key.contains("recharge") -> Icons.Filled.PhoneAndroid
        key.contains("house") || key.contains("rent") || key.contains("home") -> Icons.Filled.Home
        key.contains("cloth") || key.contains("fashion") || key.contains("wear") || key.contains("shoe") -> Icons.Filled.Checkroom
        key.contains("electron") || key.contains("gadget") || key.contains("device") || key.contains("laptop") || key.contains("computer") -> Icons.Filled.Devices
        key.contains("book") || key.contains("novel") -> Icons.Filled.MenuBook
        key.contains("edu") || key.contains("course") || key.contains("college") || key.contains("tuition") || key.contains("school") -> Icons.Filled.School
        key.contains("shop") || key.contains("store") || key.contains("amazon") || key.contains("flipkart") -> Icons.Filled.ShoppingBag
        key.contains("salary") || key.contains("wage") || key.contains("job") -> Icons.Filled.Work
        key.contains("free") || key.contains("client") -> Icons.Filled.LaptopMac
        key.contains("business") || key.contains("profit") -> Icons.Filled.Storefront
        key.contains("gift") -> Icons.Filled.CardGiftcard
        key.contains("donat") || key.contains("charity") -> Icons.Filled.VolunteerActivism
        key.contains("refund") || key.contains("cashback") -> Icons.Filled.Replay
        key.contains("sip") || key.contains("invest") || key.contains("stock") || key.contains("mutual") -> Icons.AutoMirrored.Filled.TrendingUp
        key.contains("pension") || key.contains("atal") || key.contains("emi") || key.contains("loan") || key.contains("bank") -> Icons.Filled.AccountBalance
        key.contains("fixed") || key.contains("deposit") || key.contains("fd") -> Icons.Filled.Lock
        key.contains("chitty") || key.contains("saving") || key.contains("fund") || key.contains("emergency") -> Icons.Filled.Savings
        key.contains("transfer") -> Icons.Filled.SwapHoriz
        key.contains("settle") -> Icons.Filled.VerifiedUser
        key.contains("other") || key.contains("misc") -> Icons.Filled.MoreHoriz
        else -> Icons.Filled.Category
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
    AlertDialog(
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
