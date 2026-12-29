package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Branch
import com.example.data.CartLine
import com.example.data.DeliveryOrder
import com.example.data.DispatchChannel
import com.example.data.LocalOrderStore
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.MenuVariant
import com.example.data.OrderLine
import com.example.data.OrderRepository
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.RestaurantCatalog
import com.example.data.UserProfile
import com.example.data.WhatsAppAndGeoUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab {
    HOME,
    MENU,
    ORDERS,
    SETTINGS,
}

data class CheckoutDraft(
    val customerName: String = "",
    val customerPhone: String = "",
    val addressText: String = "",
    val notes: String = "",
    val lat: Double = RestaurantCatalog.mainBranch.lat + 0.014,
    val lng: Double = RestaurantCatalog.mainBranch.lng + 0.011,
    val gpsCaptured: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.MADA,
)

class OrderViewModel(
    private val localStore: LocalOrderStore,
    private val repository: OrderRepository?,
    private val auth: FirebaseAuth?,
) : ViewModel() {

    private val _onboardingDone = MutableStateFlow(localStore.hasSeenOnboarding())
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _adminPortalOpen = MutableStateFlow(false)
    val adminPortalOpen: StateFlow<Boolean> = _adminPortalOpen.asStateFlow()

    private val _adminAuthenticated = MutableStateFlow(false)
    val adminAuthenticated: StateFlow<Boolean> = _adminAuthenticated.asStateFlow()

    private val _adminUsername = MutableStateFlow(localStore.currentAdminUsername())
    val adminUsername: StateFlow<String> = _adminUsername.asStateFlow()

    private val _adminTrackingOrderId = MutableStateFlow<String?>(null)
    val adminTrackingOrderId: StateFlow<String?> = _adminTrackingOrderId.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow(MenuCategory.ALL)
    val selectedCategory: StateFlow<MenuCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _deliveryRadiusKm = MutableStateFlow(localStore.loadDeliveryRadiusKm())
    val deliveryRadiusKm: StateFlow<Double> = _deliveryRadiusKm.asStateFlow()

    private val _selectedBranch = MutableStateFlow(
        RestaurantCatalog.mainBranch.copy(deliveryRadiusKm = _deliveryRadiusKm.value)
    )
    val selectedBranch: StateFlow<Branch> = _selectedBranch.asStateFlow()

    private val _menuItems = MutableStateFlow(localStore.loadMenuItems())
    val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

    private val _cart = MutableStateFlow<List<CartLine>>(emptyList())
    val cart: StateFlow<List<CartLine>> = _cart.asStateFlow()

    private val _draft = MutableStateFlow(CheckoutDraft())
    val draft: StateFlow<CheckoutDraft> = _draft.asStateFlow()

    private val _activeOrderId = MutableStateFlow<String?>(null)
    val activeOrderId: StateFlow<String?> = _activeOrderId.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _localOrders = MutableStateFlow(localStore.loadOrders())
    private val _ordersState = MutableStateFlow<UiState<List<DeliveryOrder>>>(UiState.Success(_localOrders.value))
    val ordersState: StateFlow<UiState<List<DeliveryOrder>>> = _ordersState.asStateFlow()

    private val _userProfile = MutableStateFlow(localStore.loadProfile())
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private var trackingJob: Job? = null
    private var trackingOrderId: String? = null
    private var cloudOrdersJob: Job? = null

    init {
        val saved = _userProfile.value
        if (saved != null) {
            _draft.update {
                it.copy(
                    customerName = saved.fullName,
                    customerPhone = saved.phone,
                    addressText = saved.addressText,
                    lat = saved.lat,
                    lng = saved.lng,
                )
            }
        }
        startCloudSyncIfSignedIn()
    }

    fun startCloudSyncIfSignedIn() {
        val uid = auth?.currentUser?.uid
        val repo = repository
        if (uid.isNullOrBlank() || repo == null) return
        cloudOrdersJob?.cancel()
        cloudOrdersJob = viewModelScope.launch {
            repo.observeOrders(uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.w("OrderVM", "Cloud orders unavailable, staying on local store", fe ?: error)
                }
                .collect { cloudOrders ->
                    if (cloudOrders.isNotEmpty()) {
                        val localByNumber = _localOrders.value.associateBy { it.orderNumber }
                        val enrichedCloud = cloudOrders.map { remote ->
                            val local = localByNumber[remote.orderNumber]
                            if (local != null) {
                                remote.copy(
                                    driverTrackingUrl = local.driverTrackingUrl.ifBlank { remote.driverTrackingUrl },
                                    cancelReason = local.cancelReason ?: remote.cancelReason,
                                )
                            } else remote
                        }
                        val merged = (enrichedCloud + _localOrders.value)
                            .distinctBy { it.orderNumber }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        _localOrders.value = merged
                        localStore.saveOrders(merged)
                        _ordersState.value = UiState.Success(merged)
                    }
                }
        }
    }

    fun completeOnboarding() {
        localStore.setOnboardingDone()
        _onboardingDone.value = true
    }

    fun openAdminPortal() {
        _adminPortalOpen.value = true
    }

    fun closeAdminPortal() {
        _adminPortalOpen.value = false
        _adminTrackingOrderId.value = null
    }

    fun loginAdmin(username: String, password: String): Boolean {
        val ok = localStore.verifyAdminCredentials(username, password)
        if (ok) {
            _adminAuthenticated.value = true
            _adminUsername.value = localStore.currentAdminUsername()
            _snackbarMessage.value = "تم تسجيل الدخول إلى لوحة إدارة المطعم"
        }
        return ok
    }

    fun logoutAdmin() {
        _adminAuthenticated.value = false
        _adminTrackingOrderId.value = null
        _adminPortalOpen.value = false
        _snackbarMessage.value = "تم تسجيل الخروج من لوحة الإدارة"
    }

    fun updateAdminCredentials(newUsername: String, newPassword: String) {
        localStore.updateAdminCredentials(newUsername, newPassword)
        _adminUsername.value = localStore.currentAdminUsername()
        _snackbarMessage.value = "تم تحديث بيانات دخول الإدارة بنجاح"
    }

    fun openAdminOrderTracking(orderId: String?) {
        _adminTrackingOrderId.value = orderId
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectCategory(category: MenuCategory) {
        _selectedCategory.value = category
    }

    fun openMenuCategory(category: MenuCategory) {
        _selectedCategory.value = category
        _searchQuery.value = ""
        _selectedTab.value = AppTab.MENU
    }

    fun openMenuSearch() {
        _selectedCategory.value = MenuCategory.ALL
        _selectedTab.value = AppTab.MENU
    }

    fun persistPickedMenuImage(uri: Uri, itemId: String): String? =
        localStore.copyPickedImageToInternalStorage(uri, itemId)

    fun saveMenuItem(item: MenuItem) {
        val current = _menuItems.value
        val exists = current.any { it.id == item.id }
        val updated = if (exists) {
            current.map { if (it.id == item.id) item else it }
        } else {
            listOf(item) + current
        }
        _menuItems.value = updated
        localStore.saveMenuItems(updated)

        // Keep active cart prices/names synchronized with menu edits
        _cart.update { lines ->
            if (!item.available) {
                lines.filterNot { it.item.id == item.id }
            } else {
                lines.mapNotNull { line ->
                    if (line.item.id != item.id) {
                        line
                    } else {
                        val matchedVariant = item.variants.firstOrNull { it.id == line.variant.id }
                            ?: item.variants.firstOrNull()
                        matchedVariant?.let { line.copy(item = item, variant = it) }
                    }
                }
            }
        }
        _snackbarMessage.value = if (exists) "تم تحديث الصنف «${item.nameAr}» بنجاح" else "تمت إضافة الصنف «${item.nameAr}» إلى المنيو"
    }

    fun deleteMenuItem(itemId: String) {
        val target = _menuItems.value.firstOrNull { it.id == itemId }
        val updated = _menuItems.value.filterNot { it.id == itemId }
        _menuItems.value = updated
        localStore.saveMenuItems(updated)
        _cart.update { lines -> lines.filterNot { it.item.id == itemId } }
        _snackbarMessage.value = "تم حذف الصنف ${target?.nameAr.orEmpty()} من المنيو"
    }

    fun toggleMenuItemAvailability(itemId: String) {
        var newAvailable = true
        val updated = _menuItems.value.map { item ->
            if (item.id == itemId) {
                newAvailable = !item.available
                item.copy(available = newAvailable)
            } else item
        }
        _menuItems.value = updated
        localStore.saveMenuItems(updated)
        if (!newAvailable) {
            _cart.update { lines -> lines.filterNot { it.item.id == itemId } }
        }
        _snackbarMessage.value = if (newAvailable) "أصبح الصنف متوفراً للطلب" else "تم إخفاء الصنف مؤقتاً من المنيو"
    }

    fun resetMenuToDefault() {
        val defaults = localStore.resetMenuItems()
        _menuItems.value = defaults
        _cart.value = emptyList()
        _snackbarMessage.value = "تمت استعادة المنيو الافتراضي بنجاح"
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun selectBranch(branch: Branch) {
        _selectedBranch.value = branch.copy(deliveryRadiusKm = _deliveryRadiusKm.value)
    }

    fun updateDeliveryRadius(km: Double) {
        val clamped = km.coerceIn(2.0, 40.0)
        _deliveryRadiusKm.value = clamped
        localStore.saveDeliveryRadiusKm(clamped)
        _selectedBranch.update { it.copy(deliveryRadiusKm = clamped) }
        _snackbarMessage.value = "تم تحديث نطاق التوصيل لفرع ظهرة لبن إلى ${clamped.toInt()} كم"
    }

    fun openOrderDetail(orderId: String?) {
        _activeOrderId.value = orderId
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun addToCart(item: MenuItem, variant: MenuVariant = item.variants.first()) {
        _cart.update { current ->
            val key = "${item.id}_${variant.id}"
            val idx = current.indexOfFirst { it.lineKey == key }
            if (idx >= 0) {
                current.toMutableList().also { it[idx] = it[idx].copy(qty = it[idx].qty + 1) }
            } else {
                current + CartLine(item = item, variant = variant, qty = 1)
            }
        }
        _snackbarMessage.value = "تمت إضافة ${item.nameAr} إلى السلة"
    }

    fun updateCartQty(lineKey: String, delta: Int) {
        _cart.update { current ->
            current.mapNotNull { line ->
                if (line.lineKey == lineKey) {
                    val next = line.qty + delta
                    if (next <= 0) null else line.copy(qty = next)
                } else {
                    line
                }
            }
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun updateDraft(transform: (CheckoutDraft) -> CheckoutDraft) {
        _draft.update(transform)
    }

    fun applyGpsLocation(lat: Double, lng: Double, addressText: String? = null) {
        val nearest = WhatsAppAndGeoUtils.nearestBranch(lat, lng)
        _selectedBranch.value = nearest
        val resolvedAddress = addressText?.trim()?.takeIf { it.isNotBlank() }
            ?: "الرياض - موقع GPS (${String.format(Locale.US, "%.4f, %.4f", lat, lng)})"
        _draft.update {
            it.copy(
                lat = lat,
                lng = lng,
                gpsCaptured = true,
                addressText = resolvedAddress,
            )
        }
        val currentProfile = _userProfile.value
        if (currentProfile != null) {
            val updatedProfile = currentProfile.copy(
                addressText = resolvedAddress,
                preferredBranchId = nearest.id,
                lat = lat,
                lng = lng,
            )
            _userProfile.value = updatedProfile
            localStore.saveProfile(updatedProfile)
        }
        _snackbarMessage.value = "تم تحديد موقعك: $resolvedAddress • أقرب فرع: ${nearest.nameAr}"
    }

    fun placeOrder(
        sentVia: DispatchChannel,
        onCreated: (DeliveryOrder) -> Unit,
    ) {
        val currentCart = _cart.value
        val d = _draft.value
        val branch = WhatsAppAndGeoUtils.nearestBranch(d.lat, d.lng)
        _selectedBranch.value = branch
        if (currentCart.isEmpty()) {
            _snackbarMessage.value = "السلة فارغة"
            return
        }
        if (d.customerName.trim().length < 2) {
            _snackbarMessage.value = "يرجى إدخال اسم العميل"
            return
        }
        if (d.customerPhone.trim().length < 7) {
            _snackbarMessage.value = "يرجى إدخال رقم الجوال بشكل صحيح"
            return
        }
        if (d.addressText.trim().length < 3) {
            _snackbarMessage.value = "يرجى إدخال عنوان التوصيل أو تحديد الموقع"
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            val codeNum = Random.nextInt(1000, 9999)
            val orderNumber = "MA-$codeNum"
            val invoiceNumber = "INV-2026-$codeNum"
            val subtotal = RestaurantCatalog.roundMoney(currentCart.sumOf { it.lineTotal })
            val deliveryFee = RestaurantCatalog.calculateDeliveryFee(subtotal)
            val vatAmount = RestaurantCatalog.calculateVat(subtotal, deliveryFee)
            val total = RestaurantCatalog.calculateGrandTotal(subtotal, deliveryFee)
            val dist = WhatsAppAndGeoUtils.distanceKm(branch.lat, branch.lng, d.lat, d.lng)
            val initialEta = (18 + (dist * 3.0).roundToLong()).coerceIn(15L, 60L)
            val nowTs = Timestamp(Date())

            val orderLines = currentCart.map {
                OrderLine(
                    itemId = it.item.id,
                    name = it.item.nameAr,
                    variant = it.variant.labelAr,
                    unitPrice = it.variant.priceSar,
                    qty = it.qty.toLong(),
                )
            }

            var finalOrder = DeliveryOrder(
                id = UUID.randomUUID().toString(),
                userId = auth?.currentUser?.uid ?: "local",
                orderNumber = orderNumber,
                invoiceNumber = invoiceNumber,
                branchId = branch.id,
                branchName = branch.nameAr,
                customerName = d.customerName.trim(),
                customerPhone = d.customerPhone.trim(),
                addressText = d.addressText.trim(),
                customerLat = d.lat,
                customerLng = d.lng,
                paymentMethod = d.paymentMethod.name,
                notes = d.notes.trim(),
                items = orderLines,
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                vatAmount = vatAmount,
                total = total,
                status = OrderStatus.NEW.name,
                sentVia = sentVia.name,
                driverProgress = 0.0,
                driverLat = branch.lat,
                driverLng = branch.lng,
                etaMinutes = initialEta,
                createdAt = nowTs,
                updatedAt = nowTs,
            )

            // Sync to Firestore if signed in with Google
            val uid = auth?.currentUser?.uid
            val repo = repository
            if (!uid.isNullOrBlank() && repo != null) {
                val cloudChannel = if (sentVia == DispatchChannel.LOCAL_POS) DispatchChannel.SERVER else sentVia
                val cloudRes = repo.createOrder(
                    branch = branch,
                    customerName = d.customerName,
                    customerPhone = d.customerPhone,
                    addressText = d.addressText,
                    customerLat = d.lat,
                    customerLng = d.lng,
                    paymentMethod = d.paymentMethod,
                    notes = d.notes,
                    cart = currentCart,
                    sentVia = cloudChannel,
                )
                cloudRes.onSuccess { created ->
                    finalOrder = created.copy(createdAt = nowTs, updatedAt = nowTs)
                }
            }

            // Always persist locally while also syncing to Firestore when linked
            val updated = listOf(finalOrder) + _localOrders.value
            _localOrders.value = updated
            localStore.saveOrders(updated)
            _ordersState.value = UiState.Success(updated)

            saveProfile(d.customerName.trim(), d.customerPhone.trim(), d.addressText.trim(), branch.id)

            _isSubmitting.value = false
            _cart.value = emptyList()
            _draft.update { it.copy(notes = "") }
            _activeOrderId.value = finalOrder.id
            _selectedTab.value = AppTab.ORDERS
            _snackbarMessage.value = "تم إرسال طلبك ${finalOrder.orderNumber} بنجاح إلى المطعم وإصدار الفاتورة!"
            onCreated(finalOrder)
        }
    }

    private fun updateOrderInStore(orderId: String, transform: (DeliveryOrder) -> DeliveryOrder): DeliveryOrder? {
        var updatedOrder: DeliveryOrder? = null
        val list = _localOrders.value.map {
            if (it.id == orderId) {
                val next = transform(it).copy(updatedAt = Timestamp(Date()))
                updatedOrder = next
                next
            } else it
        }
        _localOrders.value = list
        localStore.saveOrders(list)
        _ordersState.value = UiState.Success(list)
        return updatedOrder
    }

    fun advanceOrderStatus(order: DeliveryOrder, targetStatus: OrderStatus) {
        viewModelScope.launch {
            val branch = RestaurantCatalog.branchById(order.branchId)
            val assignedCourier = if (order.driverName.isBlank() &&
                (targetStatus == OrderStatus.PREPARING || targetStatus == OrderStatus.READY || targetStatus == OrderStatus.OUT_FOR_DELIVERY)
            ) {
                RestaurantCatalog.couriers[kotlin.math.abs(order.orderNumber.hashCode()) % RestaurantCatalog.couriers.size]
            } else null

            val nextProgress = when (targetStatus) {
                OrderStatus.NEW, OrderStatus.PREPARING, OrderStatus.READY -> 0.0
                OrderStatus.OUT_FOR_DELIVERY -> 0.55
                OrderStatus.DELIVERED -> 1.0
                OrderStatus.CANCELLED -> order.driverProgress
            }
            val nextLat = branch.lat + (order.customerLat - branch.lat) * nextProgress
            val nextLng = branch.lng + (order.customerLng - branch.lng) * nextProgress
            val nextEta = when (targetStatus) {
                OrderStatus.PREPARING -> 22L
                OrderStatus.READY -> 16L
                OrderStatus.OUT_FOR_DELIVERY -> 12L
                OrderStatus.DELIVERED, OrderStatus.CANCELLED -> 0L
                OrderStatus.NEW -> order.etaMinutes
            }

            updateOrderInStore(order.id) { curr ->
                curr.copy(
                    status = targetStatus.name,
                    driverName = assignedCourier?.nameAr ?: curr.driverName,
                    driverPhone = assignedCourier?.phone ?: curr.driverPhone,
                    driverProgress = nextProgress,
                    driverLat = nextLat,
                    driverLng = nextLng,
                    etaMinutes = nextEta,
                    cancelReason = if (targetStatus != OrderStatus.CANCELLED) null else curr.cancelReason,
                )
            }

            if (auth?.currentUser != null && repository != null) {
                repository.updateOrderStatus(
                    orderId = order.id,
                    newStatus = targetStatus,
                    driverName = assignedCourier?.nameAr ?: order.driverName.ifBlank { null },
                    driverPhone = assignedCourier?.phone ?: order.driverPhone.ifBlank { null },
                    driverProgress = nextProgress,
                    driverLat = nextLat,
                    driverLng = nextLng,
                    etaMinutes = nextEta,
                )
            }

            trackingJob?.cancel()
            trackingOrderId = null
            _snackbarMessage.value = "تحديث الطلب ${order.orderNumber}: ${targetStatus.labelAr}"
        }
    }

    fun updateDriverTrackingUrl(orderId: String, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            updateOrderInStore(orderId) { it.copy(driverTrackingUrl = "") }
            _snackbarMessage.value = "تم مسح رابط تتبع المندوب"
            return true
        }
        val normalized = WhatsAppAndGeoUtils.normalizeTrackingUrl(trimmed)
        if (normalized == null) {
            _snackbarMessage.value = "يرجى إدخال رابط تتبع صحيح (مثل رابط خرائط قوقل أو واتساب)"
            return false
        }
        updateOrderInStore(orderId) { it.copy(driverTrackingUrl = normalized) }
        _snackbarMessage.value = "تم حفظ رابط تتبع المندوب بنجاح وسيظهر للعميل فوراً"
        return true
    }

    fun cancelOrderByCustomer(orderId: String) {
        val order = _localOrders.value.firstOrNull { it.id == orderId } ?: return
        if (!order.canCustomerCancel) {
            _snackbarMessage.value = "لا يمكن إلغاء الطلب بعد بدء التوصيل"
            return
        }
        val reason = "تم إلغاء الطلب بناءً على رغبة العميل"
        viewModelScope.launch {
            updateOrderInStore(orderId) {
                it.copy(
                    status = OrderStatus.CANCELLED.name,
                    cancelReason = reason,
                    etaMinutes = 0L,
                )
            }
            if (auth?.currentUser != null && repository != null) {
                repository.updateOrderStatus(
                    orderId = order.id,
                    newStatus = OrderStatus.CANCELLED,
                    driverName = order.driverName.ifBlank { null },
                    driverPhone = order.driverPhone.ifBlank { null },
                    driverProgress = order.driverProgress,
                    driverLat = order.driverLat,
                    driverLng = order.driverLng,
                    etaMinutes = 0L,
                )
            }
            _snackbarMessage.value = "تم إلغاء الطلب ${order.orderNumber} بنجاح"
        }
    }

    fun rejectOrderByAdmin(orderId: String, reason: String) {
        val order = _localOrders.value.firstOrNull { it.id == orderId } ?: return
        val cleanReason = reason.trim().ifEmpty { "غير متوفر حالياً" }
        viewModelScope.launch {
            updateOrderInStore(orderId) {
                it.copy(
                    status = OrderStatus.CANCELLED.name,
                    cancelReason = cleanReason,
                    etaMinutes = 0L,
                )
            }
            if (auth?.currentUser != null && repository != null) {
                repository.updateOrderStatus(
                    orderId = order.id,
                    newStatus = OrderStatus.CANCELLED,
                    driverName = order.driverName.ifBlank { null },
                    driverPhone = order.driverPhone.ifBlank { null },
                    driverProgress = order.driverProgress,
                    driverLat = order.driverLat,
                    driverLng = order.driverLng,
                    etaMinutes = 0L,
                )
            }
            trackingJob?.cancel()
            trackingOrderId = null
            _snackbarMessage.value = "تم رفض الطلب ${order.orderNumber}: $cleanReason"
        }
    }

    fun startLiveCourierProgress(order: DeliveryOrder) {
        // Live courier tracking is now driven by the Admin's live tracking URL and explicit status buttons.
        if (order.driverTrackingUrl.isNotBlank()) {
            _snackbarMessage.value = "اضغط على زر تتبع موقع المندوب المباشر لفتح الخريطة"
        } else {
            _snackbarMessage.value = "بانتظار إرفاق رابط تتبع المندوب من إدارة المطعم"
        }
    }

    fun markSentViaWhatsApp(order: DeliveryOrder) {
        val nextChannel = if (order.parsedChannel == DispatchChannel.SERVER || order.parsedChannel == DispatchChannel.LOCAL_POS) {
            DispatchChannel.BOTH
        } else {
            order.parsedChannel
        }
        updateOrderInStore(order.id) { it.copy(sentVia = nextChannel.name) }
        if (auth?.currentUser != null && repository != null) {
            viewModelScope.launch {
                repository.markOrderSentVia(order.id, nextChannel)
            }
        }
    }

    fun submitRating(orderId: String, stars: Int, comment: String, tags: List<String>) {
        updateOrderInStore(orderId) {
            it.copy(
                ratingStars = stars.coerceIn(1, 5).toLong(),
                ratingComment = comment.trim().ifEmpty { null },
                ratingTags = tags,
            )
        }
        if (auth?.currentUser != null && repository != null) {
            viewModelScope.launch {
                repository.submitOrderRating(orderId, stars, comment, tags)
            }
        }
        _snackbarMessage.value = "شكراً لك! تم حفظ تقييمك بنجاح."
    }

    fun saveProfile(fullName: String, phone: String, addressText: String, branchId: String) {
        val d = _draft.value
        val profile = UserProfile(
            userId = auth?.currentUser?.uid ?: "local",
            fullName = fullName.trim(),
            phone = phone.trim(),
            addressText = addressText.trim(),
            preferredBranchId = branchId,
            lat = d.lat,
            lng = d.lng,
        )
        _userProfile.value = profile
        localStore.saveProfile(profile)
        _draft.update {
            it.copy(customerName = fullName.trim(), customerPhone = phone.trim(), addressText = addressText.trim())
        }
        if (auth?.currentUser != null && repository != null) {
            viewModelScope.launch {
                repository.saveUserProfile(
                    fullName = profile.fullName,
                    phone = profile.phone,
                    addressText = profile.addressText,
                    preferredBranchId = branchId,
                    lat = d.lat,
                    lng = d.lng,
                    hasExisting = true,
                )
            }
        }
        _snackbarMessage.value = "تم حفظ بياناتك بنجاح"
    }

    override fun onCleared() {
        super.onCleared()
        trackingJob?.cancel()
        cloudOrdersJob?.cancel()
    }
}
