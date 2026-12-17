package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.*
import com.example.data.seed.PaharpurSeedData
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import kotlin.random.Random

class PaharpurRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isBootstrapAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == "sophiadec92@gmail.com"
    }

    private inline fun <T> guardFlow(
        path: String,
        op: OperationType,
        uid: String,
        crossinline block: () -> Flow<T>
    ): Flow<T> = flow {
        emitAll(
            block().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, op, path)
                }
                throw error
            }
        )
    }

    // --- USER PROFILE & PREFERENCES ---

    suspend fun ensureUserProfile(): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Paharpur Foodie").take(80)
                val email = (user.email ?: "").take(160)
                val refCode = "PHR${uid.take(5).uppercase()}"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email,
                    "phone" to (user.phoneNumber ?: "").take(24),
                    "role" to "CUSTOMER",
                    "walletBalance" to 0.0,
                    "loyaltyPoints" to 150L,
                    "referralCode" to refCode,
                    "preferredLanguage" to "en",
                    "darkMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                // Add welcome notification
                db.collection("users").document(uid).collection("notifications").document()
                    .set(
                        mapOf(
                            "userId" to uid,
                            "title" to "Welcome to PaharpurEats!",
                            "body" to "You received 150 loyalty points. Use code PAHARPUR20 for 20% off!",
                            "type" to "PROMO",
                            "unread" to true,
                            "createdAt" to FieldValue.serverTimestamp()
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

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        guardFlow("users/$userId", OperationType.GET, userId) {
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun updateUserPreferences(
        userId: String,
        displayName: String? = null,
        phone: String? = null,
        preferredLanguage: String? = null,
        darkMode: Boolean? = null
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot update another user's profile." }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.let { updates["displayName"] = it.trim().take(80).ifEmpty { "Paharpur Foodie" } }
            phone?.let { updates["phone"] = it.trim().take(24) }
            preferredLanguage?.let { updates["preferredLanguage"] = if (it == "ur") "ur" else "en" }
            darkMode?.let { updates["darkMode"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ADDRESSES, FAVORITES, NOTIFICATIONS, LOYALTY ---

    fun observeAddresses(userId: String): Flow<List<SavedAddress>> =
        guardFlow("users/$userId/addresses", OperationType.LIST, userId) {
            db.collection("users").document(userId).collection("addresses")
                .snapshots()
                .map { it.toObjects(SavedAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun saveAddress(userId: String, label: String, street: String, area: String, landmark: String, makeDefault: Boolean): Result<Unit> {
        val path = "users/$userId/addresses"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(label.trim().length in 1..40) { "Label must be 1..40 chars" }
            require(street.trim().length in 2..200) { "Street must be 2..200 chars" }
            require(area.trim().length in 2..80) { "Area must be 2..80 chars" }
            val payload = mapOf(
                "userId" to uid,
                "label" to label.trim(),
                "street" to street.trim(),
                "area" to area.trim(),
                "landmark" to landmark.trim().take(120),
                "latitude" to 32.1045,
                "longitude" to 70.9718,
                "defaultAddress" to makeDefault,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("addresses").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val path = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        guardFlow("users/$userId/favorites", OperationType.LIST, userId) {
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { it.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun toggleFavorite(userId: String, targetType: String, targetId: String, title: String, subtitle: String, rating: Double): Result<Unit> {
        val favDocId = "${targetType.lowercase()}_$targetId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$userId/favorites/$favDocId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(uid).collection("favorites").document(favDocId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "title" to title.take(120),
                    "subtitle" to subtitle.take(160),
                    "rating" to rating.coerceIn(0.0, 5.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<UserNotification>> =
        guardFlow("users/$userId/notifications", OperationType.LIST, userId) {
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notifId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("unread" to false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLoyaltyTransactions(userId: String): Flow<List<LoyaltyTransaction>> =
        guardFlow("users/$userId/loyalty_transactions", OperationType.LIST, userId) {
            db.collection("users").document(userId).collection("loyalty_transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LoyaltyTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    // --- RESTAURANTS & MENU ITEMS ---

    fun observeActiveRestaurants(userId: String): Flow<List<Restaurant>> =
        guardFlow("restaurants", OperationType.LIST, userId) {
            db.collection("restaurants")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                }
        }

    fun observePartnerRestaurants(userId: String): Flow<List<Restaurant>> =
        guardFlow("restaurants", OperationType.LIST, userId) {
            db.collection("restaurants")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    fun observeAllRestaurantsAdmin(userId: String): Flow<List<Restaurant>> =
        guardFlow("restaurants", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("restaurants")
            } else {
                db.collection("restaurants").whereEqualTo("active", true)
            }
            query.snapshots().map {
                it.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeAvailableMenuItems(userId: String): Flow<List<MenuItem>> =
        guardFlow("menu_items", OperationType.LIST, userId) {
            db.collection("menu_items")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    fun observePartnerMenuItems(userId: String): Flow<List<MenuItem>> =
        guardFlow("menu_items", OperationType.LIST, userId) {
            db.collection("menu_items")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    suspend fun registerRestaurant(
        name: String,
        description: String,
        category: String,
        area: String,
        phone: String,
        deliveryFee: Double,
        minOrder: Double,
        prepTimeMinutes: Long,
        imageKey: String
    ): Result<String> {
        var path = "restaurants"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..100) { "Restaurant name must be 2..100 chars" }
            val docRef = db.collection("restaurants").document()
            path = docRef.path
            val isAdmin = isBootstrapAdminEmail()
            val payload = mapOf(
                "ownerId" to uid,
                "name" to name.trim(),
                "description" to description.trim().take(500),
                "category" to category.trim().take(50),
                "area" to area.trim().take(80),
                "phone" to phone.trim().take(24),
                "openingHours" to "10:00 AM",
                "closingHours" to "11:30 PM",
                "deliveryFee" to deliveryFee.coerceIn(0.0, 2000.0),
                "minOrder" to minOrder.coerceIn(0.0, 10000.0),
                "prepTimeMinutes" to prepTimeMinutes.coerceIn(5L, 180L),
                "rating" to 4.7,
                "reviewCount" to 1L,
                "commissionRate" to 12.0,
                "active" to true,
                "approved" to isAdmin,
                "featured" to false,
                "openNow" to true,
                "imageKey" to imageKey.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRestaurantOpen(restaurantId: String, openNow: Boolean): Result<Unit> {
        val path = "restaurants/$restaurantId"
        return try {
            requireUserId()
            db.collection("restaurants").document(restaurantId).update(
                mapOf("openNow" to openNow, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminApproveRestaurant(restaurantId: String, approved: Boolean, active: Boolean = true): Result<Unit> {
        val path = "restaurants/$restaurantId"
        return try {
            val uid = requireUserId()
            db.collection("restaurants").document(restaurantId).update(
                mapOf("approved" to approved, "active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            appendAuditLog(uid, "APPROVE_RESTAURANT", "restaurants", restaurantId, "approved=$approved active=$active")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMenuItem(
        existingId: String?,
        restaurant: Restaurant,
        name: String,
        description: String,
        category: String,
        price: Double,
        discountPercent: Long,
        available: Boolean,
        imageKey: String
    ): Result<Unit> {
        var path = "menu_items"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..100) { "Dish name must be 2..100 chars" }
            require(price >= 1.0 && price <= 50000.0) { "Price must be between 1 and 50000" }
            if (existingId.isNullOrBlank()) {
                val docRef = db.collection("menu_items").document()
                path = docRef.path
                val payload = mapOf(
                    "restaurantId" to restaurant.id,
                    "ownerId" to uid,
                    "restaurantName" to restaurant.name.take(100),
                    "category" to category.take(50),
                    "name" to name.trim(),
                    "description" to description.trim().take(400),
                    "price" to price,
                    "discountPercent" to discountPercent.coerceIn(0L, 90L),
                    "available" to available,
                    "bestSeller" to false,
                    "recommended" to true,
                    "imageKey" to imageKey.take(120),
                    "variants" to listOf("Regular", "Large"),
                    "addons" to listOf("Extra Cheese (+Rs. 120)", "Mint Raita (+Rs. 60)"),
                    "rating" to 4.6,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                path = "menu_items/$existingId"
                db.collection("menu_items").document(existingId).update(
                    mapOf(
                        "name" to name.trim(),
                        "description" to description.trim().take(400),
                        "category" to category.take(50),
                        "price" to price,
                        "discountPercent" to discountPercent.coerceIn(0L, 90L),
                        "available" to available,
                        "imageKey" to imageKey.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMenuItemAvailability(itemId: String, available: Boolean): Result<Unit> {
        val path = "menu_items/$itemId"
        return try {
            requireUserId()
            db.collection("menu_items").document(itemId).update(
                mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> {
        val path = "menu_items/$itemId"
        return try {
            requireUserId()
            db.collection("menu_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS & REAL-TIME TRACKING ---

    fun observeCustomerOrders(userId: String): Flow<List<Order>> =
        guardFlow("orders", OperationType.LIST, userId) {
            db.collection("orders")
                .whereEqualTo("customerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    fun observePartnerOrders(userId: String): Flow<List<Order>> =
        guardFlow("orders", OperationType.LIST, userId) {
            db.collection("orders")
                .whereEqualTo("restaurantOwnerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    fun observeRiderOrders(userId: String): Flow<List<Order>> =
        guardFlow("orders", OperationType.LIST, userId) {
            db.collection("orders")
                .whereEqualTo("riderId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    fun observeAdminOrders(userId: String): Flow<List<Order>> =
        guardFlow("orders", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("orders")
            } else {
                db.collection("orders").whereEqualTo("customerId", userId)
            }
            query.snapshots().map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    fun observeOpenDeliveryRequests(userId: String): Flow<List<DeliveryRequest>> =
        guardFlow("delivery_requests", OperationType.LIST, userId) {
            db.collection("delivery_requests")
                .whereEqualTo("status", "OPEN")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryArea: String,
        instructions: String,
        restaurant: Restaurant,
        cartItems: List<CartItem>,
        subtotal: Double,
        deliveryFee: Double,
        taxAmount: Double,
        discountAmount: Double,
        totalAmount: Double,
        promoCode: String,
        paymentMethod: PaymentMethod
    ): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Cart is empty" }
            require(customerName.trim().length in 1..80) { "Customer name required" }
            require(customerPhone.trim().length in 4..24) { "Valid mobile number required" }
            require(deliveryAddress.trim().length in 3..250) { "Delivery address required" }

            val orderRef = db.collection("orders").document()
            path = orderRef.path
            val orderNum = "PHR-${Random.nextInt(10000, 99999)}"
            val otp = Random.nextInt(1000, 9999).toString()
            val qrToken = "QR-${orderRef.id.take(8).uppercase()}-$otp"
            val commission = (subtotal * restaurant.commissionRate / 100.0).coerceAtLeast(0.0)
            // Payment is NEVER marked successful until provider confirms it
            val initialPaymentStatus = if (paymentMethod == PaymentMethod.COD) {
                PaymentStatus.PENDING.name
            } else {
                PaymentStatus.AWAITING_CONFIRMATION.name
            }

            val lineMaps = cartItems.map { ci ->
                mapOf(
                    "menuItemId" to ci.menuItem.id,
                    "name" to ci.menuItem.name,
                    "variant" to ci.selectedVariant,
                    "addons" to ci.selectedAddons,
                    "quantity" to ci.quantity.toLong(),
                    "unitPrice" to ci.unitPrice,
                    "instructions" to ci.instructions
                )
            }

            val orderPayload = mapOf(
                "orderNumber" to orderNum,
                "customerId" to uid,
                "customerName" to customerName.trim().take(80),
                "customerPhone" to customerPhone.trim().take(24),
                "deliveryAddress" to deliveryAddress.trim().take(250),
                "deliveryArea" to deliveryArea.trim().take(80),
                "instructions" to instructions.trim().take(250),
                "restaurantId" to restaurant.id,
                "restaurantName" to restaurant.name.take(100),
                "restaurantOwnerId" to restaurant.ownerId,
                "restaurantArea" to restaurant.area.take(80),
                "riderId" to "",
                "riderName" to "",
                "riderPhone" to "",
                "items" to lineMaps,
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "taxAmount" to taxAmount,
                "discountAmount" to discountAmount,
                "totalAmount" to totalAmount,
                "commissionAmount" to commission,
                "promoCode" to promoCode.trim().take(32),
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to initialPaymentStatus,
                "status" to OrderStatus.PLACED.name,
                "deliveryOtp" to otp,
                "qrToken" to qrToken,
                "prepTimeMinutes" to restaurant.prepTimeMinutes,
                "etaMinutes" to (restaurant.prepTimeMinutes + 15L),
                "riderLat" to 32.1045,
                "riderLng" to 70.9718,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val dispatchPayload = mapOf(
                "orderId" to orderRef.id,
                "orderNumber" to orderNum,
                "restaurantId" to restaurant.id,
                "restaurantName" to restaurant.name.take(100),
                "restaurantOwnerId" to restaurant.ownerId,
                "restaurantArea" to restaurant.area.take(80),
                "deliveryArea" to deliveryArea.trim().take(80),
                "payoutAmount" to (deliveryFee.coerceAtLeast(60.0)),
                "status" to "OPEN",
                "riderId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            batch.set(db.collection("delivery_requests").document(orderRef.id), dispatchPayload)
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "Order $orderNum Placed",
                    "body" to "Sent to ${restaurant.name}. Delivery OTP: $otp",
                    "type" to "ORDER",
                    "unread" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "cancelReason" to reason.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusByPartner(orderId: String, newStatus: OrderStatus, prepTimeMinutes: Long): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.name,
                    "prepTimeMinutes" to prepTimeMinutes.coerceIn(5L, 180L),
                    "etaMinutes" to (prepTimeMinutes + 12L).coerceIn(10L, 180L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDeliveryRequest(request: DeliveryRequest, rider: RiderProfile): Result<Unit> {
        val path = "orders/${request.orderId}"
        return try {
            val uid = requireUserId()
            check(uid == rider.userId)
            val batch = db.batch()
            batch.update(
                db.collection("delivery_requests").document(request.orderId),
                mapOf(
                    "status" to "CLAIMED",
                    "riderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("orders").document(request.orderId),
                mapOf(
                    "riderId" to uid,
                    "riderName" to rider.name.take(80),
                    "riderPhone" to rider.phone.take(24),
                    "status" to OrderStatus.RIDER_ASSIGNED.name,
                    "riderLat" to rider.currentLat,
                    "riderLng" to rider.currentLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRiderOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        newLat: Double,
        newLng: Double,
        etaMinutes: Long
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "riderLat" to newLat,
                "riderLng" to newLng,
                "etaMinutes" to etaMinutes.coerceIn(0L, 180L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == OrderStatus.DELIVERED && order.paymentMethod == PaymentMethod.COD.name) {
                updates["paymentStatus"] = PaymentStatus.CONFIRMED.name
            }
            val batch = db.batch()
            batch.update(db.collection("orders").document(order.id), updates)
            if (newStatus == OrderStatus.DELIVERED) {
                batch.update(
                    db.collection("delivery_requests").document(order.id),
                    mapOf("status" to "COMPLETED", "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("riders").document(uid),
                    mapOf(
                        "completedDeliveries" to FieldValue.increment(1L),
                        "totalEarnings" to FieldValue.increment(order.deliveryFee.coerceAtLeast(60.0)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- RIDER PROFILE ---

    fun observeRiderProfile(userId: String): Flow<RiderProfile?> =
        guardFlow("riders/$userId", OperationType.GET, userId) {
            db.collection("riders").document(userId)
                .snapshots()
                .map { it.toObject(RiderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeAllRidersAdmin(userId: String): Flow<List<RiderProfile>> =
        guardFlow("riders", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("riders")
            } else {
                db.collection("riders").whereEqualTo("userId", userId)
            }
            query.snapshots().map {
                it.toObjects(RiderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    suspend fun registerRider(name: String, phone: String, vehicleType: String, vehicleNumber: String, area: String): Result<Unit> {
        var path = "riders"
        return try {
            val uid = requireUserId()
            path = "riders/$uid"
            require(name.trim().length in 2..80)
            require(phone.trim().length in 4..24)
            val isAdmin = isBootstrapAdminEmail()
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim(),
                "phone" to phone.trim(),
                "vehicleType" to vehicleType.trim().take(30),
                "vehicleNumber" to vehicleNumber.trim().take(30),
                "area" to area.trim().take(80),
                "online" to true,
                "approvalStatus" to if (isAdmin) "APPROVED" else "PENDING",
                "currentLat" to 32.1045,
                "currentLng" to 70.9718,
                "completedDeliveries" to 0L,
                "totalEarnings" to 0.0,
                "rating" to 4.9,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("riders").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRiderOnline(online: Boolean): Result<Unit> {
        var path = "riders"
        return try {
            val uid = requireUserId()
            path = "riders/$uid"
            db.collection("riders").document(uid).update(
                mapOf("online" to online, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRiderApproval(riderId: String, approvalStatus: String): Result<Unit> {
        val path = "riders/$riderId"
        return try {
            val uid = requireUserId()
            db.collection("riders").document(riderId).update(
                mapOf("approvalStatus" to approvalStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            appendAuditLog(uid, "RIDER_APPROVAL", "riders", riderId, "status=$approvalStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- REVIEWS, COUPONS, ZONES, SUPPORT, ADMIN ---

    fun observeReviewsForRestaurant(userId: String, restaurantId: String): Flow<List<Review>> =
        guardFlow("reviews", OperationType.LIST, userId) {
            db.collection("reviews")
                .whereEqualTo("restaurantId", restaurantId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    suspend fun submitReview(userName: String, restaurantId: String, orderId: String, rating: Double, comment: String): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            require(comment.trim().length in 2..400) { "Review comment must be 2..400 chars" }
            val ref = db.collection("reviews").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "userName" to userName.trim().take(80).ifEmpty { "Customer" },
                "restaurantId" to restaurantId,
                "orderId" to orderId,
                "rating" to rating.coerceIn(1.0, 5.0),
                "comment" to comment.trim(),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { (it as? String)?.isNotEmpty() ?: true }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveCoupons(userId: String): Flow<List<Coupon>> =
        guardFlow("coupons", OperationType.LIST, userId) {
            db.collection("coupons")
                .whereEqualTo("active", true)
                .snapshots()
                .map { it.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeDeliveryZones(userId: String): Flow<List<DeliveryZone>> =
        guardFlow("delivery_zones", OperationType.LIST, userId) {
            db.collection("delivery_zones")
                .whereEqualTo("active", true)
                .snapshots()
                .map { it.toObjects(DeliveryZone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> =
        guardFlow("support_tickets", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("support_tickets")
            } else {
                db.collection("support_tickets").whereEqualTo("userId", userId)
            }
            query.snapshots().map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    suspend fun createSupportTicket(userName: String, subject: String, message: String, orderId: String): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            require(subject.trim().length in 2..120)
            require(message.trim().length in 2..1000)
            val ref = db.collection("support_tickets").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "userName" to userName.trim().take(80).ifEmpty { "Customer" },
                "subject" to subject.trim(),
                "message" to message.trim(),
                "orderId" to orderId.trim().take(128),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { (it as? String)?.isNotEmpty() ?: true }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveTicket(ticketId: String, reply: String, status: String): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            val uid = requireUserId()
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "adminReply" to reply.trim().take(1000),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(uid, "RESOLVE_TICKET", "support_tickets", ticketId, "status=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRefundOrConfirmPayment(orderId: String, paymentStatus: PaymentStatus, refundStatus: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "paymentStatus" to paymentStatus.name,
                    "refundStatus" to refundStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(uid, "PAYMENT_UPDATE", "orders", orderId, "payment=${paymentStatus.name} refund=$refundStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCoupon(code: String, title: String, discountType: String, discountValue: Double, minOrder: Double): Result<Unit> {
        var path = "coupons"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(20)
            require(cleanCode.length >= 2)
            val ref = db.collection("coupons").document("coupon_${cleanCode.lowercase()}")
            path = ref.path
            ref.set(
                mapOf(
                    "code" to cleanCode,
                    "title" to title.trim().take(100),
                    "description" to "$title across PaharpurEats",
                    "discountType" to discountType,
                    "discountValue" to discountValue.coerceIn(1.0, 10000.0),
                    "minOrderAmount" to minOrder.coerceIn(0.0, 50000.0),
                    "maxDiscount" to if (discountType == "PERCENT") 500.0 else discountValue,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(uid, "CREATE_COUPON", "coupons", ref.id, "code=$cleanCode")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersAdmin(userId: String): Flow<List<UserProfile>> =
        guardFlow("users", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("users")
            } else {
                db.collection("users").whereEqualTo("userId", userId)
            }
            query.snapshots().map {
                it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeAuditLogsAdmin(userId: String): Flow<List<AuditLog>> =
        guardFlow("audit_logs", OperationType.LIST, userId) {
            val query = if (isBootstrapAdminEmail()) {
                db.collection("audit_logs")
            } else {
                db.collection("audit_logs").whereEqualTo("actorId", userId)
            }
            query.snapshots().map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        }

    private suspend fun appendAuditLog(actorId: String, action: String, targetCollection: String, targetId: String, details: String) {
        try {
            val email = auth.currentUser?.email ?: ""
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorEmail" to email.take(160),
                    "action" to action.take(80),
                    "targetCollection" to targetCollection.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }

    suspend fun seedPaharpurCatalog(): Result<Unit> {
        var path = "restaurants"
        return try {
            val uid = requireUserId()
            val restBatch = db.batch()
            PaharpurSeedData.starterRestaurants(uid).forEach { r ->
                path = "restaurants/${r.id}"
                restBatch.set(
                    db.collection("restaurants").document(r.id),
                    mapOf(
                        "ownerId" to uid,
                        "name" to r.name,
                        "description" to r.description,
                        "category" to r.category,
                        "area" to r.area,
                        "phone" to r.phone,
                        "openingHours" to r.openingHours,
                        "closingHours" to r.closingHours,
                        "deliveryFee" to r.deliveryFee,
                        "minOrder" to r.minOrder,
                        "prepTimeMinutes" to r.prepTimeMinutes,
                        "rating" to r.rating,
                        "reviewCount" to r.reviewCount,
                        "commissionRate" to r.commissionRate,
                        "active" to true,
                        "approved" to isBootstrapAdminEmail(),
                        "featured" to r.featured,
                        "openNow" to true,
                        "imageKey" to r.imageKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            restBatch.commit().await()

            val itemBatch = db.batch()
            PaharpurSeedData.starterMenuItems(uid).forEach { m ->
                path = "menu_items/${m.id}"
                itemBatch.set(
                    db.collection("menu_items").document(m.id),
                    mapOf(
                        "restaurantId" to m.restaurantId,
                        "ownerId" to uid,
                        "restaurantName" to m.restaurantName,
                        "category" to m.category,
                        "name" to m.name,
                        "description" to m.description,
                        "price" to m.price,
                        "discountPercent" to m.discountPercent,
                        "available" to true,
                        "bestSeller" to m.bestSeller,
                        "recommended" to m.recommended,
                        "imageKey" to m.imageKey,
                        "variants" to m.variants,
                        "addons" to m.addons,
                        "rating" to m.rating,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (isBootstrapAdminEmail()) {
                PaharpurSeedData.starterCoupons().forEach { c ->
                    itemBatch.set(
                        db.collection("coupons").document(c.id),
                        mapOf(
                            "code" to c.code,
                            "title" to c.title,
                            "description" to c.description,
                            "discountType" to c.discountType,
                            "discountValue" to c.discountValue,
                            "minOrderAmount" to c.minOrderAmount,
                            "maxDiscount" to c.maxDiscount,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                PaharpurSeedData.starterDeliveryZones().forEach { z ->
                    itemBatch.set(
                        db.collection("delivery_zones").document(z.id),
                        mapOf(
                            "name" to z.name,
                            "baseFee" to z.baseFee,
                            "freeDeliveryAbove" to z.freeDeliveryAbove,
                            "estimatedMinutes" to z.estimatedMinutes,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            itemBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
