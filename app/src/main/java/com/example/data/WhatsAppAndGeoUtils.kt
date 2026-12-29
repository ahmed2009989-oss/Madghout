package com.example.data

import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object WhatsAppAndGeoUtils {

    fun formatSar(amount: Double): String =
        String.format(Locale.US, "%.2f", amount) + " ر.س"

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun isWithinDeliveryZone(branch: Branch, lat: Double, lng: Double, radiusKm: Double): Boolean =
        distanceKm(branch.lat, branch.lng, lat, lng) <= radiusKm

    fun nearestBranch(lat: Double, lng: Double): Branch =
        RestaurantCatalog.branches
            .filter { it.active }
            .minByOrNull { distanceKm(lat, lng, it.lat, it.lng) }
            ?: RestaurantCatalog.mainBranch

    suspend fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("ar", "SA"))
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                } catch (_: Exception) {
                    null
                }
            }
        }

        if (address == null) return null
        val city = address.locality ?: address.subAdminArea ?: ""
        val district = address.subLocality?.takeIf { it.isNotBlank() && it != city } ?: ""
        val street = address.thoroughfare?.takeIf { it.isNotBlank() && it != district && it != city } ?: ""
        val feature = address.featureName?.takeIf {
            it.isNotBlank() && it != street && it != district && it != city && !it.all { c -> c.isDigit() }
        } ?: ""

        val parts = buildList {
            if (city.isNotBlank()) add(city)
            if (district.isNotBlank()) add(district)
            if (street.isNotBlank()) add(street)
            else if (feature.isNotBlank()) add(feature)
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" - ")
        } else {
            address.getAddressLine(0)?.takeIf { it.isNotBlank() }
        }
    }

    fun extractDistrictLabel(address: String): String {
        val cleaned = address.trim()
        if (cleaned.isBlank()) return "الرياض • حدد موقعك"
        val segments = cleaned.split("-", "،", ",", "•").map { it.trim() }.filter { it.isNotBlank() }
        val nonGeneric = segments.firstOrNull { seg ->
            seg != "الرياض" && seg != "المملكة العربية السعودية" && seg != "السعودية" && !seg.startsWith("موقع GPS")
        }
        return when {
            nonGeneric != null -> nonGeneric.take(28)
            segments.isNotEmpty() -> segments.first().take(28)
            else -> cleaned.take(28)
        }
    }

    fun normalizeTrackingUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return try {
            val uri = Uri.parse(candidate)
            val scheme = uri.scheme?.lowercase(Locale.US)
            if ((scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()) {
                uri.toString()
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun buildOrderWhatsAppMessage(order: DeliveryOrder): String {
        val sb = StringBuilder()
        sb.appendLine("🔥 *طلب جديد - ${RestaurantCatalog.BRAND_NAME_AR}*")
        sb.appendLine("رقم الطلب: *${order.orderNumber}*")
        sb.appendLine("رقم الفاتورة: ${order.invoiceNumber}")
        sb.appendLine("الفرع: ${order.branchName}")
        sb.appendLine("━━━━━━━━━━━━━━")
        sb.appendLine("👤 الاسم: ${order.customerName}")
        sb.appendLine("📱 الجوال: ${order.customerPhone}")
        sb.appendLine("📍 العنوان: ${order.addressText}")
        sb.appendLine("🗺️ موقع العميل على Google Maps:")
        sb.appendLine("https://maps.google.com/?q=${order.customerLat},${order.customerLng}")
        sb.appendLine("━━━━━━━━━━━━━━")
        sb.appendLine("🍽️ *الأصناف المطلوبة:*")
        order.items.forEach { line ->
            val lineTotal = line.unitPrice * line.qty
            sb.appendLine("• ${line.qty}× ${line.name} (${line.variant}) = ${formatSar(lineTotal)}")
        }
        if (order.notes.isNotBlank()) {
            sb.appendLine("📝 ملاحظات: ${order.notes}")
        }
        sb.appendLine("━━━━━━━━━━━━━━")
        sb.appendLine("المجموع الفرعي (شامل الضريبة): ${formatSar(order.subtotal)}")
        sb.appendLine("رسوم التوصيل: ${formatSar(order.deliveryFee)}")
        sb.appendLine("منها ضريبة القيمة المضافة (15%): ${formatSar(order.vatAmount)}")
        sb.appendLine("💰 *الإجمالي شامل الضريبة: ${formatSar(order.total)}*")
        sb.appendLine("طريقة الدفع: ${order.parsedPayment.labelAr}")
        sb.appendLine("الرقم الضريبي: ${RestaurantCatalog.VAT_NUMBER}")
        return sb.toString()
    }

    fun buildDraftWhatsAppMessage(
        branch: Branch,
        customerName: String,
        customerPhone: String,
        addressText: String,
        lat: Double,
        lng: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        cart: List<CartLine>,
    ): String {
        val subtotal = RestaurantCatalog.roundMoney(cart.sumOf { it.lineTotal })
        val delivery = RestaurantCatalog.calculateDeliveryFee(subtotal)
        val vat = RestaurantCatalog.calculateVat(subtotal, delivery)
        val total = RestaurantCatalog.calculateGrandTotal(subtotal, delivery)
        val draftOrder = DeliveryOrder(
            orderNumber = "WA-مباشر",
            invoiceNumber = "طلب واتساب",
            branchId = branch.id,
            branchName = branch.nameAr,
            customerName = customerName.ifBlank { "عميل جديد" },
            customerPhone = customerPhone.ifBlank { "غير محدد" },
            addressText = addressText.ifBlank { "تم تحديد الموقع بالإحداثيات" },
            customerLat = lat,
            customerLng = lng,
            paymentMethod = paymentMethod.name,
            notes = notes,
            items = cart.map {
                OrderLine(
                    itemId = it.item.id,
                    name = it.item.nameAr,
                    variant = it.variant.labelAr,
                    unitPrice = it.variant.priceSar,
                    qty = it.qty.toLong(),
                )
            },
            subtotal = subtotal,
            deliveryFee = delivery,
            vatAmount = vat,
            total = total,
        )
        return buildOrderWhatsAppMessage(draftOrder)
    }

    fun openWhatsAppOrder(context: Context, message: String, phone: String = RestaurantCatalog.WHATSAPP_NUMBER): Boolean {
        return try {
            val cleanPhone = phone.replace("+", "").replace(" ", "").trim()
            val encoded = URLEncoder.encode(message, "UTF-8")
            val uri = Uri.parse("https://wa.me/$cleanPhone?text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح واتساب على هذا الجهاز", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openDialer(context: Context, phone: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح تطبيق الاتصال", Toast.LENGTH_SHORT).show()
        }
    }

    fun openMaps(context: Context, lat: Double, lng: Double, label: String) {
        try {
            val encodedLabel = URLEncoder.encode(label, "UTF-8")
            val uri = Uri.parse("https://maps.google.com/?q=$lat,$lng($encodedLabel)")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح الخرائط", Toast.LENGTH_SHORT).show()
        }
    }

    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح الرابط", Toast.LENGTH_SHORT).show()
        }
    }
}
