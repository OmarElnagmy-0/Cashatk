package com.example.cashatk.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconHelper {

    data class CategoryIconItem(
        val iconName: String,
        val defaultTitle: String,
        val arabicTitle: String,
        val vector: ImageVector
    )

    val PREDEFINED_CATEGORIES = listOf(
        CategoryIconItem("ic_cat_food", "Food & Dining", "طعام ومشروبات", Icons.Rounded.Restaurant),
        CategoryIconItem("ic_cat_shopping", "Shopping", "تسوق", Icons.Rounded.ShoppingBag),
        CategoryIconItem("ic_cat_transport", "Transportation", "مواصلات", Icons.Rounded.DirectionsCar),
        CategoryIconItem("ic_cat_bills", "Bills & Utilities", "فواتير", Icons.Rounded.Bolt),
        CategoryIconItem("ic_cat_entertainment", "Entertainment", "ترفيه", Icons.Rounded.Movie),
        CategoryIconItem("ic_cat_health", "Health & Medical", "صحة", Icons.Rounded.LocalHospital),
        CategoryIconItem("ic_cat_education", "Education", "تعليم", Icons.Rounded.School),
        CategoryIconItem("ic_cat_salary", "Salary & Income", "راتب ودخل", Icons.Rounded.Work),
        CategoryIconItem("ic_cat_general", "General / Other", "عام / أخرى", Icons.Rounded.Category)
    )

    val ALL_ICON_OPTIONS = PREDEFINED_CATEGORIES + listOf(
        CategoryIconItem("ic_cat_cafe", "Coffee & Drinks", "قهوة ومشروبات", Icons.Rounded.LocalCafe),
        CategoryIconItem("ic_cat_groceries", "Groceries", "بقالة", Icons.Rounded.LocalGroceryStore),
        CategoryIconItem("ic_cat_cart", "Supermarket", "سوبر ماركت", Icons.Rounded.ShoppingCart),
        CategoryIconItem("ic_cat_fastfood", "Fast Food", "وجبات سريعة", Icons.Rounded.Fastfood),
        CategoryIconItem("ic_cat_pizza", "Pizza", "بيتزا", Icons.Rounded.LocalPizza),
        CategoryIconItem("ic_cat_bakery", "Bakery", "مخبوزات", Icons.Rounded.BakeryDining),
        CategoryIconItem("ic_cat_icecream", "Dessert", "حلويات", Icons.Rounded.Icecream),
        CategoryIconItem("ic_cat_delivery", "Delivery", "توصيل", Icons.Rounded.DeliveryDining),
        CategoryIconItem("ic_cat_drinks", "Drinks", "مشروبات", Icons.Rounded.LocalBar),
        CategoryIconItem("ic_cat_travel", "Travel & Trips", "سفر ورحلات", Icons.Rounded.Flight),
        CategoryIconItem("ic_cat_beach", "Vacation", "إجازة", Icons.Rounded.BeachAccess),
        CategoryIconItem("ic_cat_taxi", "Taxi", "تاكسي", Icons.Rounded.LocalTaxi),
        CategoryIconItem("ic_cat_bus", "Bus", "أتوبيس", Icons.Rounded.DirectionsBus),
        CategoryIconItem("ic_cat_metro", "Metro", "مترو", Icons.Rounded.DirectionsSubway),
        CategoryIconItem("ic_cat_fuel", "Fuel", "بنزين", Icons.Rounded.LocalGasStation),
        CategoryIconItem("ic_cat_parking", "Parking", "ركنة", Icons.Rounded.LocalParking),
        CategoryIconItem("ic_cat_home", "Housing & Rent", "سكن وإيجار", Icons.Rounded.Home),
        CategoryIconItem("ic_cat_bed", "Rent", "غرفة", Icons.Rounded.Bed),
        CategoryIconItem("ic_cat_furniture", "Furniture", "أثاث", Icons.Rounded.Chair),
        CategoryIconItem("ic_cat_water", "Water Bill", "مياه", Icons.Rounded.WaterDrop),
        CategoryIconItem("ic_cat_wifi", "Internet", "إنترنت", Icons.Rounded.Wifi),
        CategoryIconItem("ic_cat_phone", "Phone", "موبايل", Icons.Rounded.PhoneAndroid),
        CategoryIconItem("ic_cat_receipt", "Receipts", "إيصالات", Icons.Rounded.ReceiptLong),
        CategoryIconItem("ic_cat_cleaning", "Cleaning", "تنظيف", Icons.Rounded.CleaningServices),
        CategoryIconItem("ic_cat_laundry", "Laundry", "غسيل", Icons.Rounded.LocalLaundryService),
        CategoryIconItem("ic_cat_repair", "Maintenance", "صيانة", Icons.Rounded.Build),
        CategoryIconItem("ic_cat_clothes", "Clothing", "ملابس", Icons.Rounded.Checkroom),
        CategoryIconItem("ic_cat_diamond", "Jewelry", "مجوهرات", Icons.Rounded.Diamond),
        CategoryIconItem("ic_cat_spa", "Personal Care", "عناية شخصية", Icons.Rounded.Spa),
        CategoryIconItem("ic_cat_gaming", "Gaming & Hobbies", "ألعاب وهوايات", Icons.Rounded.SportsEsports),
        CategoryIconItem("ic_cat_music", "Music", "موسيقى", Icons.Rounded.MusicNote),
        CategoryIconItem("ic_cat_tv", "Streaming", "بث وتلفزيون", Icons.Rounded.Tv),
        CategoryIconItem("ic_cat_subs", "Subscriptions", "اشتراكات", Icons.Rounded.Subscriptions),
        CategoryIconItem("ic_cat_theater", "Events", "حفلات", Icons.Rounded.TheaterComedy),
        CategoryIconItem("ic_cat_party", "Celebration", "احتفالات", Icons.Rounded.Celebration),
        CategoryIconItem("ic_cat_art", "Art", "فن", Icons.Rounded.Palette),
        CategoryIconItem("ic_cat_camera", "Photography", "تصوير", Icons.Rounded.CameraAlt),
        CategoryIconItem("ic_cat_headphones", "Audio", "سماعات", Icons.Rounded.Headphones),
        CategoryIconItem("ic_cat_fitness", "Fitness & Sports", "رياضة وجيم", Icons.Rounded.FitnessCenter),
        CategoryIconItem("ic_cat_soccer", "Sports", "كرة قدم", Icons.Rounded.SportsSoccer),
        CategoryIconItem("ic_cat_pharmacy", "Pharmacy", "صيدلية", Icons.Rounded.LocalPharmacy),
        CategoryIconItem("ic_cat_medicine", "Medicine", "أدوية", Icons.Rounded.Medication),
        CategoryIconItem("ic_cat_books", "Books", "كتب", Icons.AutoMirrored.Rounded.MenuBook),
        CategoryIconItem("ic_cat_laptop", "Laptop", "لابتوب", Icons.Rounded.LaptopMac),
        CategoryIconItem("ic_cat_computer", "Electronics", "إلكترونيات", Icons.Rounded.Computer),
        CategoryIconItem("ic_cat_gift", "Gifts", "هدايا", Icons.Rounded.CardGiftcard),
        CategoryIconItem("ic_cat_charity", "Donations", "تبرعات", Icons.Rounded.VolunteerActivism),
        CategoryIconItem("ic_cat_heart", "Family", "عائلة", Icons.Rounded.Favorite),
        CategoryIconItem("ic_cat_kids", "Kids", "أطفال", Icons.Rounded.ChildCare),
        CategoryIconItem("ic_cat_pets", "Pets", "حيوانات أليفة", Icons.Rounded.Pets),
        CategoryIconItem("ic_cat_flowers", "Flowers", "ورود", Icons.Rounded.LocalFlorist),
        CategoryIconItem("ic_cat_bank", "Banking", "بنك", Icons.Rounded.AccountBalance),
        CategoryIconItem("ic_cat_wallet", "Cash", "كاش", Icons.Rounded.AccountBalanceWallet),
        CategoryIconItem("ic_cat_card", "Card", "بطاقة", Icons.Rounded.CreditCard),
        CategoryIconItem("ic_cat_money", "Income", "دخل إضافي", Icons.Rounded.AttachMoney),
        CategoryIconItem("ic_cat_paid", "Bonus", "مكافأة", Icons.Rounded.Paid),
        CategoryIconItem("ic_cat_invest", "Investments", "استثمارات", Icons.AutoMirrored.Rounded.TrendingUp),
        CategoryIconItem("ic_cat_savings", "Savings", "ادخار", Icons.Rounded.Savings),
        CategoryIconItem("ic_cat_goal", "Savings Goal", "هدف ادخار", Icons.Rounded.Flag)
    )

    val AVAILABLE_ICONS: List<String> = ALL_ICON_OPTIONS.map { it.iconName }

    fun getDefaultTitleForIcon(iconName: String): String {
        return ALL_ICON_OPTIONS.firstOrNull { it.iconName == iconName }?.defaultTitle ?: "Other"
    }

    fun localizedCategoryName(name: String?, isArabic: Boolean): String {
        val raw = name?.takeIf { it.isNotBlank() } ?: return if (isArabic) "عام / أخرى" else "General / Other"
        if (!isArabic) return raw
        return PREDEFINED_CATEGORIES.firstOrNull { it.defaultTitle.equals(raw, ignoreCase = true) }?.arabicTitle ?: raw
    }

    fun getVector(iconName: String?): ImageVector {
        if (iconName.isNullOrBlank()) return Icons.Rounded.Category
        return ALL_ICON_OPTIONS.firstOrNull { it.iconName == iconName }?.vector
            ?: Icons.Rounded.Category
    }
}
