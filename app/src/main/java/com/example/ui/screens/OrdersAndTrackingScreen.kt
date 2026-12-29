package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryOrder
import com.example.data.OrderStatus
import com.example.data.RestaurantCatalog
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.UiState
import com.example.ui.theme.BlueContainer
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.HerbGreen
import com.example.ui.theme.OnBlueContainer
import com.example.ui.theme.OnGreenContainer
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WhatsAppGreen
import java.util.Locale

@Composable
fun OrdersAndTrackingScreen(
    ordersState: UiState<List<DeliveryOrder>>,
    activeOrderId: String?,
    onSelectOrder: (String?) -> Unit,
    onWhatsAppSent: (DeliveryOrder) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitRating: (String, Int, String, List<String>) -> Unit,
    onGoToMenu: () -> Unit,
) {
    when (ordersState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(ordersState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        }
        is UiState.Success -> {
            val orders = ordersState.data
            val selected = orders.firstOrNull { it.id == activeOrderId }

            if (selected != null) {
                BackHandler { onSelectOrder(null) }
                OrderTrackingDetailView(
                    order = selected,
                    onBack = { onSelectOrder(null) },
                    onWhatsAppSent = { onWhatsAppSent(selected) },
                    onCancelOrder = { onCancelOrder(selected.id) },
                    onSubmitRating = { stars, comment, tags ->
                        onSubmitRating(selected.id, stars, comment, tags)
                    },
                )
            } else {
                OrdersListView(
                    orders = orders,
                    onSelectOrder = { onSelectOrder(it.id) },
                    onGoToMenu = onGoToMenu,
                )
            }
        }
    }
}

@Composable
private fun OrdersListView(
    orders: List<DeliveryOrder>,
    onSelectOrder: (DeliveryOrder) -> Unit,
    onGoToMenu: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("طلباتي والفواتير", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                "تتبع حالة طلباتك لحظياً، اعرض الفاتورة الضريبية، وقيّم الخدمة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (orders.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("لا توجد طلبات حتى الآن", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "اطلب وجبتك الأولى من منيو مضغوط ألف لتظهر هنا مع الفاتورة والتتبع.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onGoToMenu, shape = RoundedCornerShape(14.dp)) {
                        Text("تصفح المنيو الآن")
                    }
                }
            }
        } else {
            items(orders, key = { it.id }) { order ->
                OrderSummaryCard(order = order, onClick = { onSelectOrder(order) })
            }
        }
    }
}

@Composable
private fun OrderSummaryCard(order: DeliveryOrder, onClick: () -> Unit) {
    val status = order.parsedStatus
    val (bg, fg) = statusBadgeColors(status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.orderNumber}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(50), color = bg) {
                    Text(
                        text = status.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "${order.branchName} • ${order.items.sumOf { it.qty }} أصناف • ${order.parsedChannel.labelAr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = order.items.joinToString("، ") { "${it.qty}× ${it.name}" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
            )
            if (status == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
                Text(
                    text = "السبب: ${order.cancelReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = WhatsAppAndGeoUtils.formatSar(order.total),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (order.alreadyRated) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${order.ratingStars}/5", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Text(
                        text = when (status) {
                            OrderStatus.DELIVERED -> "قيّم الخدمة والفاتورة ←"
                            OrderStatus.CANCELLED -> "عرض التفاصيل ←"
                            else -> "التتبع والفاتورة ←"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderTrackingDetailView(
    order: DeliveryOrder,
    onBack: () -> Unit,
    onWhatsAppSent: () -> Unit,
    onCancelOrder: () -> Unit,
    onSubmitRating: (Int, String, List<String>) -> Unit,
) {
    val context = LocalContext.current
    var showInvoice by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    val status = order.parsedStatus
    val branch = RestaurantCatalog.branchById(order.branchId)
    val distance = WhatsAppAndGeoUtils.distanceKm(order.driverLat, order.driverLng, order.customerLat, order.customerLng)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text("طلب ${order.orderNumber}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            order.invoiceNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showInvoice = !showInvoice },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("toggle_invoice_button"),
                ) {
                    Icon(
                        if (showInvoice) Icons.Rounded.TrackChanges else Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (showInvoice) "التتبع" else "الفاتورة")
                }
            }
        }

        if (showInvoice) {
            item {
                SaudiTaxInvoiceCard(order = order, onWhatsAppSent = onWhatsAppSent)
            }
        } else {
            // Live Courier Map
            item {
                LiveCourierMapCard(
                    branchName = branch.nameAr,
                    customerAddress = order.addressText,
                    progress = order.driverProgress.toFloat().coerceIn(0f, 1f),
                    etaMinutes = order.etaMinutes,
                    distanceKm = distance,
                    status = status,
                )
            }

            // Progress Timeline
            item {
                StatusTimelineCard(status = status)
            }

            // Courier Card (shown once assigned or out for delivery)
            if (order.driverName.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.DeliveryDining,
                                        contentDescription = null,
                                        tint = SaffronGold,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مندوب التوصيل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(order.driverName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "المسافة المتبقية: ${String.format(Locale.US, "%.1f", distance)} كم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                WhatsAppAndGeoUtils.openDialer(context, order.driverPhone)
                            }) {
                                Surface(
                                    shape = CircleShape,
                                    color = GreenContainer,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Call, contentDescription = "اتصال بالمندوب", tint = HerbGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (status == OrderStatus.CANCELLED) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Cancel, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "تم إلغاء / رفض الطلب",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    order.cancelReason ?: "تم إلغاء الطلب.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Live Tracking URL CTA (added by Admin per order)
            if (status != OrderStatus.CANCELLED && order.driverTrackingUrl.isNotBlank()) {
                item {
                    Button(
                        onClick = { WhatsAppAndGeoUtils.openUrl(context, order.driverTrackingUrl) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HerbGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_live_driver_link_button"),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "تتبع موقع المندوب المباشر على الخريطة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (status == OrderStatus.OUT_FOR_DELIVERY) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BlueContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.DeliveryDining, null, tint = OnBlueContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "سيظهر رابط التتبع المباشر هنا بمجرد إرفاقه من إدارة المطعم.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnBlueContainer,
                            )
                        }
                    }
                }
            }

            // Customer cancellation (allowed ONLY before OUT_FOR_DELIVERY)
            if (order.canCustomerCancel) {
                item {
                    OutlinedButton(
                        onClick = { showCancelConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("customer_cancel_order_button"),
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "إلغاء / حذف الطلب",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (status == OrderStatus.OUT_FOR_DELIVERY) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "لا يمكن إلغاء الطلب بعد بدء التوصيل.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Service Rating Card (enabled once Delivered!)
            if (status == OrderStatus.DELIVERED) {
                item {
                    ServiceRatingCard(
                        order = order,
                        onSubmit = onSubmitRating,
                    )
                }
            }

            // Compact Invoice Summary Preview
            item {
                SaudiTaxInvoiceCard(order = order, onWhatsAppSent = onWhatsAppSent)
            }
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("إلغاء الطلب ${order.orderNumber}") },
            text = { Text("هل أنت متأكد من رغبتك في إلغاء هذا الطلب وحذفه من قائمة التجهيز؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelOrder()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_customer_cancel_button"),
                ) {
                    Text("نعم، إلغاء الطلب")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("تراجع")
                }
            },
        )
    }
}

@Composable
fun LiveCourierMapCard(
    branchName: String,
    customerAddress: String,
    progress: Float,
    etaMinutes: Long,
    distanceKm: Double,
    status: OrderStatus,
    destinationLabel: String = "موقع العميل",
) {
    val pulse by rememberInfiniteTransition(label = "courierPulse").animateFloat(
        initialValue = 0.7f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulseScale",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFEDE6DA), Color(0xFFF6F1E9), Color(0xFFE7DFD3))
                        )
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle Riyadh street grid
                    val gridColor = Color(0xFFD5C8B8)
                    for (i in 1..6) {
                        drawLine(gridColor, Offset(0f, h * i / 7f), Offset(w, h * i / 7f), strokeWidth = 2f)
                        drawLine(gridColor, Offset(w * i / 7f, 0f), Offset(w * i / 7f, h), strokeWidth = 2f)
                    }
                    // Main highway diagonal
                    drawLine(Color.White, Offset(0f, h * 0.78f), Offset(w, h * 0.22f), strokeWidth = 14f)
                    drawLine(Color.White, Offset(w * 0.2f, 0f), Offset(w * 0.85f, h), strokeWidth = 10f)

                    val start = Offset(w * 0.16f, h * 0.72f)
                    val end = Offset(w * 0.84f, h * 0.26f)
                    val riderPos = Offset(
                        x = start.x + (end.x - start.x) * progress,
                        y = start.y + (end.y - start.y) * progress,
                    )

                    // Planned dashed route
                    drawLine(
                        color = Color(0xFF8C7B70),
                        start = start,
                        end = end,
                        strokeWidth = 8f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)),
                    )
                    // Completed route
                    drawLine(
                        color = Color(0xFF7A1C1C),
                        start = start,
                        end = riderPos,
                        strokeWidth = 9f,
                        cap = StrokeCap.Round,
                    )

                    // Branch marker
                    drawCircle(Color(0xFF7A1C1C), radius = 16f, center = start)
                    drawCircle(Color.White, radius = 7f, center = start)

                    // Customer home marker
                    drawCircle(Color(0xFF15803D), radius = 16f, center = end)
                    drawCircle(Color.White, radius = 7f, center = end)

                    // Pulsing live courier beacon
                    drawCircle(Color(0xFFD97706).copy(alpha = 0.28f), radius = 26f * pulse, center = riderPos)
                    drawCircle(Color(0xFFD97706), radius = 17f, center = riderPos)
                    drawCircle(Color.White, radius = 6f, center = riderPos)
                }

                // Floating top status pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = when (status) {
                            OrderStatus.DELIVERED -> "تم الوصول إلى موقعك ✓"
                            OrderStatus.CANCELLED -> "تم إلغاء الطلب"
                            else -> "الوقت المتوقع: $etaMinutes دقيقة"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                // Legend pills at bottom
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.92f)) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(branchName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F1613))
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.92f)) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Home, null, tint = HerbGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(destinationLabel, style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F1613))
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = status.labelAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "الوجهة: $customerAddress • (${String.format(Locale.US, "%.1f", distanceKm)} كم)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun StatusTimelineCard(status: OrderStatus) {
    val steps = listOf(
        OrderStatus.NEW to "تم استلام الطلب في المطعم وإصدار الفاتورة",
        OrderStatus.PREPARING to "جاري تجهيز الوجبة طازجة في المطبخ",
        OrderStatus.READY to "تم التغليف والطلب جاهز للمندوب",
        OrderStatus.OUT_FOR_DELIVERY to "انطلق المندوب في طريقه إليك",
        OrderStatus.DELIVERED to "تم تسليم الطلب بنجاح — بالعافية!",
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("مراحل تنفيذ الطلب", style = MaterialTheme.typography.titleMedium)
            steps.forEach { (step, desc) ->
                val done = status.stepIndex >= step.stepIndex && status != OrderStatus.CANCELLED
                val current = status == step
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            current -> SaffronGold
                            done -> HerbGreen
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (done) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            step.labelAr,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (done || current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold,
                        )
                        Text(
                            desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceRatingCard(
    order: DeliveryOrder,
    onSubmit: (Int, String, List<String>) -> Unit,
) {
    if (order.alreadyRated) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = GreenContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("شكراً لتقييمك خدمة مضغوط ألف!", style = MaterialTheme.typography.titleMedium, color = OnGreenContainer)
                Spacer(Modifier.height(6.dp))
                Row {
                    repeat(5) { idx ->
                        Icon(
                            if (idx < (order.ratingStars ?: 0L)) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                if (!order.ratingComment.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(order.ratingComment, style = MaterialTheme.typography.bodyMedium, color = OnGreenContainer)
                }
            }
        }
        return
    }

    var stars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val selectedTags = remember { mutableStateListOf<String>() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_rating_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("قيّم تجربتك مع مطعم مضغوط ألف", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { s ->
                    IconButton(onClick = { stars = s }) {
                        Icon(
                            imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "تقييم $s نجوم",
                            tint = SaffronBright,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RestaurantCatalog.ratingTags.forEach { tag ->
                    val chosen = tag in selectedTags
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            if (chosen) selectedTags.remove(tag) else selectedTags.add(tag)
                        },
                        label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("رأيك يهمنا (اختياري)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSubmit(stars, comment, selectedTags.toList()) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_rating_button"),
            ) {
                Text("إرسال التقييم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun statusBadgeColors(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.NEW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    OrderStatus.PREPARING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    OrderStatus.READY -> BlueContainer to OnBlueContainer
    OrderStatus.OUT_FOR_DELIVERY -> BlueContainer to OnBlueContainer
    OrderStatus.DELIVERED -> GreenContainer to OnGreenContainer
    OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
}
