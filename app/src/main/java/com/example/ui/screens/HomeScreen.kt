package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Branch
import com.example.data.CartLine
import com.example.data.DeliveryOrder
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.RestaurantCatalog
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.HerbGreen
import com.example.ui.theme.OnGreenContainer
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold

private data class HeroOfferSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val cta: String,
    val imageRes: Int,
    val targetCategory: MenuCategory,
)

private data class CategoryTile(
    val category: MenuCategory,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
)

@Composable
fun HomeScreen(
    menuItems: List<MenuItem>,
    selectedBranch: Branch,
    customerAddressLabel: String,
    cart: List<CartLine>,
    activeOrder: DeliveryOrder?,
    onOpenCategory: (MenuCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onQuickAdd: (MenuItem) -> Unit,
    onOpenCart: () -> Unit,
    onOpenActiveOrder: (DeliveryOrder) -> Unit,
    onOpenLocationSettings: () -> Unit,
) {
    val heroSlides = remember {
        listOf(
            HeroOfferSlide(
                badge = "جديدنا في مضغوط ألف",
                title = "مضغوط العقبة وصل!",
                subtitle = "حاشي بلدي بأرز أبو كأس الأبيض أو دجاج طازج بأرز أمريكي نثري مع الدقوس.",
                cta = "اطلب الآن",
                imageRes = R.drawable.img_promo_aqaba,
                targetCategory = MenuCategory.NEW_OFFERS,
            ),
            HeroOfferSlide(
                badge = "عرض التوصيل",
                title = "توصيل مجاني فوق 120 ر.س",
                subtitle = "جهّز عزيمتك من مضغوط ألف واستمتع بتوصيل ساخن ومجاني إلى باب بيتك.",
                cta = "استعرض المنيو",
                imageRes = R.drawable.img_hero_madghout,
                targetCategory = MenuCategory.ALL,
            ),
            HeroOfferSlide(
                badge = "الأكثر مبيعاً",
                title = "ولائم الحاشي والحمام البلدي",
                subtitle = "ذبح يومي طازج مطهو تحت الضغط على أصوله مع بهاراتنا السعودية الأصيلة.",
                cta = "قسم اللحم",
                imageRes = R.drawable.img_hashi_madghout,
                targetCategory = MenuCategory.MEAT,
            ),
        )
    }

    val categoryTiles = remember {
        listOf(
            CategoryTile(MenuCategory.NEW_OFFERS, "جديدنا", Icons.Rounded.LocalOffer, Color(0xFFD81B5A), Color(0xFFFFE4EC)),
            CategoryTile(MenuCategory.CHICKEN, "الدجاج", Icons.Rounded.LocalFireDepartment, Color(0xFFC2410C), Color(0xFFFFEDD5)),
            CategoryTile(MenuCategory.MEAT, "اللحم", Icons.Rounded.DinnerDining, Color(0xFF8C123B), Color(0xFFFCE7F3)),
            CategoryTile(MenuCategory.PIGEON, "الحمام", Icons.Rounded.Restaurant, Color(0xFF704A00), Color(0xFFFFF3CC)),
            CategoryTile(MenuCategory.SIDES, "الإيدامات", Icons.Rounded.Eco, Color(0xFF15803D), Color(0xFFDCFCE7)),
            CategoryTile(MenuCategory.SALADS, "السلطات", Icons.Rounded.Eco, Color(0xFF0F766E), Color(0xFFCCFBF1)),
            CategoryTile(MenuCategory.DESSERTS, "الحلا", Icons.Rounded.Cake, Color(0xFFB45309), Color(0xFFFEF3C7)),
            CategoryTile(MenuCategory.DRINKS, "المشروبات", Icons.Rounded.LocalDrink, Color(0xFF1D4ED8), Color(0xFFDBEAFE)),
        )
    }

    val bestSellers = remember(menuItems) {
        val preferred = menuItems.filter { it.featured || !it.badgeAr.isNullOrBlank() }
        (if (preferred.size >= 4) preferred else menuItems).take(6)
    }

    val curatedOffers = remember(menuItems) {
        val preferredIds = setOf("madghout_abu_dama", "madhbi_chicken", "mandi_chicken", "kunafa_qishta")
        val curated = menuItems.filter { it.id in preferredIds }
        if (curated.isNotEmpty()) curated else menuItems.drop(2).take(4)
    }

    val totalItems = cart.sumOf { it.qty }
    val totalCartPrice = cart.sumOf { it.lineTotal }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cart.isNotEmpty()) 96.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Sleek HungerStation/Keeta-style dark signage header
            item {
                BrandHomeHeader(
                    customerAddressLabel = customerAddressLabel,
                    onOpenLocation = onOpenLocationSettings,
                    onOpenSearch = onOpenSearch,
                )
            }

            // Active order live strip
            if (activeOrder != null) {
                item {
                    Surface(
                        onClick = { onOpenActiveOrder(activeOrder) },
                        shape = RoundedCornerShape(18.dp),
                        color = CrimsonDeep,
                        border = BorderStroke(1.dp, SaffronBright.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_active_order_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SaffronBright,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DeliveryDining, null, tint = Color(0xFF1A1014), modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "طلبك ${activeOrder.orderNumber} • ${activeOrder.parsedStatus.labelAr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "الوقت المتوقع للوصول: ${activeOrder.etaMinutes} دقيقة — اضغط للتتبع المباشر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronBright,
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Hero Marketing Carousel
            item {
                val pagerState = rememberPagerState(pageCount = { heroSlides.size })
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val slide = heroSlides[page]
                        val preview = if (LocalInspectionMode.current) painterResource(slide.imageRes) else null

                        Card(
                            onClick = { onOpenCategory(slide.targetCategory) },
                            shape = RoundedCornerShape(22.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9.2f)
                                .testTag("hero_banner_$page"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = slide.imageRes,
                                    contentDescription = slide.title,
                                    placeholder = preview,
                                    error = preview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF140B0E).copy(alpha = 0.88f),
                                                    Color(0xFF1F0C13).copy(alpha = 0.65f),
                                                    Color.Transparent,
                                                )
                                            )
                                        ),
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(18.dp)
                                        .fillMaxWidth(0.76f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SaffronBright,
                                    ) {
                                        Text(
                                            text = slide.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF1A1014),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = slide.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                    )
                                    Text(
                                        text = slide.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CrimsonPrimary,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = slide.cta,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        repeat(heroSlides.size) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(if (active) 22.dp else 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (active) CrimsonPrimary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    ),
                            )
                        }
                    }
                }
            }

            // Trust / Marketing Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TrustChip(Icons.Rounded.Star, "4.8 تقييم", SaffronGold, Modifier.weight(1f))
                    TrustChip(Icons.Rounded.Schedule, "20 - 35 د", CrimsonPrimary, Modifier.weight(1f))
                    TrustChip(Icons.Rounded.Verified, "طازج يومياً", HerbGreen, Modifier.weight(1f))
                }
            }

            // Quick Categories
            item {
                SectionHeaderRow(
                    title = "تصفح الأقسام",
                    actionLabel = "المنيو الكامل",
                    onAction = { onOpenCategory(MenuCategory.ALL) },
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(categoryTiles, key = { it.category.name }) { tile ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenCategory(tile.category) }
                                .padding(vertical = 4.dp)
                                .testTag("home_cat_${tile.category.name.lowercase()}"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = tile.bg,
                                border = BorderStroke(1.dp, tile.tint.copy(alpha = 0.2f)),
                                modifier = Modifier.size(62.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        tile.icon,
                                        contentDescription = tile.label,
                                        tint = tile.tint,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Best Sellers Horizontal Row
            item {
                SectionHeaderRow(
                    title = "الأكثر طلباً",
                    actionLabel = "عرض الكل",
                    onAction = { onOpenCategory(MenuCategory.ALL) },
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(bestSellers, key = { it.id }) { item ->
                        BestSellerCard(
                            item = item,
                            onAdd = { onQuickAdd(item) },
                            onOpen = { onOpenCategory(item.category) },
                        )
                    }
                }
            }

            // Free Delivery Promo Strip
            item {
                Surface(
                    onClick = { onOpenCategory(MenuCategory.NEW_OFFERS) },
                    shape = RoundedCornerShape(18.dp),
                    color = GreenContainer,
                    border = BorderStroke(1.dp, HerbGreen.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = CircleShape, color = HerbGreen, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.LocalOffer, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "توصيل مجاني على طلبات 120 ر.س فأكثر",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnGreenContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "يشمل جميع أحياء الرياض • التوجيه تلقائياً لأقرب فرع نشط",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGreenContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Curated Offers Vertical List
            item {
                SectionHeaderRow(
                    title = "عروض واختيارات مضغوط ألف",
                    actionLabel = "كل الأصناف",
                    onAction = { onOpenCategory(MenuCategory.CHICKEN) },
                )
            }
            items(curatedOffers, key = { it.id }) { item ->
                CuratedDishRow(
                    item = item,
                    onAdd = { onQuickAdd(item) },
                    onOpen = { onOpenCategory(item.category) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Brand Storefront Footer Card
            item {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_storefront) else null
                Card(
                    onClick = { onOpenCategory(MenuCategory.ALL) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        AsyncImage(
                            model = R.drawable.img_storefront,
                            contentDescription = RestaurantCatalog.BRAND_NAME_AR,
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.25f), Color(0xFF1A1014).copy(alpha = 0.92f))
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Text(
                                "${RestaurantCatalog.BRAND_NAME_AR} • ${selectedBranch.districtAr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "أوقات العمل: ${selectedBranch.hoursAr} • ${RestaurantCatalog.BRAND_SLOGAN_AR}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronBright,
                            )
                        }
                    }
                }
            }
        }

        // Floating Cart Summary Bar
        AnimatedVisibility(
            visible = cart.isNotEmpty(),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                onClick = onOpenCart,
                shape = RoundedCornerShape(18.dp),
                color = CrimsonPrimary,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("home_cart_bar"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = SaffronBright) {
                            Text(
                                "$totalItems",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1A1014),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Rounded.ShoppingBag, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "إتمام الطلب",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        WhatsAppAndGeoUtils.formatSar(totalCartPrice),
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHomeHeader(
    customerAddressLabel: String,
    onOpenLocation: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_madghout_logo) else null

    Surface(
        color = CrimsonDeep,
        shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF110B0D), CrimsonDeep, Color(0xFF2E0D19)))
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenLocation)
                        .padding(vertical = 4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, SaffronBright),
                        color = Color(0xFF0E0B0B),
                        modifier = Modifier.size(width = 58.dp, height = 46.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_madghout_logo,
                            contentDescription = RestaurantCatalog.BRAND_NAME_AR,
                            placeholder = previewLogo,
                            error = previewLogo,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(11.dp)),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, null, tint = SaffronBright, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                "التوصيل إلى • $customerAddressLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                        }
                        Text(
                            RestaurantCatalog.BRAND_NAME_AR,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonPrimary.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("التغطية", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text("الرياض", style = MaterialTheme.typography.labelLarge, color = SaffronBright, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Search shortcut bar jumping directly to Menu search
            Surface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_search_shortcut"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "بحث", tint = CrimsonPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "ابحث عن مضغوط العقبة، حاشي، حمام، مندي...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF695A5F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustChip(icon: ImageVector, text: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Surface(
            onClick = onAction,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(3.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun BestSellerCard(
    item: MenuItem,
    onAdd: () -> Unit,
    onOpen: () -> Unit,
) {
    val startingPrice = item.variants.minOf { it.priceSar }

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .width(196.dp)
            .testTag("home_best_seller_${item.id}"),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                MenuItemAsyncImage(
                    item = item,
                    contentDescription = item.nameAr,
                    modifier = Modifier.fillMaxSize(),
                )
                if (!item.badgeAr.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CrimsonPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            item.badgeAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = SaffronBright, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${item.prepMinutes} د", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.nameAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.calories} سعرة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        WhatsAppAndGeoUtils.formatSar(startingPrice),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onAdd) {
                        Surface(
                            shape = CircleShape,
                            color = CrimsonPrimary,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "إضافة ${item.nameAr}", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CuratedDishRow(
    item: MenuItem,
    onAdd: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startingPrice = item.variants.minOf { it.priceSar }

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MenuItemAsyncImage(
                item = item,
                contentDescription = item.nameAr,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    item.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "يبدأ من ${WhatsAppAndGeoUtils.formatSar(startingPrice)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            IconButton(onClick = onAdd) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
