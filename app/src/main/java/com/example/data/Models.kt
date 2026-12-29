package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MenuCategory(val labelAr: String) {
    ALL("الكل"),
    NEW_OFFERS("جديدنا"),
    CHICKEN("قسم الدجاج"),
    MEAT("قسم اللحم"),
    PIGEON("قسم الحمام"),
    SIDES("الإيدامات"),
    SALADS("السلطات"),
    DESSERTS("قسم الحلا"),
    DRINKS("المشروبات"),
}

data class MenuVariant(
    val id: String,
    val labelAr: String,
    val priceSar: Double,
)

data class MenuItem(
    val id: String,
    val nameAr: String,
    val descriptionAr: String,
    val category: MenuCategory,
    @DrawableRes val imageRes: Int,
    val variants: List<MenuVariant>,
    val prepMinutes: Int,
    val calories: Int,
    val badgeAr: String? = null,
    val featured: Boolean = false,
    val customImagePath: String? = null,
    val available: Boolean = true,
)

data class Branch(
    val id: String,
    val nameAr: String,
    val districtAr: String,
    val addressAr: String,
    val phone: String,
    val hoursAr: String,
    val lat: Double,
    val lng: Double,
    val mapsUrl: String = "",
    val deliveryRadiusKm: Double = 10.0,
    val active: Boolean = true,
)

data class CartLine(
    val item: MenuItem,
    val variant: MenuVariant,
    val qty: Int,
) {
    val lineKey: String get() = "${item.id}_${variant.id}"
    val lineTotal: Double get() = variant.priceSar * qty
}

enum class PaymentMethod(val labelAr: String) {
    CASH("نقداً عند التوصيل"),
    MADA("شبكة (مدى) عند التوصيل");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod = when (raw) {
            CASH.name -> CASH
            MADA.name -> MADA
            else -> MADA
        }
    }
}

enum class OrderStatus(val labelAr: String, val stepIndex: Int) {
    NEW("طلب جديد", 0),
    PREPARING("قيد التحضير", 1),
    READY("جاهز للاستلام", 2),
    OUT_FOR_DELIVERY("قيد التوصيل", 3),
    DELIVERED("تم التوصيل", 4),
    CANCELLED("ملغي / مرفوض", -1);

    fun terminal(): Boolean = this == DELIVERED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class DispatchChannel(val labelAr: String) {
    LOCAL_POS("عبر التطبيق"),
    SERVER("عبر التطبيق"),
    WHATSAPP("عبر التطبيق"),
    BOTH("عبر التطبيق");

    companion object {
        fun fromRaw(raw: String?): DispatchChannel =
            entries.firstOrNull { it.name == raw } ?: SERVER
    }
}

@Keep
@IgnoreExtraProperties
data class OrderLine(
    val itemId: String = "",
    val name: String = "",
    val variant: String = "",
    val unitPrice: Double = 0.0,
    val qty: Long = 1L,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "name" to name,
        "variant" to variant,
        "unitPrice" to unitPrice,
        "qty" to qty,
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val addressText: String = "",
    val preferredBranchId: String = "laban",
    val lat: Double = 24.6425,
    val lng: Double = 46.5482,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val invoiceNumber: String = "",
    val branchId: String = "laban",
    val branchName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val addressText: String = "",
    val customerLat: Double = 24.6425,
    val customerLng: Double = 46.5482,
    val paymentMethod: String = PaymentMethod.MADA.name,
    val notes: String = "",
    val items: List<OrderLine> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 10.0,
    val vatAmount: Double = 0.0,
    val total: Double = 0.0,
    val status: String = OrderStatus.NEW.name,
    val sentVia: String = DispatchChannel.LOCAL_POS.name,
    val driverName: String = "",
    val driverPhone: String = "",
    val driverTrackingUrl: String = "",
    val driverProgress: Double = 0.0,
    val driverLat: Double = 24.6345,
    val driverLng: Double = 46.5401,
    val etaMinutes: Long = 28L,
    val cancelReason: String? = null,
    val ratingStars: Long? = null,
    val ratingComment: String? = null,
    val ratingTags: List<String>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPayment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val parsedChannel: DispatchChannel get() = DispatchChannel.fromRaw(sentVia)
    val alreadyRated: Boolean get() = ratingStars != null && ratingStars > 0L
    val canCustomerCancel: Boolean
        get() = parsedStatus == OrderStatus.NEW ||
            parsedStatus == OrderStatus.PREPARING ||
            parsedStatus == OrderStatus.READY
}

data class CourierProfile(
    val nameAr: String,
    val phone: String,
    val vehicleAr: String,
)
