package com.example.data

import com.example.R

/**
 * Exact real menu, SAR prices, calories, brand identity, and branch location
 * taken directly from the owner's storefront, menu board, and promo poster for مضغوط ألف 1000.
 */
object RestaurantCatalog {
    const val BRAND_NAME_AR = "مضغوط ألف 1000"
    const val BRAND_TAGLINE_AR = "دجاج • حمام • حاشي • مندي • مظبي"
    const val BRAND_SLOGAN_AR = "الطعم السعودي الأصيل"
    const val WHATSAPP_NUMBER = "+966557367886"
    const val KHALEEJ_BRANCH_PHONE = "+966558411676"
    const val LABAN_MAPS_URL = "https://maps.app.goo.gl/Yz8rJ9zK3rFgT8YRA"
    const val WEBSITE_URL = "https://service-1000-madghout-1000.ai.studio/"
    const val VAT_NUMBER = "310489275400003"
    const val VAT_RATE = 0.15
    const val DELIVERY_FEE_SAR = 10.0
    const val FREE_DELIVERY_THRESHOLD_SAR = 120.0
    const val DEFAULT_DELIVERY_RADIUS_KM = 10.0

    val mainBranch = Branch(
        id = "laban",
        nameAr = "فرع ظهرة لبن (ضاحية لبن)",
        districtAr = "حي ظهرة لبن • شارع ينبع",
        addressAr = "مضغوط ألف 1000، شارع ينبع، ظهرة لبن، الرياض 13784",
        phone = WHATSAPP_NUMBER,
        hoursAr = "يومياً 11:30 ص - 1:30 ص",
        lat = 24.6345,
        lng = 46.5401,
        mapsUrl = LABAN_MAPS_URL,
        deliveryRadiusKm = DEFAULT_DELIVERY_RADIUS_KM,
        active = true,
    )

    val upcomingBranches: List<Branch> = listOf(
        Branch(
            id = "khaleej",
            nameAr = "فرع حي الخليج (قريباً)",
            districtAr = "حي الخليج - الرياض",
            addressAr = "سيتم تفعيل التوصيل لهذا الفرع لاحقاً",
            phone = KHALEEJ_BRANCH_PHONE,
            hoursAr = "للاستفسار: 0558411676",
            lat = 24.7812,
            lng = 46.7890,
            mapsUrl = "",
            deliveryRadiusKm = 10.0,
            active = false,
        ),
    )

    // Active branches used by checkout & delivery zone (currently focused on Dhahrat Laban only)
    val branches: List<Branch> = listOf(mainBranch)

    val coveredNeighborhoodsAr: List<String> = listOf(
        "ظهرة لبن",
        "ضاحية لبن",
        "الأحساء",
        "طويق",
        "المهدية",
        "نمار",
        "العريجاء الغربية",
    )

    val couriers: List<CourierProfile> = listOf(
        CourierProfile("فهد العتيبي", "0552104431", "دراجة توصيل • أ ب 421"),
        CourierProfile("سعد الدوسري", "0508831924", "سيارة توصيل • د م 708"),
        CourierProfile("محمد القحطاني", "0543391056", "دراجة توصيل • هـ ط 315"),
    )

    val ratingTags: List<String> = listOf(
        "الأكل ساخن وطازج",
        "سرعة التوصيل",
        "طعم سعودي أصيل",
        "تغليف ممتاز",
        "أخلاق المندوب عالية",
        "مطابق للطلب",
    )

    val menuItems: List<MenuItem> = listOf(
        // ===== جديدنا: مضغوط العقبة (من البوستر الرسمي) =====
        MenuItem(
            id = "aqaba_hashi_white",
            nameAr = "مضغوط العقبة حاشي أرز أبو كأس أبيض",
            descriptionAr = "جديد مضغوط ألف! لحم حاشي بلدي فاخر مطهو تحت الضغط مع أرز أبو كأس الأبيض والفلفل واللومي وصوص الدقوس.",
            category = MenuCategory.NEW_OFFERS,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("hashi_aqaba", "نفر حاشي أرز أبو كأس أبيض", 68.0),
            ),
            prepMinutes = 25,
            calories = 490,
            badgeAr = "جديدنا",
            featured = true,
        ),
        MenuItem(
            id = "aqaba_chicken_us",
            nameAr = "مضغوط العقبة دجاج أرز أمريكي",
            descriptionAr = "جديد مضغوط ألف! دجاج طازج بنكهة العقبة مع أرز أمريكي نثري وليمون وفلفل أخضر حار وعلبتي دقوس.",
            category = MenuCategory.NEW_OFFERS,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(
                MenuVariant("half", "نص حبة - أرز أمريكي", 22.0),
                MenuVariant("full", "حبة كاملة - أرز أمريكي", 44.0),
            ),
            prepMinutes = 20,
            calories = 510,
            badgeAr = "جديدنا",
            featured = true,
        ),

        // ===== قسم الدجاج (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "madghout_1000_chicken",
            nameAr = "مضغوط 1000 دجاج",
            descriptionAr = "طبقنا الأشهر! دجاج طازج مطهو تحت الضغط بالخلطة السرية لمضغوط ألف 1000.",
            category = MenuCategory.CHICKEN,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(
                MenuVariant("half", "نص حبة", 22.0),
                MenuVariant("full", "حبة كاملة", 44.0),
            ),
            prepMinutes = 18,
            calories = 450,
            badgeAr = "الأكثر طلباً",
            featured = true,
        ),
        MenuItem(
            id = "madghout_abu_dama",
            nameAr = "مضغوط أبو دمعة",
            descriptionAr = "مضغوط أبو دمعة الشهير بنكهته المتبّلة الغنية مع دجاج طازج.",
            category = MenuCategory.CHICKEN,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(
                MenuVariant("half", "نص حبة", 22.0),
                MenuVariant("full", "حبة كاملة", 44.0),
            ),
            prepMinutes = 20,
            calories = 521,
            badgeAr = "خلطة خاصة",
        ),
        MenuItem(
            id = "mandi_chicken",
            nameAr = "دجاج مندي",
            descriptionAr = "دجاج طري مدخن بالطريقة التقليدية مع أرز المندي النثري.",
            category = MenuCategory.CHICKEN,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(
                MenuVariant("quarter", "ربع حبة", 12.0),
                MenuVariant("half", "نص حبة", 21.0),
                MenuVariant("full", "حبة كاملة", 42.0),
            ),
            prepMinutes = 18,
            calories = 609,
        ),
        MenuItem(
            id = "madhbi_chicken",
            nameAr = "دجاج مظبي",
            descriptionAr = "دجاج مشوي على الحجر بتتبيلة خاصة مع الأرز النثري الفاخر.",
            category = MenuCategory.CHICKEN,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(
                MenuVariant("half", "نص حبة", 21.0),
                MenuVariant("full", "حبة كاملة", 42.0),
            ),
            prepMinutes = 20,
            calories = 527,
            badgeAr = "على الحجر",
        ),
        MenuItem(
            id = "mbakbaka_chicken",
            nameAr = "مبكبكة دجاج",
            descriptionAr = "مكرونة مبكبكة بمرق الطماطم المتبّل مع الدجاج الطازج.",
            category = MenuCategory.CHICKEN,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(
                MenuVariant("half", "نص حبة", 22.0),
                MenuVariant("full", "حبة كاملة", 44.0),
            ),
            prepMinutes = 22,
            calories = 500,
        ),

        // ===== قسم اللحم (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "madghout_1000_hashi_us",
            nameAr = "مضغوط 1000 حاشي (رز أمريكي)",
            descriptionAr = "لحم حاشي بلدي طازج مع أرز أمريكي فاخر وبهارات مضغوط ألف الخاصة.",
            category = MenuCategory.MEAT,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("std", "نفر حاشي - رز أمريكي", 68.0),
            ),
            prepMinutes = 25,
            calories = 490,
            badgeAr = "ذبح يومي",
            featured = true,
        ),
        MenuItem(
            id = "madghout_hashi_mazza",
            nameAr = "مضغوط حاشي (رز مزة)",
            descriptionAr = "لحم حاشي بلدي ذبح يومي مع أرز مزة طويل الحبة.",
            category = MenuCategory.MEAT,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("std", "نفر حاشي - رز مزة", 68.0),
            ),
            prepMinutes = 25,
            calories = 490,
        ),
        MenuItem(
            id = "mbakbaka_hashi",
            nameAr = "مبكبكة لحم حاشي",
            descriptionAr = "مكرونة مبكبكة ساخنة بقطع لحم الحاشي البلدي والصوص الغني.",
            category = MenuCategory.MEAT,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("std", "نفر لحم حاشي", 68.0),
            ),
            prepMinutes = 25,
            calories = 540,
        ),

        // ===== قسم الحمام (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "hamam_mandi_pair",
            nameAr = "جوز حمام مندي",
            descriptionAr = "زوج حمام بلدي محمر في المندي يقدم مع أرز زعفراني نثري.",
            category = MenuCategory.PIGEON,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(
                MenuVariant("pair", "جوز حمام مندي", 58.0),
            ),
            prepMinutes = 25,
            calories = 840,
            badgeAr = "بلدي",
        ),
        MenuItem(
            id = "hamam_mandi_single",
            nameAr = "حبة حمام مندي",
            descriptionAr = "حبة حمام بلدي مندي طازجة مع أرز نثري فاخر.",
            category = MenuCategory.PIGEON,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(
                MenuVariant("single", "حبة حمام مندي", 30.0),
            ),
            prepMinutes = 25,
            calories = 420,
        ),
        MenuItem(
            id = "hamam_madghout_pair",
            nameAr = "جوز حمام مضغوط",
            descriptionAr = "زوج حمام بلدي مطهو تحت الضغط مع أرز مضغوط ألف المتبّل.",
            category = MenuCategory.PIGEON,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("pair", "جوز حمام مضغوط", 58.0),
            ),
            prepMinutes = 25,
            calories = 890,
        ),
        MenuItem(
            id = "hamam_madghout_single",
            nameAr = "حبة حمام مضغوط",
            descriptionAr = "حبة حمام بلدي مضغوط مع أرز متبل بالبهارات السعودية.",
            category = MenuCategory.PIGEON,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(
                MenuVariant("single", "حبة حمام مضغوط", 30.0),
            ),
            prepMinutes = 25,
            calories = 445,
        ),

        // ===== قسم الإيدامات (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "edam_mixed_veg",
            nameAr = "خضار مشكل",
            descriptionAr = "إدام خضار موسمية طازجة مطبوخة بصلصة الطماطم والبهارات.",
            category = MenuCategory.SIDES,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "طبق", 8.0)),
            prepMinutes = 8,
            calories = 272,
        ),
        MenuItem(
            id = "edam_bamya",
            nameAr = "بامية",
            descriptionAr = "إدام بامية طازجة مطهوة على نار هادئة.",
            category = MenuCategory.SIDES,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(MenuVariant("std", "طبق", 8.0)),
            prepMinutes = 8,
            calories = 280,
        ),
        MenuItem(
            id = "edam_musaqaa",
            nameAr = "مسقعة",
            descriptionAr = "إدام مسقعة باذنجان بالصوص الأحمر الشهي.",
            category = MenuCategory.SIDES,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(MenuVariant("std", "طبق", 8.0)),
            prepMinutes = 8,
            calories = 330,
        ),

        // ===== السلطات (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "salad_hot",
            nameAr = "سلطة حارة",
            descriptionAr = "دقوس طماطم حار طازج بالفلفل والثوم.",
            category = MenuCategory.SALADS,
            imageRes = R.drawable.img_hashi_madghout,
            variants = listOf(MenuVariant("std", "علبة", 3.0)),
            prepMinutes = 2,
            calories = 322,
        ),
        MenuItem(
            id = "salad_baladi",
            nameAr = "سلطة بلدي",
            descriptionAr = "سلطة خضار طازجة بالليمون وزيت الزيتون.",
            category = MenuCategory.SALADS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "علبة", 3.0)),
            prepMinutes = 2,
            calories = 230,
        ),
        MenuItem(
            id = "salad_cucumber_yogurt",
            nameAr = "سلطة خيار لبن",
            descriptionAr = "خيار مبشور مع لبن طازج بارد ونعناع.",
            category = MenuCategory.SALADS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "علبة", 4.0)),
            prepMinutes = 2,
            calories = 215,
        ),
        MenuItem(
            id = "salad_tahina",
            nameAr = "طحينة",
            descriptionAr = "صوص طحينة بالسمسم والليمون.",
            category = MenuCategory.SALADS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "علبة", 4.0)),
            prepMinutes = 2,
            calories = 180,
        ),

        // ===== قسم الحلا (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "kunafa_cheese",
            nameAr = "كنافة جبن",
            descriptionAr = "كنافة ساخنة مقرمشة محشوة بالجبن السائل والقطر.",
            category = MenuCategory.DESSERTS,
            imageRes = R.drawable.img_kunafa_sides,
            variants = listOf(MenuVariant("std", "حبة", 12.0)),
            prepMinutes = 10,
            calories = 420,
        ),
        MenuItem(
            id = "kunafa_nutella",
            nameAr = "كنافة نوتلا",
            descriptionAr = "كنافة مقرمشة غنية بالشوكولاتة النوتيلا.",
            category = MenuCategory.DESSERTS,
            imageRes = R.drawable.img_kunafa_sides,
            variants = listOf(MenuVariant("std", "حبة", 12.0)),
            prepMinutes = 10,
            calories = 480,
        ),
        MenuItem(
            id = "kunafa_qishta",
            nameAr = "كنافة قشطة",
            descriptionAr = "كنافة ذهبية محشوة بالقشطة الطازجة.",
            category = MenuCategory.DESSERTS,
            imageRes = R.drawable.img_kunafa_sides,
            variants = listOf(MenuVariant("std", "حبة", 8.0)),
            prepMinutes = 10,
            calories = 360,
            badgeAr = "الأوفر",
        ),

        // ===== المشروبات (الأسعار الرسمية من المنيو) =====
        MenuItem(
            id = "drink_citrus",
            nameAr = "حمضيات",
            descriptionAr = "مشروب حمضيات بارد.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(MenuVariant("std", "عبوة", 3.0)),
            prepMinutes = 1,
            calories = 150,
        ),
        MenuItem(
            id = "drink_sevenup",
            nameAr = "سفن أب",
            descriptionAr = "مشروب غازي بالليمون بارد.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(MenuVariant("std", "عبوة", 3.0)),
            prepMinutes = 1,
            calories = 140,
        ),
        MenuItem(
            id = "drink_pepsi",
            nameAr = "بيبسي",
            descriptionAr = "مشروب غازي بارد.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_hero_madghout,
            variants = listOf(MenuVariant("std", "عبوة", 3.0)),
            prepMinutes = 1,
            calories = 140,
        ),
        MenuItem(
            id = "drink_laban",
            nameAr = "لبن",
            descriptionAr = "لبن بارد طازج.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "عبوة", 3.0)),
            prepMinutes = 1,
            calories = 120,
        ),
        MenuItem(
            id = "drink_yogurt",
            nameAr = "زبادي",
            descriptionAr = "زبادي بارد طازج.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "علبة", 2.0)),
            prepMinutes = 1,
            calories = 110,
        ),
        MenuItem(
            id = "drink_water",
            nameAr = "مياه",
            descriptionAr = "مياه معدنية باردة.",
            category = MenuCategory.DRINKS,
            imageRes = R.drawable.img_chicken_madhbi,
            variants = listOf(MenuVariant("std", "عبوة", 1.0)),
            prepMinutes = 1,
            calories = 0,
        ),
    )

    fun branchById(id: String): Branch =
        branches.firstOrNull { it.id == id } ?: mainBranch

    fun calculateDeliveryFee(subtotal: Double): Double =
        if (subtotal <= 0.0 || subtotal >= FREE_DELIVERY_THRESHOLD_SAR) 0.0 else DELIVERY_FEE_SAR

    fun calculateVat(subtotal: Double, deliveryFee: Double): Double {
        val inclusiveTotal = subtotal + deliveryFee
        return roundMoney(inclusiveTotal * VAT_RATE / (1.0 + VAT_RATE))
    }

    fun calculateGrandTotal(subtotal: Double, deliveryFee: Double): Double =
        roundMoney(subtotal + deliveryFee)

    fun roundMoney(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0
}
