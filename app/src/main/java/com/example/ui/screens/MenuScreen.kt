package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.MenuVariant
import com.example.data.OrderStatus
import com.example.data.RestaurantCatalog
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    menuItems: List<MenuItem>,
    selectedBranch: Branch,
    deliveryRadiusKm: Double,
    selectedCategory: MenuCategory,
    searchQuery: String,
    cart: List<CartLine>,
    activeOrder: DeliveryOrder?,
    onCategorySelected: (MenuCategory) -> Unit,
    onSearchChanged: (String) -> Unit,
    onBranchSelected: (Branch) -> Unit,
    onAddToCart: (MenuItem, MenuVariant) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onOpenCart: () -> Unit,
    onOpenActiveOrder: (DeliveryOrder) -> Unit,
) {
    val context = LocalContext.current
    var itemForSheet by remember { mutableStateOf<MenuItem?>(null) }

    val filteredItems = remember(menuItems, selectedCategory, searchQuery) {
        menuItems.filter { item ->
            val matchCat = selectedCategory == MenuCategory.ALL || item.category == selectedCategory
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() || item.nameAr.contains(q, ignoreCase = true) ||
                item.descriptionAr.contains(q, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    val cartCount = cart.sumOf { it.qty }
    val cartSubtotal = cart.sumOf { it.lineTotal }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartCount > 0) 104.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Real Storefront Hero Banner
            item {
                RealBrandHeroBanner(
                    branch = selectedBranch,
                    deliveryRadiusKm = deliveryRadiusKm,
                    onOpenMap = {
                        if (selectedBranch.mapsUrl.isNotBlank()) {
                            WhatsAppAndGeoUtils.openUrl(context, selectedBranch.mapsUrl)
                        } else {
                            WhatsAppAndGeoUtils.openMaps(context, selectedBranch.lat, selectedBranch.lng, selectedBranch.nameAr)
                        }
                    },
                )
            }

            // Active order live tracking banner
            if (activeOrder != null && !activeOrder.parsedStatus.terminal()) {
                item {
                    ActiveOrderBanner(
                        order = activeOrder,
                        onClick = { onOpenActiveOrder(activeOrder) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text("ابحث: مضغوط، حاشي، حمام، مندي، مظبي...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChanged("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("menu_search_field"),
                )
            }

            // Category chips (matches real menu sections!)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(MenuCategory.entries) { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelected(cat) },
                            label = {
                                Text(
                                    text = cat.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.testTag("category_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            // Real Promo Poster Card (جديدنا: مضغوط العقبة) when viewing ALL or NEW_OFFERS
            if (selectedCategory == MenuCategory.ALL && searchQuery.isBlank()) {
                item {
                    AqabaPromoBanner(
                        onClick = { onCategorySelected(MenuCategory.NEW_OFFERS) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // Delivery Zone Info Strip around Dhahrat Laban
            if (selectedCategory == MenuCategory.ALL && searchQuery.isBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "التوصيل متاح لجميع أحياء الرياض",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "فروع جديدة قريباً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "يتم توجيه طلبك تلقائياً إلى أقرب فرع نشط (${selectedBranch.nameAr}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Section Title
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (selectedCategory == MenuCategory.ALL) "قائمة الطعام الكاملة" else selectedCategory.labelAr,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${filteredItems.size} صنف",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("لا توجد نتائج مطابقة للبحث", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val itemCartQty = cart.filter { it.item.id == item.id }.sumOf { it.qty }
                    MenuItemCard(
                        item = item,
                        qtyInCart = itemCartQty,
                        onCardClick = {
                            if (item.variants.size > 1) {
                                itemForSheet = item
                            } else {
                                onAddToCart(item, item.variants.first())
                            }
                        },
                        onQuickAdd = {
                            if (item.variants.size > 1) {
                                itemForSheet = item
                            } else {
                                onAddToCart(item, item.variants.first())
                            }
                        },
                        onDecrement = {
                            val firstLine = cart.lastOrNull { it.item.id == item.id }
                            if (firstLine != null) onUpdateCartQty(firstLine.lineKey, -1)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        // Floating Cart Summary Bar
        AnimatedVisibility(
            visible = cartCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                onClick = onOpenCart,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("floating_cart_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = SaffronBright,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$cartCount",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF2B1300),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "عرض السلة وإتمام الطلب",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                            Text(
                                text = if (cartSubtotal >= RestaurantCatalog.FREE_DELIVERY_THRESHOLD_SAR) {
                                    "توصيل مجاني مفعّل! • شامل الضريبة"
                                } else {
                                    "الأسعار شاملة الضريبة • التوصيل 10 ر.س"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = WhatsAppAndGeoUtils.formatSar(cartSubtotal),
                            style = MaterialTheme.typography.titleMedium,
                            color = SaffronBright,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.ShoppingBag,
                            contentDescription = "السلة",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }

    val sheetItem = itemForSheet
    if (sheetItem != null) {
        var selectedVariant by remember(sheetItem.id) { mutableStateOf(sheetItem.variants.first()) }
        val previewPainter = if (LocalInspectionMode.current) painterResource(sheetItem.imageRes) else null

        ModalBottomSheet(
            onDismissRequest = { itemForSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                MenuItemAsyncImage(
                    item = sheetItem,
                    contentDescription = sheetItem.nameAr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(Modifier.height(14.dp))
                Text(sheetItem.nameAr, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    sheetItem.descriptionAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Text("اختر الحجم", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                sheetItem.variants.forEach { variant ->
                    val chosen = variant.id == selectedVariant.id
                    Surface(
                        onClick = { selectedVariant = variant },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = chosen, onClick = { selectedVariant = variant })
                                Text(variant.labelAr, style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(
                                WhatsAppAndGeoUtils.formatSar(variant.priceSar),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        onAddToCart(sheetItem, selectedVariant)
                        itemForSheet = null
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("variant_add_button"),
                ) {
                    Text(
                        "أضف إلى السلة • ${WhatsAppAndGeoUtils.formatSar(selectedVariant.priceSar)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RealBrandHeroBanner(
    branch: Branch,
    deliveryRadiusKm: Double,
    onOpenMap: () -> Unit,
) {
    val previewStore = if (LocalInspectionMode.current) painterResource(R.drawable.img_storefront) else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10.2f),
    ) {
        AsyncImage(
            model = R.drawable.img_storefront,
            contentDescription = RestaurantCatalog.BRAND_NAME_AR,
            placeholder = previewStore,
            error = previewStore,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.55f),
                        0.50f to CrimsonDeep.copy(alpha = 0.40f),
                        1.0f to CrimsonDeep.copy(alpha = 0.96f),
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenMap,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, SaffronBright.copy(alpha = 0.75f)),
                    modifier = Modifier.testTag("open_branch_map_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = "موقع الفرع",
                            tint = SaffronBright,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "ظهرة لبن • شارع ينبع",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = SaffronBright,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = "مفتوح الآن",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Column {
                Text(
                    text = RestaurantCatalog.BRAND_NAME_AR,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
                Text(
                    text = RestaurantCatalog.BRAND_TAGLINE_AR,
                    style = MaterialTheme.typography.labelLarge,
                    color = SaffronBright,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronBright, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("4.8", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("25-35 دقيقة", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = SaffronBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("جميع أحياء الرياض", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun AqabaPromoBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val previewPromo = if (LocalInspectionMode.current) painterResource(R.drawable.img_promo_aqaba) else null
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF6B1418),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("promo_aqaba_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = R.drawable.img_promo_aqaba,
                contentDescription = "جديدنا مضغوط العقبة",
                placeholder = previewPromo,
                error = previewPromo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(shape = RoundedCornerShape(50), color = SaffronBright) {
                    Text(
                        "جديدنا 🔥",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF2B1300),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "مضغوط العقبة (حاشي & دجاج)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "حاشي أرز أبو كأس أبيض 68 ر.س • دجاج أرز أمريكي من 22 ر.س",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
private fun ActiveOrderBanner(
    order: DeliveryOrder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_order_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = SaffronGold,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.DeliveryDining,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "طلبك ${order.orderNumber} • ${order.parsedStatus.labelAr}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (order.parsedStatus == OrderStatus.OUT_FOR_DELIVERY) {
                        "المندوب في الطريق إليك — الوصول خلال ${order.etaMinutes} دقيقة"
                    } else {
                        "اضغط لمتابعة حالة المطبخ والفاتورة الضريبية"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            Text(
                text = "تتبع",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    qtyInCart: Int,
    onCardClick: () -> Unit,
    onQuickAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(item.imageRes) else null

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("menu_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(100.dp)) {
                MenuItemAsyncImage(
                    item = item,
                    contentDescription = item.nameAr,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp)),
                )
                if (item.badgeAr != null) {
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 10.dp, topStart = 14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Text(
                            text = item.badgeAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.nameAr,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${item.calories} سعرة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "• ${item.prepMinutes} د",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val basePrice = item.variants.first().priceSar
                    Text(
                        text = if (item.variants.size > 1) {
                            "يبدأ من ${WhatsAppAndGeoUtils.formatSar(basePrice)}"
                        } else {
                            WhatsAppAndGeoUtils.formatSar(basePrice)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )

                    if (qtyInCart > 0 && item.variants.size == 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onDecrement) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = "إنقاص",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Text("$qtyInCart", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = onQuickAdd) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "زيادة",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onQuickAdd,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (item.variants.size > 1) "خيارات" else "إضافة",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
