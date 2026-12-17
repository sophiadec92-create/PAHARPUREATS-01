package com.example.ui.i18n

data class LocalizedStrings(
    val tagline: String,
    val deliverTo: String,
    val searchHint: String,
    val home: String,
    val orders: String,
    val cart: String,
    val profile: String,
    val popularRestaurants: String,
    val topRated: String,
    val bestSellers: String,
    val recommendedForYou: String,
    val featuredPartners: String,
    val addToCart: String,
    val placeOrder: String,
    val liveTracking: String,
    val switchWorkspace: String,
    val darkMode: String,
    val urduLanguage: String,
    val signOut: String
)

object AppStrings {
    private val english = LocalizedStrings(
        tagline = "Your City. Your Food. Your Choice.",
        deliverTo = "Delivering to",
        searchHint = "Search biryani, karahi, zinger, restaurants...",
        home = "Explore",
        orders = "Track",
        cart = "Cart",
        profile = "Account",
        popularRestaurants = "Popular in Paharpur",
        topRated = "Top Rated",
        bestSellers = "Best-Selling Dishes",
        recommendedForYou = "Recommended For You",
        featuredPartners = "Featured Restaurants",
        addToCart = "Add to Cart",
        placeOrder = "Place Order",
        liveTracking = "Live Order Tracking",
        switchWorkspace = "Switch App Mode",
        darkMode = "Dark Mode",
        urduLanguage = "Urdu Language (اردو)",
        signOut = "Sign Out"
    )

    private val urdu = LocalizedStrings(
        tagline = "آپ کا شہر۔ آپ کا کھانا۔ آپ کی پسند۔",
        deliverTo = "ڈیلیوری مقام",
        searchHint = "بریانی، کڑاہی، زنگر، ریسٹورنٹ تلاش کریں...",
        home = "تلاش",
        orders = "ٹریک",
        cart = "ٹوکری",
        profile = "اکاؤنٹ",
        popularRestaurants = "پہاڑپور کے مشہور ریسٹورنٹ",
        topRated = "بہترین ریٹنگ",
        bestSellers = "سب سے زیادہ فروخت ہونے والے کھانے",
        recommendedForYou = "آپ کے لیے تجویز کردہ",
        featuredPartners = "نمایاں ریسٹورنٹ",
        addToCart = "کارٹ میں شامل کریں",
        placeOrder = "آرڈر بک کریں",
        liveTracking = "لائیو آرڈر ٹریکنگ",
        switchWorkspace = "ایپ موڈ تبدیل کریں",
        darkMode = "ڈارک موڈ",
        urduLanguage = "اردو زبان",
        signOut = "لاگ آؤٹ"
    )

    fun forLanguage(lang: String): LocalizedStrings = if (lang == "ur") urdu else english
}
