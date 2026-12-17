package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppRole(val label: String) {
    CUSTOMER("Customer"),
    PARTNER("Restaurant Partner"),
    RIDER("Delivery Rider"),
    ADMIN("Super Admin");

    companion object {
        fun safeFrom(raw: String?): AppRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class OrderStatus(val title: String, val stepIndex: Int) {
    PLACED("Order Placed", 0),
    CONFIRMED("Confirmed", 1),
    PREPARING("Preparing", 2),
    READY("Food Ready", 3),
    RIDER_ASSIGNED("Rider Assigned", 4),
    PICKED_UP("Picked Up", 5),
    ON_THE_WAY("On the Way", 6),
    DELIVERED("Delivered", 7),
    CANCELLED("Cancelled", -1);

    companion object {
        fun safeFrom(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class PaymentMethod(val title: String, val subtitle: String) {
    COD("Cash on Delivery", "Pay cash to rider at doorstep"),
    JAZZCASH("JazzCash", "Mobile wallet (requires provider confirmation)"),
    EASYPAISA("Easypaisa", "Mobile wallet (requires provider confirmation)"),
    BANK("Bank Transfer", "IBFT / Raast transfer (requires verification)"),
    CARD("Debit / Credit Card", "Online gateway (requires 3DS confirmation)");

    companion object {
        fun safeFrom(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD
    }
}

enum class PaymentStatus(val title: String) {
    PENDING("Pay on Delivery"),
    AWAITING_CONFIRMATION("Awaiting Provider Confirmation"),
    CONFIRMED("Confirmed"),
    REFUNDED("Refunded"),
    FAILED("Failed");

    companion object {
        fun safeFrom(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "CUSTOMER",
    val walletBalance: Double = 0.0,
    val loyaltyPoints: Long = 0L,
    val referralCode: String = "",
    val preferredLanguage: String = "en",
    val darkMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val street: String = "",
    val area: String = "Main Bazaar, Paharpur",
    val landmark: String = "",
    val latitude: Double = 32.1045,
    val longitude: Double = 70.9718,
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "RESTAURANT",
    val targetId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val rating: Double = 4.5,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ORDER",
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoyaltyTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val points: Long = 0L,
    val type: String = "EARN",
    val description: String = "",
    val orderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Restaurant(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Pakistani Food",
    val area: String = "Main Bazaar, Paharpur",
    val phone: String = "",
    val openingHours: String = "10:00 AM",
    val closingHours: String = "11:30 PM",
    val deliveryFee: Double = 80.0,
    val minOrder: Double = 300.0,
    val prepTimeMinutes: Long = 25L,
    val rating: Double = 4.6,
    val reviewCount: Long = 0L,
    val commissionRate: Double = 12.0,
    val active: Boolean = true,
    val approved: Boolean = false,
    val featured: Boolean = false,
    val openNow: Boolean = true,
    val imageKey: String = "feast",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val restaurantId: String = "",
    val ownerId: String = "",
    val restaurantName: String = "",
    val category: String = "Pakistani Food",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val discountPercent: Long = 0L,
    val available: Boolean = true,
    val bestSeller: Boolean = false,
    val recommended: Boolean = false,
    val imageKey: String = "biryani",
    val variants: List<String> = listOf("Regular", "Large"),
    val addons: List<String> = listOf("Extra Cheese (+Rs. 120)", "Mint Raita (+Rs. 60)", "Garlic Mayo (+Rs. 50)"),
    val rating: Double = 4.6,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePrice(): Double {
        return if (discountPercent > 0) {
            (price * (100 - discountPercent) / 100.0)
        } else price
    }
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val menuItemId: String = "",
    val name: String = "",
    val variant: String = "Regular",
    val addons: List<String> = emptyList(),
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val instructions: String = ""
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val deliveryArea: String = "",
    val instructions: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val restaurantOwnerId: String = "",
    val restaurantArea: String = "",
    val riderId: String = "",
    val riderName: String = "",
    val riderPhone: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val promoCode: String = "",
    val paymentMethod: String = "COD",
    val paymentStatus: String = "PENDING",
    val status: String = "PLACED",
    val deliveryOtp: String = "4821",
    val qrToken: String = "",
    val prepTimeMinutes: Long = 25L,
    val etaMinutes: Long = 35L,
    val riderLat: Double = 32.1045,
    val riderLng: Double = 70.9718,
    val cancelReason: String = "",
    val refundStatus: String = "NONE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<OrderLineItem> {
        return items.map { map ->
            val addonsRaw = (map["addons"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            OrderLineItem(
                menuItemId = map["menuItemId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                variant = map["variant"] as? String ?: "Regular",
                addons = addonsRaw,
                quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
                unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                instructions = map["instructions"] as? String ?: ""
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DeliveryRequest(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val restaurantOwnerId: String = "",
    val restaurantArea: String = "",
    val deliveryArea: String = "",
    val payoutAmount: Double = 0.0,
    val status: String = "OPEN",
    val riderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RiderProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = "Motorbike",
    val vehicleNumber: String = "",
    val area: String = "Main Bazaar, Paharpur",
    val online: Boolean = false,
    val approvalStatus: String = "PENDING",
    val currentLat: Double = 32.1045,
    val currentLng: Double = 70.9718,
    val completedDeliveries: Long = 0L,
    val totalEarnings: Double = 0.0,
    val rating: Double = 4.8,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val restaurantId: String = "",
    val orderId: String = "",
    val rating: Double = 5.0,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryZone(
    @DocumentId val id: String = "",
    val name: String = "",
    val baseFee: Double = 80.0,
    val freeDeliveryAbove: Double = 1500.0,
    val estimatedMinutes: Long = 30L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val subject: String = "",
    val message: String = "",
    val orderId: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemSettings(
    @DocumentId val id: String = "",
    val commissionPercent: Double = 12.0,
    val taxPercent: Double = 5.0,
    val supportPhone: String = "+92 300 7242778",
    val announcement: String = "Free delivery above Rs. 1,500 across Paharpur!",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val key: String,
    val menuItem: MenuItem,
    val selectedVariant: String,
    val selectedAddons: List<String>,
    val addonExtraPrice: Double,
    val quantity: Int,
    val instructions: String
) {
    val unitPrice: Double get() = menuItem.effectivePrice() + addonExtraPrice
    val lineTotal: Double get() = unitPrice * quantity
}
