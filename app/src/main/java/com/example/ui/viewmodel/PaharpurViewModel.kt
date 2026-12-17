package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.PaharpurRepository
import com.example.data.seed.PaharpurSeedData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CartState(
    val restaurant: Restaurant? = null,
    val items: List<CartItem> = emptyList(),
    val appliedCoupon: Coupon? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.COD,
    val deliveryArea: String = "Main Bazaar, Paharpur",
    val pendingRestaurantConflict: Pair<Restaurant, CartItem>? = null
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val subtotal: Double get() = items.sumOf { it.lineTotal }
    val deliveryFee: Double
        get() = when {
            items.isEmpty() -> 0.0
            subtotal >= 1500.0 -> 0.0
            else -> restaurant?.deliveryFee ?: 60.0
        }
    val taxAmount: Double get() = (subtotal * 0.05)
    val discountAmount: Double
        get() {
            val coupon = appliedCoupon ?: return 0.0
            if (subtotal < coupon.minOrderAmount) return 0.0
            val raw = if (coupon.discountType == "PERCENT") {
                subtotal * coupon.discountValue / 100.0
            } else {
                coupon.discountValue
            }
            return raw.coerceAtMost(coupon.maxDiscount).coerceAtMost(subtotal)
        }
    val totalAmount: Double get() = (subtotal + deliveryFee + taxAmount - discountAmount).coerceAtLeast(0.0)
}

class PaharpurViewModel(
    private val repo: PaharpurRepository,
    val currentUserId: String,
    val userEmail: String
) : ViewModel() {

    val isBootstrapAdmin: Boolean = userEmail.equals("sophiadec92@gmail.com", ignoreCase = true)

    private val _activeRole = MutableStateFlow(AppRole.CUSTOMER)
    val activeRole: StateFlow<AppRole> = _activeRole.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedArea = MutableStateFlow("Main Bazaar, Paharpur")
    val selectedArea: StateFlow<String> = _selectedArea.asStateFlow()

    private val _filterOpenOnly = MutableStateFlow(false)
    val filterOpenOnly: StateFlow<Boolean> = _filterOpenOnly.asStateFlow()

    private val _filterTopRated = MutableStateFlow(false)
    val filterTopRated: StateFlow<Boolean> = _filterTopRated.asStateFlow()

    private val _cartState = MutableStateFlow(CartState())
    val cartState: StateFlow<CartState> = _cartState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private inline fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("PaharpurVM", "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> = repo.observeUserProfile(currentUserId).toUiState("profile")
    val restaurants: StateFlow<UiState<List<Restaurant>>> = repo.observeActiveRestaurants(currentUserId).toUiState("restaurants")
    val menuItems: StateFlow<UiState<List<MenuItem>>> = repo.observeAvailableMenuItems(currentUserId).toUiState("menu items")
    val customerOrders: StateFlow<UiState<List<Order>>> = repo.observeCustomerOrders(currentUserId).toUiState("orders")
    val addresses: StateFlow<UiState<List<SavedAddress>>> = repo.observeAddresses(currentUserId).toUiState("addresses")
    val favorites: StateFlow<UiState<List<FavoriteItem>>> = repo.observeFavorites(currentUserId).toUiState("favorites")
    val notifications: StateFlow<UiState<List<UserNotification>>> = repo.observeNotifications(currentUserId).toUiState("notifications")
    val coupons: StateFlow<UiState<List<Coupon>>> = repo.observeActiveCoupons(currentUserId).toUiState("coupons")
    val deliveryZones: StateFlow<UiState<List<DeliveryZone>>> = repo.observeDeliveryZones(currentUserId).toUiState("delivery zones")
    val supportTickets: StateFlow<UiState<List<SupportTicket>>> = repo.observeSupportTickets(currentUserId).toUiState("support tickets")

    // Partner streams
    val partnerRestaurants: StateFlow<UiState<List<Restaurant>>> = repo.observePartnerRestaurants(currentUserId).toUiState("partner restaurants")
    val partnerMenuItems: StateFlow<UiState<List<MenuItem>>> = repo.observePartnerMenuItems(currentUserId).toUiState("partner menu")
    val partnerOrders: StateFlow<UiState<List<Order>>> = repo.observePartnerOrders(currentUserId).toUiState("partner orders")

    // Rider streams
    val riderProfile: StateFlow<UiState<RiderProfile?>> = repo.observeRiderProfile(currentUserId).toUiState("rider profile")
    val openDeliveryRequests: StateFlow<UiState<List<DeliveryRequest>>> = repo.observeOpenDeliveryRequests(currentUserId).toUiState("open deliveries")
    val riderOrders: StateFlow<UiState<List<Order>>> = repo.observeRiderOrders(currentUserId).toUiState("rider deliveries")

    // Admin streams
    val adminOrders: StateFlow<UiState<List<Order>>> = repo.observeAdminOrders(currentUserId).toUiState("admin orders")
    val adminRestaurants: StateFlow<UiState<List<Restaurant>>> = repo.observeAllRestaurantsAdmin(currentUserId).toUiState("admin restaurants")
    val adminRiders: StateFlow<UiState<List<RiderProfile>>> = repo.observeAllRidersAdmin(currentUserId).toUiState("admin riders")
    val adminUsers: StateFlow<UiState<List<UserProfile>>> = repo.observeAllUsersAdmin(currentUserId).toUiState("admin users")
    val auditLogs: StateFlow<UiState<List<AuditLog>>> = repo.observeAuditLogsAdmin(currentUserId).toUiState("audit logs")

    init {
        viewModelScope.launch {
            repo.ensureUserProfile()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun switchRole(role: AppRole) {
        _activeRole.value = role
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectArea(area: String) {
        _selectedArea.value = area
        _cartState.update { it.copy(deliveryArea = area) }
    }

    fun toggleOpenOnly() {
        _filterOpenOnly.update { !it }
    }

    fun toggleTopRated() {
        _filterTopRated.update { !it }
    }

    // --- CART MANAGEMENT WITH RESTAURANT VALIDATION ---

    fun addToCart(
        restaurant: Restaurant,
        menuItem: MenuItem,
        variant: String,
        addons: List<String>,
        addonExtraPrice: Double,
        quantity: Int,
        instructions: String
    ) {
        val current = _cartState.value
        val key = "${menuItem.id}|$variant|${addons.sorted().joinToString(",")}"
        val newItem = CartItem(
            key = key,
            menuItem = menuItem,
            selectedVariant = variant,
            selectedAddons = addons,
            addonExtraPrice = addonExtraPrice,
            quantity = quantity.coerceAtLeast(1),
            instructions = instructions
        )
        if (current.restaurant != null && current.restaurant.id != restaurant.id && current.items.isNotEmpty()) {
            _cartState.update { it.copy(pendingRestaurantConflict = restaurant to newItem) }
            return
        }
        mergeIntoCart(restaurant, newItem)
        _snackbarMessage.value = "${menuItem.name} added to cart"
    }

    fun confirmReplaceCartRestaurant() {
        val conflict = _cartState.value.pendingRestaurantConflict ?: return
        _cartState.update {
            it.copy(
                restaurant = conflict.first,
                items = listOf(conflict.second),
                appliedCoupon = null,
                pendingRestaurantConflict = null
            )
        }
        _snackbarMessage.value = "Cart updated for ${conflict.first.name}"
    }

    fun dismissCartConflict() {
        _cartState.update { it.copy(pendingRestaurantConflict = null) }
    }

    private fun mergeIntoCart(restaurant: Restaurant, newItem: CartItem) {
        _cartState.update { state ->
            val existingIndex = state.items.indexOfFirst { it.key == newItem.key }
            val updated = if (existingIndex >= 0) {
                state.items.toMutableList().apply {
                    val old = this[existingIndex]
                    this[existingIndex] = old.copy(quantity = old.quantity + newItem.quantity)
                }
            } else {
                state.items + newItem
            }
            state.copy(restaurant = restaurant, items = updated)
        }
    }

    fun updateCartQuantity(key: String, delta: Int) {
        _cartState.update { state ->
            val updated = state.items.mapNotNull { item ->
                if (item.key == key) {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty)
                } else item
            }
            state.copy(
                items = updated,
                restaurant = if (updated.isEmpty()) null else state.restaurant,
                appliedCoupon = if (updated.isEmpty()) null else state.appliedCoupon
            )
        }
    }

    fun applyCouponCode(code: String) {
        val trimmed = code.trim().uppercase()
        val availableCoupons = (coupons.value as? UiState.Success)?.data ?: PaharpurSeedData.starterCoupons()
        val match = availableCoupons.firstOrNull { it.code.equals(trimmed, ignoreCase = true) && it.active }
        if (match == null) {
            _snackbarMessage.value = "Invalid or expired promo code"
            return
        }
        if (_cartState.value.subtotal < match.minOrderAmount) {
            _snackbarMessage.value = "Minimum order Rs. ${match.minOrderAmount.toInt()} required for ${match.code}"
            return
        }
        _cartState.update { it.copy(appliedCoupon = match) }
        _snackbarMessage.value = "Coupon ${match.code} applied!"
    }

    fun removeCoupon() {
        _cartState.update { it.copy(appliedCoupon = null) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _cartState.update { it.copy(paymentMethod = method) }
    }

    fun reorderFromPastOrder(order: Order) {
        val allRestaurants = (restaurants.value as? UiState.Success)?.data.orEmpty()
        val allItems = (menuItems.value as? UiState.Success)?.data.orEmpty()
        val rest = allRestaurants.firstOrNull { it.id == order.restaurantId }
        if (rest == null) {
            _snackbarMessage.value = "${order.restaurantName} is currently unavailable"
            return
        }
        val mapped = order.parsedItems().mapNotNull { line ->
            val menu = allItems.firstOrNull { it.id == line.menuItemId } ?: return@mapNotNull null
            CartItem(
                key = "${menu.id}|${line.variant}|${line.addons.sorted().joinToString(",")}",
                menuItem = menu,
                selectedVariant = line.variant,
                selectedAddons = line.addons,
                addonExtraPrice = 0.0,
                quantity = line.quantity.toInt().coerceAtLeast(1),
                instructions = line.instructions
            )
        }
        if (mapped.isEmpty()) {
            _snackbarMessage.value = "Items from this order are no longer on the menu"
            return
        }
        _cartState.update {
            it.copy(restaurant = rest, items = mapped, appliedCoupon = null)
        }
        _snackbarMessage.value = "Loaded ${mapped.size} item(s) into your cart"
    }

    // --- ORDERS & CHECKOUT ---

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryArea: String,
        instructions: String,
        onOrderCreated: (String) -> Unit
    ) {
        val cart = _cartState.value
        val rest = cart.restaurant
        if (rest == null || cart.items.isEmpty()) {
            _snackbarMessage.value = "Your cart is empty"
            return
        }
        if (cart.subtotal < rest.minOrder) {
            _snackbarMessage.value = "Minimum order for ${rest.name} is Rs. ${rest.minOrder.toInt()}"
            return
        }
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = repo.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                deliveryArea = deliveryArea,
                instructions = instructions,
                restaurant = rest,
                cartItems = cart.items,
                subtotal = cart.subtotal,
                deliveryFee = cart.deliveryFee,
                taxAmount = cart.taxAmount,
                discountAmount = cart.discountAmount,
                totalAmount = cart.totalAmount,
                promoCode = cart.appliedCoupon?.code ?: "",
                paymentMethod = cart.paymentMethod
            )
            _isActionLoading.value = false
            res.onSuccess { orderId ->
                _cartState.value = CartState(deliveryArea = _selectedArea.value)
                _snackbarMessage.value = if (cart.paymentMethod == PaymentMethod.COD) {
                    "Order placed! Pay cash upon delivery."
                } else {
                    "Order placed! Payment is awaiting ${cart.paymentMethod.title} provider confirmation."
                }
                onOrderCreated(orderId)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to place order"
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            repo.cancelOrder(orderId, reason)
                .onSuccess { _snackbarMessage.value = "Order cancelled" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Cannot cancel order" }
        }
    }

    // --- USER PROFILE, ADDRESSES, FAVORITES, SUPPORT ---

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateUserPreferences(currentUserId, darkMode = enabled)
        }
    }

    fun toggleLanguage(lang: String) {
        viewModelScope.launch {
            repo.updateUserPreferences(currentUserId, preferredLanguage = lang)
        }
    }

    fun updateProfileInfo(name: String, phone: String) {
        viewModelScope.launch {
            repo.updateUserPreferences(currentUserId, displayName = name, phone = phone)
                .onSuccess { _snackbarMessage.value = "Profile saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    fun addAddress(label: String, street: String, area: String, landmark: String) {
        viewModelScope.launch {
            repo.saveAddress(currentUserId, label, street, area, landmark, true)
                .onSuccess { _snackbarMessage.value = "Address saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save address" }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repo.deleteAddress(currentUserId, addressId)
        }
    }

    fun toggleFavoriteRestaurant(restaurant: Restaurant) {
        viewModelScope.launch {
            repo.toggleFavorite(
                userId = currentUserId,
                targetType = "RESTAURANT",
                targetId = restaurant.id,
                title = restaurant.name,
                subtitle = "${restaurant.category} • ${restaurant.area}",
                rating = restaurant.rating
            )
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repo.markNotificationRead(currentUserId, notifId)
        }
    }

    fun submitReview(restaurantId: String, orderId: String, rating: Double, comment: String) {
        val name = (userProfile.value as? UiState.Success)?.data?.displayName ?: "Customer"
        viewModelScope.launch {
            repo.submitReview(name, restaurantId, orderId, rating, comment)
                .onSuccess { _snackbarMessage.value = "Review submitted!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to submit review" }
        }
    }

    fun observeReviews(restaurantId: String): Flow<List<Review>> =
        repo.observeReviewsForRestaurant(currentUserId, restaurantId)

    fun createSupportTicket(subject: String, message: String, orderId: String = "") {
        val name = (userProfile.value as? UiState.Success)?.data?.displayName ?: "Customer"
        viewModelScope.launch {
            repo.createSupportTicket(name, subject, message, orderId)
                .onSuccess { _snackbarMessage.value = "Support ticket opened" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to open ticket" }
        }
    }

    // --- PARTNER ACTIONS ---

    fun registerRestaurant(
        name: String,
        description: String,
        category: String,
        area: String,
        phone: String,
        deliveryFee: Double,
        minOrder: Double,
        prepTime: Long
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val key = when (category.lowercase()) {
                "biryani", "pakistani food" -> "biryani"
                "burgers", "pizza", "fast food" -> "burger"
                "bbq", "shawarma", "chinese" -> "bbq"
                else -> "feast"
            }
            repo.registerRestaurant(name, description, category, area, phone, deliveryFee, minOrder, prepTime, key)
                .onSuccess { _snackbarMessage.value = "Restaurant registered!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Registration failed" }
            _isActionLoading.value = false
        }
    }

    fun toggleRestaurantOpen(restaurantId: String, openNow: Boolean) {
        viewModelScope.launch {
            repo.toggleRestaurantOpen(restaurantId, openNow)
        }
    }

    fun saveMenuItem(
        existingId: String?,
        restaurant: Restaurant,
        name: String,
        description: String,
        category: String,
        price: Double,
        discountPercent: Long,
        available: Boolean
    ) {
        viewModelScope.launch {
            val key = when (category.lowercase()) {
                "biryani", "pakistani food", "desserts" -> "biryani"
                "burgers", "pizza", "fast food", "deals and combos" -> "burger"
                "bbq", "shawarma", "chinese" -> "bbq"
                else -> "feast"
            }
            repo.saveMenuItem(existingId, restaurant, name, description, category, price, discountPercent, available, key)
                .onSuccess { _snackbarMessage.value = "Menu item saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save item" }
        }
    }

    fun toggleMenuItemAvailability(itemId: String, available: Boolean) {
        viewModelScope.launch {
            repo.toggleMenuItemAvailability(itemId, available)
        }
    }

    fun deleteMenuItem(itemId: String) {
        viewModelScope.launch {
            repo.deleteMenuItem(itemId)
                .onSuccess { _snackbarMessage.value = "Menu item deleted" }
        }
    }

    fun updatePartnerOrderStatus(orderId: String, newStatus: OrderStatus, prepTimeMinutes: Long = 25L) {
        viewModelScope.launch {
            repo.updateOrderStatusByPartner(orderId, newStatus, prepTimeMinutes)
                .onSuccess { _snackbarMessage.value = "Order updated to ${newStatus.title}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    // --- RIDER ACTIONS ---

    fun registerRider(name: String, phone: String, vehicleType: String, vehicleNumber: String, area: String) {
        viewModelScope.launch {
            _isActionLoading.value = true
            repo.registerRider(name, phone, vehicleType, vehicleNumber, area)
                .onSuccess { _snackbarMessage.value = "Rider profile registered!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to register rider" }
            _isActionLoading.value = false
        }
    }

    fun toggleRiderOnline(online: Boolean) {
        viewModelScope.launch {
            repo.toggleRiderOnline(online)
        }
    }

    fun claimDelivery(request: DeliveryRequest, rider: RiderProfile) {
        viewModelScope.launch {
            repo.claimDeliveryRequest(request, rider)
                .onSuccess { _snackbarMessage.value = "Delivery #${request.orderNumber} assigned to you!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to claim delivery" }
        }
    }

    fun advanceRiderOrder(order: Order, nextStatus: OrderStatus, enteredOtp: String? = null) {
        if (nextStatus == OrderStatus.DELIVERED && enteredOtp != null && enteredOtp.trim() != order.deliveryOtp) {
            _snackbarMessage.value = "Invalid Delivery OTP. Ask customer for 4-digit OTP."
            return
        }
        viewModelScope.launch {
            val eta = when (nextStatus) {
                OrderStatus.PICKED_UP -> 18L
                OrderStatus.ON_THE_WAY -> 10L
                OrderStatus.DELIVERED -> 0L
                else -> 25L
            }
            val latDelta = when (nextStatus) {
                OrderStatus.PICKED_UP -> 32.1060
                OrderStatus.ON_THE_WAY -> 32.1085
                else -> 32.1102
            }
            val lngDelta = when (nextStatus) {
                OrderStatus.PICKED_UP -> 70.9730
                OrderStatus.ON_THE_WAY -> 70.9752
                else -> 70.9768
            }
            repo.updateRiderOrderStatus(order, nextStatus, latDelta, lngDelta, eta)
                .onSuccess { _snackbarMessage.value = "Delivery marked ${nextStatus.title}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update delivery" }
        }
    }

    // --- ADMIN & SEED ACTIONS ---

    fun seedCatalog() {
        viewModelScope.launch {
            _isActionLoading.value = true
            repo.seedPaharpurCatalog()
                .onSuccess { _snackbarMessage.value = "PaharpurEats catalog loaded into live Firestore!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to seed catalog" }
            _isActionLoading.value = false
        }
    }

    fun adminApproveRestaurant(restaurantId: String, approved: Boolean) {
        viewModelScope.launch {
            repo.adminApproveRestaurant(restaurantId, approved)
                .onSuccess { _snackbarMessage.value = if (approved) "Restaurant approved" else "Approval revoked" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Admin action failed" }
        }
    }

    fun adminApproveRider(riderId: String, status: String) {
        viewModelScope.launch {
            repo.adminUpdateRiderApproval(riderId, status)
                .onSuccess { _snackbarMessage.value = "Rider status set to $status" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Admin action failed" }
        }
    }

    fun adminUpdatePayment(orderId: String, paymentStatus: PaymentStatus, refundStatus: String) {
        viewModelScope.launch {
            repo.adminRefundOrConfirmPayment(orderId, paymentStatus, refundStatus)
                .onSuccess { _snackbarMessage.value = "Payment updated to ${paymentStatus.title}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminCreateCoupon(code: String, title: String, discountType: String, discountValue: Double, minOrder: Double) {
        viewModelScope.launch {
            repo.adminCreateCoupon(code, title, discountType, discountValue, minOrder)
                .onSuccess { _snackbarMessage.value = "Coupon created" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create coupon" }
        }
    }

    fun adminResolveTicket(ticketId: String, reply: String, status: String) {
        viewModelScope.launch {
            repo.adminResolveTicket(ticketId, reply, status)
                .onSuccess { _snackbarMessage.value = "Ticket updated" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update ticket" }
        }
    }
}
