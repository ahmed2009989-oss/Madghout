package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.Branch
import com.example.data.CartLine
import com.example.data.DeliveryOrder
import com.example.data.DispatchChannel
import com.example.data.PaymentMethod
import com.example.data.RestaurantCatalog
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.CheckoutDraft
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import java.util.Locale

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    cart: List<CartLine>,
    selectedBranch: Branch,
    draft: CheckoutDraft,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onDraftChange: ((CheckoutDraft) -> CheckoutDraft) -> Unit,
    onGpsCaptured: (Double, Double, String?) -> Unit,
    onSubmitOrder: (DispatchChannel, (DeliveryOrder) -> Unit) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var locating by remember { mutableStateOf(false) }

    val fusedClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun applyResolvedLocation(lat: Double, lng: Double) {
        scope.launch {
            val geocoded = WhatsAppAndGeoUtils.reverseGeocodeAddress(context, lat, lng)
            locating = false
            onGpsCaptured(lat, lng, geocoded)
        }
    }

    fun fetchLocation() {
        locating = true
        val cts = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { currentLoc ->
                if (currentLoc != null) {
                    applyResolvedLocation(currentLoc.latitude, currentLoc.longitude)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                applyResolvedLocation(lastLoc.latitude, lastLoc.longitude)
                            } else {
                                locating = false
                                onMessage("تعذّر قراءة GPS الآن — يمكنك كتابة عنوانك في الرياض يدوياً")
                            }
                        }
                        .addOnFailureListener {
                            locating = false
                            onMessage("تعذّر قراءة GPS الآن — يمكنك كتابة عنوانك في الرياض يدوياً")
                        }
                }
            }
            .addOnFailureListener {
                locating = false
                onMessage("تعذّر قراءة GPS الآن — يمكنك كتابة عنوانك في الرياض يدوياً")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocation()
        } else {
            onMessage("يرجى السماح بصلاحية الموقع لتحديد عنوان التوصيل تلقائياً")
        }
    }

    val subtotal = RestaurantCatalog.roundMoney(cart.sumOf { it.lineTotal })
    val deliveryFee = RestaurantCatalog.calculateDeliveryFee(subtotal)
    val vatAmount = RestaurantCatalog.calculateVat(subtotal, deliveryFee)
    val grandTotal = RestaurantCatalog.calculateGrandTotal(subtotal, deliveryFee)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("سلة الطلبات وإتمام الطلب", style = MaterialTheme.typography.headlineMedium)
                if (cart.isNotEmpty()) {
                    IconButton(onClick = onClearCart) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "إفراغ السلة",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (cart.isEmpty()) {
                Text(
                    "السلة فارغة حالياً، أضف أصنافاً من قائمة مضغوط ألف.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            // Cart lines
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cart.forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.item.nameAr, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${line.variant.labelAr} • ${WhatsAppAndGeoUtils.formatSar(line.lineTotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQty(line.lineKey, -1) }) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text("${line.qty}", style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onUpdateQty(line.lineKey, 1) }) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Add, contentDescription = "زيادة", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // All-Riyadh Delivery & Nearest Active Branch info
            val nearestBranch = WhatsAppAndGeoUtils.nearestBranch(draft.lat, draft.lng)
            val customerDist = WhatsAppAndGeoUtils.distanceKm(nearestBranch.lat, nearestBranch.lng, draft.lat, draft.lng)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "التوصيل متاح لجميع أحياء الرياض",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "أقرب فرع نشط لطلبك: ${nearestBranch.nameAr} • ${String.format(Locale.US, "%.1f", customerDist)} كم",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Customer details
            Text("بيانات العميل والموقع", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = draft.customerName,
                onValueChange = { v -> onDraftChange { it.copy(customerName = v) } },
                label = { Text("الاسم الكامل *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_name_field"),
            )

            OutlinedTextField(
                value = draft.customerPhone,
                onValueChange = { v -> onDraftChange { it.copy(customerPhone = v) } },
                label = { Text("رقم الجوال (05xxxxxxxx) *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_phone_field"),
            )

            OutlinedTextField(
                value = draft.addressText,
                onValueChange = { v -> onDraftChange { it.copy(addressText = v) } },
                label = { Text("العنوان التفصيلي (الحي، الشارع، المبنى) *") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_field"),
            )

            OutlinedButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) {
                        fetchLocation()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gps_locate_button"),
            ) {
                if (locating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        if (draft.gpsCaptured) Icons.Rounded.CheckCircle else Icons.Rounded.MyLocation,
                        contentDescription = "تحديد الموقع",
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (draft.gpsCaptured) {
                            "تم تحديد الموقع (${String.format(Locale.US, "%.4f, %.4f", draft.lat, draft.lng)})"
                        } else {
                            "تحديد موقعي الحالي بالـ GPS وأقرب فرع"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { v -> onDraftChange { it.copy(notes = v) } },
                label = { Text("ملاحظات للمطبخ أو المندوب (اختياري)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Payment method (Cash or Mada card ONLY — collected upon delivery)
            Text("طريقة الدفع عند التوصيل", style = MaterialTheme.typography.titleMedium)
            Text(
                "حدد الطريقة المناسبة لك وسيتم تحصيل المبلغ عند استلام الطلب من المندوب.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = draft.paymentMethod == method
                    val icon = if (method == PaymentMethod.CASH) Icons.Rounded.Payments else Icons.Rounded.CreditCard
                    val title = if (method == PaymentMethod.CASH) "نقداً" else "شبكة (مدى)"
                    Surface(
                        onClick = { onDraftChange { it.copy(paymentMethod = method) } },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("payment_${method.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = method.labelAr,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "عند التوصيل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Invoice preview breakdown (Menu prices include 15% VAT)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SummaryRow("المجموع الفرعي (شامل الضريبة)", WhatsAppAndGeoUtils.formatSar(subtotal))
                    SummaryRow(
                        "رسوم التوصيل",
                        if (deliveryFee == 0.0) "مجاني" else WhatsAppAndGeoUtils.formatSar(deliveryFee),
                    )
                    SummaryRow("منها ضريبة القيمة المضافة (15%)", WhatsAppAndGeoUtils.formatSar(vatAmount))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    SummaryRow("الإجمالي شامل الضريبة", WhatsAppAndGeoUtils.formatSar(grandTotal), bold = true)
                    Text(
                        "الأسعار في المنيو شاملة ضريبة القيمة المضافة (15%).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Single in-app order submission button (routes straight to Admin Portal)
            Button(
                onClick = {
                    onSubmitOrder(DispatchChannel.LOCAL_POS) {
                        onDismiss()
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_order_server_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Text(
                        "تأكيد وإرسال الطلب • ${WhatsAppAndGeoUtils.formatSar(grandTotal)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                "يُستقبل الطلب عبر التطبيق مباشرة ويظهر فوراً لدى إدارة المطعم مع تتبع المندوب.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
