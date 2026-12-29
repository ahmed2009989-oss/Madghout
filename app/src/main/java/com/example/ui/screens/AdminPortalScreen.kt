package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Branch
import com.example.data.DeliveryOrder
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.OrderStatus
import com.example.data.RestaurantCatalog
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.UiState
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.HerbGreen
import com.example.ui.theme.OnGreenContainer
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WhatsAppGreen
import java.util.Locale

private enum class AdminSection {
    ORDERS,
    MENU,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    isAuthenticated: Boolean,
    currentUsername: String,
    ordersState: UiState<List<DeliveryOrder>>,
    menuItems: List<MenuItem>,
    activeBranch: Branch,
    deliveryRadiusKm: Double,
    trackingOrderId: String?,
    onLogin: (String, String) -> Boolean,
    onLogout: () -> Unit,
    onClosePortal: () -> Unit,
    onUpdateCredentials: (String, String) -> Unit,
    onUpdateDeliveryRadius: (Double) -> Unit,
    onAdvanceStatus: (DeliveryOrder, OrderStatus) -> Unit,
    onUpdateDriverTrackingUrl: (String, String) -> Boolean,
    onRejectOrder: (String, String) -> Unit,
    onWhatsAppSent: (DeliveryOrder) -> Unit,
    onOpenTracking: (String?) -> Unit,
    onPersistPickedImage: (Uri, String) -> String?,
    onSaveMenuItem: (MenuItem) -> Unit,
    onDeleteMenuItem: (String) -> Unit,
    onToggleMenuItemAvailability: (String) -> Unit,
    onResetMenu: () -> Unit,
) {
    BackHandler {
        if (trackingOrderId != null) {
            onOpenTracking(null)
        } else {
            onClosePortal()
        }
    }

    if (!isAuthenticated) {
        AdminLoginGate(
            onLogin = onLogin,
            onBack = onClosePortal,
        )
        return
    }

    val context = LocalContext.current
    var section by remember { mutableStateOf(AdminSection.ORDERS) }
    var filter by remember { mutableStateOf<OrderStatus?>(null) }
    var invoiceOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
    var trackingLinkOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
    var rejectingOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Menu editor state
    var menuCategoryFilter by remember { mutableStateOf(MenuCategory.ALL) }
    var menuSearchQuery by remember { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }
    var itemBeingEdited by remember { mutableStateOf<MenuItem?>(null) }
    var itemPendingDelete by remember { mutableStateOf<MenuItem?>(null) }
    var showResetMenuConfirm by remember { mutableStateOf(false) }

    when (ordersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(ordersState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
        is UiState.Success -> {
            val allOrders = ordersState.data
            val trackedOrder = allOrders.firstOrNull { it.id == trackingOrderId }

            if (trackedOrder != null) {
                AdminOrderTrackingView(
                    order = trackedOrder,
                    branch = RestaurantCatalog.branchById(trackedOrder.branchId),
                    onBack = { onOpenTracking(null) },
                    onAdvanceStatus = { next -> onAdvanceStatus(trackedOrder, next) },
                    onEditTrackingLink = { trackingLinkOrder = trackedOrder },
                    onRejectClick = { rejectingOrder = trackedOrder },
                )
                return
            }

            val filtered = if (filter == null) allOrders else allOrders.filter { it.parsedStatus == filter }
            val newCount = allOrders.count { it.parsedStatus == OrderStatus.NEW }
            val prepCount = allOrders.count { it.parsedStatus == OrderStatus.PREPARING || it.parsedStatus == OrderStatus.READY }
            val outCount = allOrders.count { it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY }
            val doneCount = allOrders.count { it.parsedStatus == OrderStatus.DELIVERED }
            val totalRevenue = allOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.total }

            LazyColumn(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CrimsonDeep,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.verticalGradient(listOf(Color(0xFF140B0E), CrimsonDeep, Color(0xFF3E0A1D))))
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    IconButton(onClick = onClosePortal) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                                    }
                                    Column {
                                        Text("إدارة طلبات مضغوط ألف", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text("المستخدم: $currentUsername", style = MaterialTheme.typography.labelSmall, color = SaffronBright)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { showSettingsDialog = true }, modifier = Modifier.testTag("admin_settings_button")) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "إعدادات الإدارة", tint = Color.White)
                                    }
                                    IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_button")) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج", tint = SaffronBright)
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "إجمالي المبيعات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Surface(shape = RoundedCornerShape(50), color = SaffronBright) {
                                    Text(
                                        WhatsAppAndGeoUtils.formatSar(totalRevenue),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF1A1014),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AdminKpiTile("جديد", newCount, Color(0xFFFFE4EC), Color(0xFF8C123B), Modifier.weight(1f))
                                AdminKpiTile("تحضير", prepCount, Color(0xFFFFF3CC), Color(0xFF704A00), Modifier.weight(1f))
                                AdminKpiTile("توصيل", outCount, Color(0xFFDBEAFE), Color(0xFF1D4ED8), Modifier.weight(1f))
                                AdminKpiTile("مكتمل", doneCount, Color(0xFFDCFCE7), Color(0xFF15803D), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Section switcher: Orders vs Full Menu Editor
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { section = AdminSection.ORDERS },
                            shape = RoundedCornerShape(14.dp),
                            color = if (section == AdminSection.ORDERS) CrimsonPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (section == AdminSection.ORDERS) CrimsonPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_tab_orders"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "الطلبات (${allOrders.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (section == AdminSection.ORDERS) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            onClick = { section = AdminSection.MENU },
                            shape = RoundedCornerShape(14.dp),
                            color = if (section == AdminSection.MENU) CrimsonPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (section == AdminSection.MENU) CrimsonPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_tab_menu"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "إدارة المنيو (${menuItems.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (section == AdminSection.MENU) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                if (section == AdminSection.MENU) {
                    adminMenuManagementSection(
                        menuItems = menuItems,
                        selectedCategory = menuCategoryFilter,
                        searchQuery = menuSearchQuery,
                        onCategorySelected = { menuCategoryFilter = it },
                        onSearchChanged = { menuSearchQuery = it },
                        onAddNew = {
                            itemBeingEdited = null
                            editorOpen = true
                        },
                        onResetClick = { showResetMenuConfirm = true },
                        onEditItem = { item ->
                            itemBeingEdited = item
                            editorOpen = true
                        },
                        onDeleteItem = { item -> itemPendingDelete = item },
                        onToggleAvailability = onToggleMenuItemAvailability,
                    )
                } else {
                    // Filter chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filter == null,
                                    onClick = { filter = null },
                                    label = { Text("الكل (${allOrders.size})") },
                                )
                            }
                            items(
                                listOf(
                                    OrderStatus.NEW,
                                    OrderStatus.PREPARING,
                                    OrderStatus.READY,
                                    OrderStatus.OUT_FOR_DELIVERY,
                                    OrderStatus.DELIVERED,
                                    OrderStatus.CANCELLED,
                                )
                            ) { s ->
                                FilterChip(
                                    selected = filter == s,
                                    onClick = { filter = if (filter == s) null else s },
                                    label = { Text(s.labelAr) },
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(74.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ReceiptLong, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text("لا توجد طلبات واردة حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "ستظهر الطلبات الجديدة هنا فور إرسالها مع بيانات العميل وموقعه وخيار توجيه المندوب.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { order ->
                            AdminOrderCard(
                                order = order,
                                branch = RestaurantCatalog.branchById(order.branchId),
                                onAdvanceStatus = { next -> onAdvanceStatus(order, next) },
                                onEditTrackingLink = { trackingLinkOrder = order },
                                onRejectClick = { rejectingOrder = order },
                                onShowInvoice = { invoiceOrder = order },
                                onSendWhatsApp = {
                                    val msg = WhatsAppAndGeoUtils.buildOrderWhatsAppMessage(order)
                                    if (WhatsAppAndGeoUtils.openWhatsAppOrder(context, msg, order.customerPhone)) {
                                        onWhatsAppSent(order)
                                    }
                                },
                                onOpenTracking = { onOpenTracking(order.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        MenuItemEditorSheet(
            existingItem = itemBeingEdited,
            onDismiss = { editorOpen = false },
            onPersistPickedImage = onPersistPickedImage,
            onSave = { saved ->
                onSaveMenuItem(saved)
                editorOpen = false
            },
        )
    }

    val deleteTarget = itemPendingDelete
    if (deleteTarget != null) {
        ConfirmMenuActionDialog(
            title = "حذف صنف من المنيو",
            message = "هل تريد بالتأكيد حذف «${deleteTarget.nameAr}» نهائياً من المنيو؟",
            confirmLabel = "حذف",
            onConfirm = {
                onDeleteMenuItem(deleteTarget.id)
                itemPendingDelete = null
            },
            onDismiss = { itemPendingDelete = null },
        )
    }

    if (showResetMenuConfirm) {
        ConfirmMenuActionDialog(
            title = "استعادة المنيو الافتراضي",
            message = "سيتم حذف جميع التعديلات والصور المخصصة وإعادة المنيو الأصلي بأسعاره الافتراضية.",
            confirmLabel = "استعادة",
            onConfirm = {
                onResetMenu()
                showResetMenuConfirm = false
            },
            onDismiss = { showResetMenuConfirm = false },
        )
    }

    val invOrder = invoiceOrder
    if (invOrder != null) {
        ModalBottomSheet(
            onDismissRequest = { invoiceOrder = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                SaudiTaxInvoiceCard(order = invOrder, onWhatsAppSent = { onWhatsAppSent(invOrder) })
            }
        }
    }

    val linkTarget = trackingLinkOrder
    if (linkTarget != null) {
        AdminTrackingLinkDialog(
            order = linkTarget,
            onDismiss = { trackingLinkOrder = null },
            onSave = { rawUrl ->
                if (onUpdateDriverTrackingUrl(linkTarget.id, rawUrl)) {
                    trackingLinkOrder = null
                }
            },
        )
    }

    val rejectTarget = rejectingOrder
    if (rejectTarget != null) {
        AdminRejectOrderDialog(
            order = rejectTarget,
            onDismiss = { rejectingOrder = null },
            onConfirmReject = { reason ->
                onRejectOrder(rejectTarget.id, reason)
                rejectingOrder = null
            },
        )
    }

    if (showSettingsDialog) {
        AdminSettingsDialog(
            branch = activeBranch,
            currentUsername = currentUsername,
            onDismiss = { showSettingsDialog = false },
            onUpdateCredentials = { user, pass ->
                onUpdateCredentials(user, pass)
                showSettingsDialog = false
            },
        )
    }
}

@Composable
private fun AdminLoginGate(
    onLogin: (String, String) -> Boolean,
    onBack: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF100A0D), CrimsonDeep, Color(0xFF330819)))
            ),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .testTag("admin_login_back_button"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = Color.White)
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = CrimsonPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.size(66.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = CrimsonPrimary, modifier = Modifier.size(34.dp))
                    }
                }
                Text("دخول إدارة المطعم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "بوابة خاصة لإدارة الطلبات والتوصيل لفرع ظهرة لبن",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorMessage = null
                    },
                    label = { Text("اسم المستخدم") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_username_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("كلمة المرور") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
                )

                if (errorMessage != null) {
                    Text(
                        errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        if (!onLogin(username, password)) {
                            errorMessage = "اسم المستخدم أو كلمة المرور غير صحيحة"
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_login_submit_button"),
                ) {
                    Text("دخول إلى لوحة الإدارة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminOrderTrackingView(
    order: DeliveryOrder,
    branch: Branch,
    onBack: () -> Unit,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onEditTrackingLink: () -> Unit,
    onRejectClick: () -> Unit,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    val distance = WhatsAppAndGeoUtils.distanceKm(order.driverLat, order.driverLng, order.customerLat, order.customerLng)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
                Column {
                    Text("متابعة مندوب الطلب ${order.orderNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("العميل: ${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (status == OrderStatus.CANCELLED && !order.cancelReason.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "تم إلغاء/رفض الطلب: ${order.cancelReason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item {
            LiveCourierMapCard(
                branchName = branch.nameAr,
                customerAddress = order.addressText,
                progress = order.driverProgress.toFloat().coerceIn(0f, 1f),
                etaMinutes = order.etaMinutes,
                distanceKm = distance,
                status = status,
                destinationLabel = "العميل: ${order.customerName}",
            )
        }

        // Live tracking URL card (Admin enters courier live link here)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (order.driverTrackingUrl.isNotBlank()) HerbGreen.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = if (order.driverTrackingUrl.isNotBlank()) HerbGreen else CrimsonPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (order.driverTrackingUrl.isNotBlank()) "رابط التتبع المباشر مرفق" else "إضافة رابط تتبع المندوب المباشر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        if (order.driverTrackingUrl.isNotBlank()) {
                            order.driverTrackingUrl
                        } else {
                            "الصق رابط الموقع المباشر من خرائط قوقل أو واتساب ليتمكن العميل من متابعة المندوب حتى الوصول."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onEditTrackingLink,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Link, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (order.driverTrackingUrl.isNotBlank()) "تعديل الرابط" else "إدخال الرابط")
                        }
                        if (order.driverTrackingUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { WhatsAppAndGeoUtils.openUrl(context, order.driverTrackingUrl) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فتح الرابط")
                            }
                        }
                    }
                }
            }
        }

        if (order.driverName.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeliveryDining, null, tint = CrimsonPrimary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المندوب: ${order.driverName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("الجوال: ${order.driverPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { WhatsAppAndGeoUtils.openDialer(context, order.driverPhone) }) {
                            Icon(Icons.Rounded.Call, contentDescription = "اتصال بالمندوب", tint = HerbGreen)
                        }
                    }
                }
            }
        }

        if (status != OrderStatus.CANCELLED) {
            item {
                AdminStatusControlRow(
                    currentStatus = status,
                    orderNumber = order.orderNumber,
                    onSelectStatus = onAdvanceStatus,
                )
            }
            item {
                OutlinedButton(
                    onClick = onRejectClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رفض الطلب / غير متوفر", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { WhatsAppAndGeoUtils.openMaps(context, order.customerLat, order.customerLng, order.customerName) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Rounded.Map, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("فتح موقع العميل على الخريطة")
            }
        }

        item {
            StatusTimelineCard(status = status)
        }
    }
}

@Composable
private fun AdminStatusControlRow(
    currentStatus: OrderStatus,
    orderNumber: String,
    onSelectStatus: (OrderStatus) -> Unit,
) {
    val options = listOf(
        Triple(OrderStatus.PREPARING, "قيد التحضير", SaffronGold),
        Triple(OrderStatus.OUT_FOR_DELIVERY, "قيد التوصيل", Color(0xFF1D4ED8)),
        Triple(OrderStatus.DELIVERED, "تم التوصيل", HerbGreen),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "تحكم بحالة الطلب:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (target, label, accent) ->
                val active = currentStatus == target
                Surface(
                    onClick = { if (!active) onSelectStatus(target) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) accent else accent.copy(alpha = 0.08f),
                    border = BorderStroke(if (active) 2.dp else 1.dp, accent.copy(alpha = if (active) 1f else 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_status_${target.name.lowercase()}_$orderNumber"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else accent,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTrackingLinkDialog(
    order: DeliveryOrder,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var linkText by remember(order.id, order.driverTrackingUrl) { mutableStateOf(order.driverTrackingUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رابط تتبع المندوب (${order.orderNumber})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "أدخل رابط الموقع المباشر للمندوب (مثل مشاركة الموقع المباشر من Google Maps أو WhatsApp)، وسيظهر مباشرة للعميل داخل شاشة التتبع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { linkText = it },
                    label = { Text("https://maps.app.goo.gl/...") },
                    leadingIcon = { Icon(Icons.Rounded.Link, null) },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_tracking_url_input"),
                )
                if (linkText.isNotBlank()) {
                    TextButton(onClick = { linkText = "" }) {
                        Text("مسح الرابط", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(linkText) },
                modifier = Modifier.testTag("admin_tracking_url_save"),
            ) {
                Text("حفظ وإرسال للعميل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}

@Composable
private fun AdminRejectOrderDialog(
    order: DeliveryOrder,
    onDismiss: () -> Unit,
    onConfirmReject: (String) -> Unit,
) {
    val quickReasons = listOf("غير متوفر حالياً", "خارج أوقات التجهيز", "تعذّر الوصول للموقع")
    var reason by remember { mutableStateOf(quickReasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رفض الطلب ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "اختر سبب الرفض أو اكتب رسالة تظهر مباشرة للعميل:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                quickReasons.forEach { option ->
                    Surface(
                        onClick = { reason = option },
                        shape = RoundedCornerShape(10.dp),
                        color = if (reason == option) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (reason == option) MaterialTheme.colorScheme.error else Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (reason == option) FontWeight.Bold else FontWeight.Normal,
                                color = if (reason == option) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الرفض (يظهر للعميل)") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_reject_reason_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReject(reason) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("admin_confirm_reject_button"),
            ) {
                Text("تأكيد الرفض")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("تراجع")
            }
        },
    )
}

@Composable
private fun AdminSettingsDialog(
    branch: Branch,
    currentUsername: String,
    onDismiss: () -> Unit,
    onUpdateCredentials: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var newUsername by remember(currentUsername) { mutableStateOf(currentUsername) }
    var newPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعدادات الإدارة والفروع") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "تغطية التوصيل: جميع أحياء الرياض",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HerbGreen,
                )
                Text(
                    "يُوجَّه كل طلب تلقائياً إلى أقرب فرع نشط للعميل. حالياً جميع الطلبات تصل إلى فرع ظهرة لبن حتى تفعيل فروع إضافية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RestaurantCatalog.branches.forEach { b ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GreenContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(b.nameAr, style = MaterialTheme.typography.labelLarge, color = OnGreenContainer, fontWeight = FontWeight.Bold)
                            Text("نشط", style = MaterialTheme.typography.labelSmall, color = HerbGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                RestaurantCatalog.upcomingBranches.forEach { b ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(b.nameAr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("قريباً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (branch.mapsUrl.isNotBlank()) WhatsAppAndGeoUtils.openUrl(context, branch.mapsUrl)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح موقع الفرع الرئيسي على الخرائط")
                }
                HorizontalDivider()
                Text("تحديث بيانات دخول الإدارة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it },
                    label = { Text("اسم المستخدم الجديد") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("كلمة مرور جديدة (اتركها فارغة للإبقاء)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onUpdateCredentials(newUsername, newPassword)
            }) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        },
    )
}

@Composable
private fun AdminKpiTile(label: String, count: Int, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = bg, modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$count", style = MaterialTheme.typography.titleLarge, color = fg, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: DeliveryOrder,
    branch: Branch,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onEditTrackingLink: () -> Unit,
    onRejectClick: () -> Unit,
    onShowInvoice: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onOpenTracking: () -> Unit,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    val (badgeBg, badgeFg) = statusBadgeColors(status)
    val distanceKm = WhatsAppAndGeoUtils.distanceKm(branch.lat, branch.lng, order.customerLat, order.customerLng)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (status == OrderStatus.NEW) 2.dp else 1.dp,
            color = if (status == OrderStatus.NEW) CrimsonPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.orderNumber}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("طلب ${order.orderNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(order.invoiceNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        status.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("العميل: ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("الجوال: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row {
                            IconButton(onClick = { WhatsAppAndGeoUtils.openDialer(context, order.customerPhone) }) {
                                Surface(shape = CircleShape, color = GreenContainer, modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Call, contentDescription = "اتصال بالعميل", tint = HerbGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            IconButton(onClick = {
                                WhatsAppAndGeoUtils.openWhatsAppOrder(
                                    context,
                                    "مرحباً ${order.customerName}، بخصوص طلبك رقم ${order.orderNumber} من ${RestaurantCatalog.BRAND_NAME_AR}",
                                    order.customerPhone,
                                )
                            }) {
                                Surface(shape = CircleShape, color = WhatsAppGreen.copy(alpha = 0.14f), modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Send, contentDescription = "واتساب العميل", tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Text("العنوان: ${order.addressText}", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GreenContainer,
                        ) {
                            Text(
                                text = "الرياض • ${String.format(Locale.US, "%.1f", distanceKm)} كم • ${order.branchName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGreenContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                WhatsAppAndGeoUtils.openMaps(context, order.customerLat, order.customerLng, "موقع العميل: ${order.customerName}")
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح الخريطة", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            HorizontalDivider()

            order.items.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("${line.qty}× ${line.name} (${line.variant})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(WhatsAppAndGeoUtils.formatSar(line.unitPrice * line.qty), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            if (order.notes.isNotBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                    Text("ملاحظة العميل: ${order.notes}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("الإجمالي (${order.parsedPayment.labelAr})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    WhatsAppAndGeoUtils.formatSar(order.total),
                    style = MaterialTheme.typography.titleMedium,
                    color = CrimsonPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (status == OrderStatus.CANCELLED) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "السبب: ${order.cancelReason ?: "تم إلغاء الطلب"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else {
                AdminStatusControlRow(
                    currentStatus = status,
                    orderNumber = order.orderNumber,
                    onSelectStatus = onAdvanceStatus,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditTrackingLink,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (order.driverTrackingUrl.isNotBlank()) HerbGreen else MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_tracking_link_${order.orderNumber}"),
                    ) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = if (order.driverTrackingUrl.isNotBlank()) HerbGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (order.driverTrackingUrl.isNotBlank()) "تم إرفاق الرابط" else "رابط المندوب",
                            color = if (order.driverTrackingUrl.isNotBlank()) HerbGreen else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = onRejectClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_${order.orderNumber}"),
                    ) {
                        Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("رفض / غير متوفر", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onShowInvoice,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("الفاتورة", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onOpenTracking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.DeliveryDining, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("التتبع", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSendWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WhatsAppGreen),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Send, null, tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("واتساب", color = WhatsAppGreen, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
