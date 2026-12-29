package com.finsche.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalTaxi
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
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconRegistry {
    val options: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Food", Icons.Rounded.Restaurant),
        CategoryIconOption("fastfood", "Fast Food", Icons.Rounded.Fastfood),
        CategoryIconOption("local_cafe", "Beverage", Icons.Rounded.LocalCafe),
        CategoryIconOption("shopping_cart", "Groceries", Icons.Rounded.ShoppingCart),
        CategoryIconOption("directions_car", "Car", Icons.Rounded.DirectionsCar),
        CategoryIconOption("local_gas_station", "Fuel", Icons.Rounded.LocalGasStation),
        CategoryIconOption("local_taxi", "Taxi", Icons.Rounded.LocalTaxi),
        CategoryIconOption("directions_bus", "Bus", Icons.Rounded.DirectionsBus),
        CategoryIconOption("train", "Train", Icons.Rounded.Train),
        CategoryIconOption("flight", "Flight", Icons.Rounded.Flight),
        CategoryIconOption("hotel", "Hotel", Icons.Rounded.Hotel),
        CategoryIconOption("build", "Repair", Icons.Rounded.Build),
        CategoryIconOption("person", "Personal", Icons.Rounded.Person),
        CategoryIconOption("content_cut", "Haircut", Icons.Rounded.ContentCut),
        CategoryIconOption("spa", "Grooming", Icons.Rounded.Spa),
        CategoryIconOption("auto_awesome", "Care", Icons.Rounded.AutoAwesome),
        CategoryIconOption("home", "House", Icons.Rounded.Home),
        CategoryIconOption("family_restroom", "Family", Icons.Rounded.FamilyRestroom),
        CategoryIconOption("cleaning_services", "Home Care", Icons.Rounded.CleaningServices),
        CategoryIconOption("inventory_2", "Items", Icons.Rounded.Inventory2),
        CategoryIconOption("receipt_long", "Bills", Icons.AutoMirrored.Rounded.ReceiptLong),
        CategoryIconOption("phone_android", "Mobile", Icons.Rounded.PhoneAndroid),
        CategoryIconOption("bolt", "Power", Icons.Rounded.Bolt),
        CategoryIconOption("water_drop", "Water", Icons.Rounded.WaterDrop),
        CategoryIconOption("local_fire_department", "Gas", Icons.Rounded.LocalFireDepartment),
        CategoryIconOption("wifi", "Internet", Icons.Rounded.Wifi),
        CategoryIconOption("verified_user", "Insurance", Icons.Rounded.VerifiedUser),
        CategoryIconOption("shopping_bag", "Shopping", Icons.Rounded.ShoppingBag),
        CategoryIconOption("checkroom", "Clothes", Icons.Rounded.Checkroom),
        CategoryIconOption("devices", "Tech", Icons.Rounded.Devices),
        CategoryIconOption("watch", "Accessories", Icons.Rounded.Watch),
        CategoryIconOption("school", "Education", Icons.Rounded.School),
        CategoryIconOption("menu_book", "Books", Icons.AutoMirrored.Rounded.MenuBook),
        CategoryIconOption("medical_services", "Health", Icons.Rounded.MedicalServices),
        CategoryIconOption("fitness_center", "Gym", Icons.Rounded.FitnessCenter),
        CategoryIconOption("movie", "Movies", Icons.Rounded.Movie),
        CategoryIconOption("music_note", "Music", Icons.Rounded.MusicNote),
        CategoryIconOption("sports_esports", "Games", Icons.Rounded.SportsEsports),
        CategoryIconOption("subscriptions", "Subs", Icons.Rounded.Subscriptions),
        CategoryIconOption("celebration", "Events", Icons.Rounded.Celebration),
        CategoryIconOption("pets", "Pets", Icons.Rounded.Pets),
        CategoryIconOption("local_parking", "Parking", Icons.Rounded.LocalParking),
        CategoryIconOption("card_giftcard", "Gift", Icons.Rounded.CardGiftcard),
        CategoryIconOption("volunteer_activism", "Donate", Icons.Rounded.VolunteerActivism),
        CategoryIconOption("account_balance", "Bank", Icons.Rounded.AccountBalance),
        CategoryIconOption("work", "Work", Icons.Rounded.Work),
        CategoryIconOption("laptop_mac", "Freelance", Icons.Rounded.LaptopMac),
        CategoryIconOption("storefront", "Business", Icons.Rounded.Storefront),
        CategoryIconOption("replay", "Refund", Icons.Rounded.Replay),
        CategoryIconOption("trending_up", "Invest", Icons.AutoMirrored.Rounded.TrendingUp),
        CategoryIconOption("savings", "Savings", Icons.Rounded.Savings),
        CategoryIconOption("lock", "Deposit", Icons.Rounded.Lock),
        CategoryIconOption("star", "Star", Icons.Rounded.Star),
        CategoryIconOption("more_horiz", "More", Icons.Rounded.MoreHoriz),
        CategoryIconOption("category", "Other", Icons.Rounded.Category)
    )

    private val byKey: Map<String, ImageVector> = options.associate { it.key to it.icon }

    val colorHexPalette: List<String> = listOf(
        "#EF4444", // Coral Red
        "#F97316", // Warm Orange
        "#F59E0B", // Amber
        "#10B981", // Emerald
        "#42C59B", // Finsche Teal
        "#06B6D4", // Cyan
        "#3B82F6", // Sky Blue
        "#5585C1", // Finsche Blue
        "#6366F1", // Indigo
        "#7B5CF6", // Finsche Violet
        "#EC4899", // Rose
        "#64748B"  // Slate
    )

    fun iconFor(iconKey: String?, fallbackName: String): ImageVector {
        if (!iconKey.isNullOrBlank()) {
            byKey[iconKey.lowercase()]?.let { return it }
        }
        return categoryIconForName(fallbackName)
    }

    fun colorFor(colorHex: String?, fallbackName: String): Color {
        if (!colorHex.isNullOrBlank()) {
            runCatching {
                val parsed = android.graphics.Color.parseColor(colorHex.trim())
                return Color(parsed)
            }
        }
        return categoryColorForName(fallbackName)
    }
}
