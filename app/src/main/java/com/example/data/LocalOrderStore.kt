package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date

/**
 * Lightweight on-device persistence keeping orders, delivery profile, onboarding state,
 * and hashed admin credentials ready offline while syncing with Firestore when linked.
 */
class LocalOrderStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("madghout_1000_store", Context.MODE_PRIVATE)

    fun loadOrders(): List<DeliveryOrder> {
        val raw = prefs.getString(KEY_ORDERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList<DeliveryOrder> {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val itemsArr = o.optJSONArray("items") ?: JSONArray()
                    val lines = buildList<OrderLine> {
                        for (j in 0 until itemsArr.length()) {
                            val li = itemsArr.getJSONObject(j)
                            add(
                                OrderLine(
                                    itemId = li.optString("itemId"),
                                    name = li.optString("name"),
                                    variant = li.optString("variant"),
                                    unitPrice = li.optDouble("unitPrice", 0.0),
                                    qty = li.optLong("qty", 1L),
                                )
                            )
                        }
                    }
                    val tagsArr = o.optJSONArray("ratingTags")
                    val tags: List<String>? = if (tagsArr != null) {
                        buildList<String> {
                            for (k in 0 until tagsArr.length()) add(tagsArr.optString(k))
                        }
                    } else null

                    val createdMillis = o.optLong("createdMillis", System.currentTimeMillis())
                    val updatedMillis = o.optLong("updatedMillis", createdMillis)
                    val stars: Long? = if (o.has("ratingStars") && !o.isNull("ratingStars")) o.optLong("ratingStars") else null
                    val comment: String? = if (o.has("ratingComment") && !o.isNull("ratingComment")) o.optString("ratingComment") else null
                    val cancelReason: String? = if (o.has("cancelReason") && !o.isNull("cancelReason")) o.optString("cancelReason").takeIf { it.isNotBlank() } else null

                    add(
                        DeliveryOrder(
                            id = o.optString("id"),
                            userId = o.optString("userId", "local"),
                            orderNumber = o.optString("orderNumber"),
                            invoiceNumber = o.optString("invoiceNumber"),
                            branchId = o.optString("branchId", "laban"),
                            branchName = o.optString("branchName", RestaurantCatalog.mainBranch.nameAr),
                            customerName = o.optString("customerName"),
                            customerPhone = o.optString("customerPhone"),
                            addressText = o.optString("addressText"),
                            customerLat = o.optDouble("customerLat", 24.6425),
                            customerLng = o.optDouble("customerLng", 46.5482),
                            paymentMethod = o.optString("paymentMethod", PaymentMethod.MADA.name),
                            notes = o.optString("notes", ""),
                            items = lines,
                            subtotal = o.optDouble("subtotal", 0.0),
                            deliveryFee = o.optDouble("deliveryFee", 10.0),
                            vatAmount = o.optDouble("vatAmount", 0.0),
                            total = o.optDouble("total", 0.0),
                            status = o.optString("status", OrderStatus.NEW.name),
                            sentVia = o.optString("sentVia", DispatchChannel.LOCAL_POS.name),
                            driverName = o.optString("driverName", ""),
                            driverPhone = o.optString("driverPhone", ""),
                            driverTrackingUrl = o.optString("driverTrackingUrl", ""),
                            driverProgress = o.optDouble("driverProgress", 0.0),
                            driverLat = o.optDouble("driverLat", RestaurantCatalog.mainBranch.lat),
                            driverLng = o.optDouble("driverLng", RestaurantCatalog.mainBranch.lng),
                            etaMinutes = o.optLong("etaMinutes", 25L),
                            cancelReason = cancelReason,
                            ratingStars = stars,
                            ratingComment = comment,
                            ratingTags = tags,
                            createdAt = Timestamp(Date(createdMillis)),
                            updatedAt = Timestamp(Date(updatedMillis)),
                        )
                    )
                }
            }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveOrders(orders: List<DeliveryOrder>) {
        val arr = JSONArray()
        orders.forEach { order ->
            val itemsArr = JSONArray()
            order.items.forEach { line ->
                itemsArr.put(
                    JSONObject().apply {
                        put("itemId", line.itemId)
                        put("name", line.name)
                        put("variant", line.variant)
                        put("unitPrice", line.unitPrice)
                        put("qty", line.qty)
                    }
                )
            }
            val obj = JSONObject().apply {
                put("id", order.id)
                put("userId", order.userId)
                put("orderNumber", order.orderNumber)
                put("invoiceNumber", order.invoiceNumber)
                put("branchId", order.branchId)
                put("branchName", order.branchName)
                put("customerName", order.customerName)
                put("customerPhone", order.customerPhone)
                put("addressText", order.addressText)
                put("customerLat", order.customerLat)
                put("customerLng", order.customerLng)
                put("paymentMethod", order.paymentMethod)
                put("notes", order.notes)
                put("items", itemsArr)
                put("subtotal", order.subtotal)
                put("deliveryFee", order.deliveryFee)
                put("vatAmount", order.vatAmount)
                put("total", order.total)
                put("status", order.status)
                put("sentVia", order.sentVia)
                put("driverName", order.driverName)
                put("driverPhone", order.driverPhone)
                put("driverTrackingUrl", order.driverTrackingUrl)
                put("driverProgress", order.driverProgress)
                put("driverLat", order.driverLat)
                put("driverLng", order.driverLng)
                put("etaMinutes", order.etaMinutes)
                if (!order.cancelReason.isNullOrBlank()) put("cancelReason", order.cancelReason)
                if (order.ratingStars != null) put("ratingStars", order.ratingStars)
                if (order.ratingComment != null) put("ratingComment", order.ratingComment)
                if (order.ratingTags != null) put("ratingTags", JSONArray(order.ratingTags))
                put("createdMillis", order.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                put("updatedMillis", order.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_ORDERS, arr.toString()).apply()
    }

    fun loadProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return try {
            val o = JSONObject(raw)
            UserProfile(
                userId = "local",
                fullName = o.optString("fullName"),
                phone = o.optString("phone"),
                addressText = o.optString("addressText"),
                preferredBranchId = o.optString("preferredBranchId", "laban"),
                lat = o.optDouble("lat", RestaurantCatalog.mainBranch.lat + 0.012),
                lng = o.optDouble("lng", RestaurantCatalog.mainBranch.lng + 0.008),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("fullName", profile.fullName)
            put("phone", profile.phone)
            put("addressText", profile.addressText)
            put("preferredBranchId", profile.preferredBranchId)
            put("lat", profile.lat)
            put("lng", profile.lng)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    fun loadDeliveryRadiusKm(): Double =
        prefs.getFloat(KEY_RADIUS_KM, RestaurantCatalog.DEFAULT_DELIVERY_RADIUS_KM.toFloat()).toDouble()

    fun saveDeliveryRadiusKm(km: Double) {
        prefs.edit().putFloat(KEY_RADIUS_KM, km.coerceIn(2.0, 40.0).toFloat()).apply()
    }

    fun hasSeenOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    fun verifyAdminCredentials(username: String, password: String): Boolean {
        val savedUser = prefs.getString(KEY_ADMIN_USER, DEFAULT_ADMIN_USER) ?: DEFAULT_ADMIN_USER
        val savedHash = prefs.getString(KEY_ADMIN_PASS_HASH, null) ?: sha256(DEFAULT_ADMIN_PASS)
        return username.trim().equals(savedUser, ignoreCase = true) && sha256(password) == savedHash
    }

    fun currentAdminUsername(): String =
        prefs.getString(KEY_ADMIN_USER, DEFAULT_ADMIN_USER) ?: DEFAULT_ADMIN_USER

    fun updateAdminCredentials(newUsername: String, newPassword: String) {
        val cleanUser = newUsername.trim().ifEmpty { DEFAULT_ADMIN_USER }
        val editor = prefs.edit().putString(KEY_ADMIN_USER, cleanUser)
        if (newPassword.isNotBlank()) {
            editor.putString(KEY_ADMIN_PASS_HASH, sha256(newPassword))
        }
        editor.apply()
    }

    fun loadMenuItems(): List<MenuItem> {
        val raw = prefs.getString(KEY_MENU_ITEMS, null) ?: return RestaurantCatalog.menuItems
        return try {
            val arr = JSONArray(raw)
            val loaded = buildList<MenuItem> {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val variantsArr = o.optJSONArray("variants") ?: JSONArray()
                    val variants = buildList<MenuVariant> {
                        for (j in 0 until variantsArr.length()) {
                            val v = variantsArr.getJSONObject(j)
                            add(
                                MenuVariant(
                                    id = v.optString("id", "v$j"),
                                    labelAr = v.optString("labelAr", "قياسي"),
                                    priceSar = v.optDouble("priceSar", 0.0),
                                )
                            )
                        }
                    }.ifEmpty { listOf(MenuVariant("std", "قياسي", 0.0)) }

                    val catName = o.optString("category", MenuCategory.CHICKEN.name)
                    val category = MenuCategory.entries.firstOrNull { it.name == catName } ?: MenuCategory.CHICKEN
                    val imageKey = o.optString("imageKey", "img_hero_madghout")
                    val customPath = if (o.has("customImagePath") && !o.isNull("customImagePath")) {
                        o.optString("customImagePath").takeIf { it.isNotBlank() && File(it).exists() }
                    } else null
                    val badge = if (o.has("badgeAr") && !o.isNull("badgeAr")) {
                        o.optString("badgeAr").takeIf { it.isNotBlank() }
                    } else null

                    add(
                        MenuItem(
                            id = o.optString("id"),
                            nameAr = o.optString("nameAr"),
                            descriptionAr = o.optString("descriptionAr"),
                            category = category,
                            imageRes = drawableResForKey(imageKey),
                            variants = variants,
                            prepMinutes = o.optInt("prepMinutes", 15),
                            calories = o.optInt("calories", 400),
                            badgeAr = badge,
                            featured = o.optBoolean("featured", false),
                            customImagePath = customPath,
                            available = o.optBoolean("available", true),
                        )
                    )
                }
            }
            if (loaded.isEmpty()) RestaurantCatalog.menuItems else loaded
        } catch (_: Exception) {
            RestaurantCatalog.menuItems
        }
    }

    fun saveMenuItems(items: List<MenuItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val variantsArr = JSONArray()
            item.variants.forEach { v ->
                variantsArr.put(
                    JSONObject().apply {
                        put("id", v.id)
                        put("labelAr", v.labelAr)
                        put("priceSar", v.priceSar)
                    }
                )
            }
            val obj = JSONObject().apply {
                put("id", item.id)
                put("nameAr", item.nameAr)
                put("descriptionAr", item.descriptionAr)
                put("category", item.category.name)
                put("imageKey", keyForDrawableRes(item.imageRes))
                put("variants", variantsArr)
                put("prepMinutes", item.prepMinutes)
                put("calories", item.calories)
                if (!item.badgeAr.isNullOrBlank()) put("badgeAr", item.badgeAr)
                put("featured", item.featured)
                if (!item.customImagePath.isNullOrBlank()) put("customImagePath", item.customImagePath)
                put("available", item.available)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_MENU_ITEMS, arr.toString()).apply()
    }

    fun resetMenuItems(): List<MenuItem> {
        prefs.edit().remove(KEY_MENU_ITEMS).apply()
        val imagesDir = File(appContext.filesDir, "menu_images")
        if (imagesDir.exists()) imagesDir.deleteRecursively()
        return RestaurantCatalog.menuItems
    }

    fun copyPickedImageToInternalStorage(uri: Uri, itemId: String): String? {
        return try {
            val dir = File(appContext.filesDir, "menu_images").apply { mkdirs() }
            val safeId = itemId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dest = File(dir, "${safeId}_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(("madghout1000:$input").toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_ORDERS = "orders_json"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_RADIUS_KM = "delivery_radius_km"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_ADMIN_USER = "admin_username"
        private const val KEY_ADMIN_PASS_HASH = "admin_password_hash"
        private const val KEY_MENU_ITEMS = "custom_menu_items_json"
        private const val DEFAULT_ADMIN_USER = "admin"
        private const val DEFAULT_ADMIN_PASS = "1000"

        val presetImages: List<Pair<String, Int>> = listOf(
            "مضغوط دجاج" to R.drawable.img_hero_madghout,
            "مضغوط حاشي" to R.drawable.img_hashi_madghout,
            "مندي ومظبي" to R.drawable.img_chicken_madhbi,
            "كنافة وحلا" to R.drawable.img_kunafa_sides,
            "مضغوط العقبة" to R.drawable.img_promo_aqaba,
            "واجهة المطعم" to R.drawable.img_storefront,
        )

        fun keyForDrawableRes(resId: Int): String = when (resId) {
            R.drawable.img_hero_madghout -> "img_hero_madghout"
            R.drawable.img_hashi_madghout -> "img_hashi_madghout"
            R.drawable.img_chicken_madhbi -> "img_chicken_madhbi"
            R.drawable.img_kunafa_sides -> "img_kunafa_sides"
            R.drawable.img_promo_aqaba -> "img_promo_aqaba"
            R.drawable.img_storefront -> "img_storefront"
            else -> "img_hero_madghout"
        }

        fun drawableResForKey(key: String): Int = when (key) {
            "img_hero_madghout" -> R.drawable.img_hero_madghout
            "img_hashi_madghout" -> R.drawable.img_hashi_madghout
            "img_chicken_madhbi" -> R.drawable.img_chicken_madhbi
            "img_kunafa_sides" -> R.drawable.img_kunafa_sides
            "img_promo_aqaba" -> R.drawable.img_promo_aqaba
            "img_storefront" -> R.drawable.img_storefront
            else -> R.drawable.img_hero_madghout
        }
    }
}
