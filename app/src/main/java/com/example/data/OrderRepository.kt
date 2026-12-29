package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong
import kotlin.random.Random

class OrderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً.")

    fun observeOrders(userId: String): Flow<List<DeliveryOrder>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        fullName: String,
        phone: String,
        addressText: String,
        preferredBranchId: String,
        lat: Double,
        lng: Double,
        hasExisting: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanAddress = addressText.trim().take(240)
            require(cleanName.isNotEmpty()) { "يرجى إدخال الاسم" }
            require(cleanPhone.length >= 7) { "يرجى إدخال رقم جوال صحيح" }
            require(cleanAddress.length >= 2) { "يرجى إدخال العنوان" }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            if (hasExisting) {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "phone" to cleanPhone,
                        "addressText" to cleanAddress,
                        "preferredBranchId" to preferredBranchId.take(40),
                        "lat" to lat.coerceIn(-90.0, 90.0),
                        "lng" to lng.coerceIn(-180.0, 180.0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to cleanName,
                        "phone" to cleanPhone,
                        "addressText" to cleanAddress,
                        "preferredBranchId" to preferredBranchId.take(40),
                        "lat" to lat.coerceIn(-90.0, 90.0),
                        "lng" to lng.coerceIn(-180.0, 180.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(
        branch: Branch,
        customerName: String,
        customerPhone: String,
        addressText: String,
        customerLat: Double,
        customerLng: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        cart: List<CartLine>,
        sentVia: DispatchChannel,
    ): Result<DeliveryOrder> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(20)
            val cleanAddress = addressText.trim().take(240)
            val cleanNotes = notes.trim().take(300)

            require(cleanName.length >= 2) { "يرجى إدخال اسم العميل (حرفان على الأقل)" }
            require(cleanPhone.length >= 7) { "يرجى إدخال رقم جوال صحيح" }
            require(cleanAddress.length >= 3) { "يرجى إدخال عنوان التوصيل" }
            require(cart.isNotEmpty() && cart.size <= 40) { "السلة فارغة أو تجاوزت الحد المسموح" }

            val codeNum = Random.nextInt(1000, 9999)
            val orderNumber = "MA-$codeNum"
            val invoiceNumber = "INV-2026-$codeNum"
            val subtotal = RestaurantCatalog.roundMoney(cart.sumOf { it.lineTotal })
            val deliveryFee = RestaurantCatalog.calculateDeliveryFee(subtotal)
            val vatAmount = RestaurantCatalog.calculateVat(subtotal, deliveryFee)
            val total = RestaurantCatalog.calculateGrandTotal(subtotal, deliveryFee)
            val distance = WhatsAppAndGeoUtils.distanceKm(branch.lat, branch.lng, customerLat, customerLng)
            val initialEta = (18 + (distance * 3.0).roundToLong()).coerceIn(15L, 65L)

            val orderLines = cart.map {
                OrderLine(
                    itemId = it.item.id,
                    name = it.item.nameAr,
                    variant = it.variant.labelAr,
                    unitPrice = it.variant.priceSar,
                    qty = it.qty.toLong(),
                )
            }

            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "invoiceNumber" to invoiceNumber,
                "branchId" to branch.id,
                "branchName" to branch.nameAr,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "addressText" to cleanAddress,
                "customerLat" to customerLat.coerceIn(-90.0, 90.0),
                "customerLng" to customerLng.coerceIn(-180.0, 180.0),
                "paymentMethod" to paymentMethod.name,
                "notes" to cleanNotes.ifEmpty { null },
                "items" to orderLines.map { it.toMap() },
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "vatAmount" to vatAmount,
                "total" to total,
                "status" to OrderStatus.NEW.name,
                "sentVia" to sentVia.name,
                "driverProgress" to 0.0,
                "driverLat" to branch.lat,
                "driverLng" to branch.lng,
                "etaMinutes" to initialEta,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            @Suppress("UNCHECKED_CAST")
            docRef.set(payload as Map<String, Any>).await()

            Result.success(
                DeliveryOrder(
                    id = docRef.id,
                    userId = uid,
                    orderNumber = orderNumber,
                    invoiceNumber = invoiceNumber,
                    branchId = branch.id,
                    branchName = branch.nameAr,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    addressText = cleanAddress,
                    customerLat = customerLat,
                    customerLng = customerLng,
                    paymentMethod = paymentMethod.name,
                    notes = cleanNotes,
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
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        driverName: String? = null,
        driverPhone: String? = null,
        driverProgress: Double? = null,
        driverLat: Double? = null,
        driverLng: Double? = null,
        etaMinutes: Long? = null,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank" }
            val updates = linkedMapOf<String, Any?>(
                "status" to newStatus.name,
                "driverName" to driverName?.take(60),
                "driverPhone" to driverPhone?.take(20),
                "driverProgress" to driverProgress?.coerceIn(0.0, 1.0),
                "driverLat" to driverLat?.coerceIn(-90.0, 90.0),
                "driverLng" to driverLng?.coerceIn(-180.0, 180.0),
                "etaMinutes" to etaMinutes?.coerceIn(0L, 180L),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            @Suppress("UNCHECKED_CAST")
            db.collection("orders").document(orderId).update(updates as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCourierPosition(
        orderId: String,
        progress: Double,
        lat: Double,
        lng: Double,
        etaMinutes: Long,
        delivered: Boolean = false,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            val updates = linkedMapOf<String, Any>(
                "driverProgress" to progress.coerceIn(0.0, 1.0),
                "driverLat" to lat.coerceIn(-90.0, 90.0),
                "driverLng" to lng.coerceIn(-180.0, 180.0),
                "etaMinutes" to etaMinutes.coerceIn(0L, 180L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (delivered) {
                updates["status"] = OrderStatus.DELIVERED.name
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markOrderSentVia(orderId: String, channel: DispatchChannel): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "sentVia" to channel.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitOrderRating(
        orderId: String,
        stars: Int,
        comment: String,
        tags: List<String>,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            val validStars = stars.coerceIn(1, 5).toLong()
            val updates = linkedMapOf<String, Any?>(
                "ratingStars" to validStars,
                "ratingComment" to comment.trim().take(400).ifEmpty { null },
                "ratingTags" to tags.take(8),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            @Suppress("UNCHECKED_CAST")
            db.collection("orders").document(orderId).update(updates as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
