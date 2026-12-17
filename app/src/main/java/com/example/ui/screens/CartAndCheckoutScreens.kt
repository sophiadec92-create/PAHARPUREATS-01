package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.seed.PaharpurSeedData
import com.example.ui.theme.*
import com.example.ui.viewmodel.CartState

@Composable
fun CartScreen(
    cart: CartState,
    coupons: List<Coupon>,
    onUpdateQuantity: (String, Int) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onProceedToCheckout: () -> Unit,
    onBrowseRestaurants: () -> Unit
) {
    var promoInput by remember { mutableStateOf("") }

    if (cart.items.isEmpty() || cart.restaurant == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingBag,
                    contentDescription = null,
                    tint = CrimsonRed.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp)
                )
                Text("Your PaharpurEats cart is empty", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Explore nearby kitchens in Paharpur and add your favourite biryani, karahi, or burgers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onBrowseRestaurants,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Explore Restaurants", color = Color.White)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CrimsonLight)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = CrimsonRed)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cart.restaurant.name, style = MaterialTheme.typography.titleMedium, color = DarkInk)
                        Text(
                            "Minimum order: Rs. ${cart.restaurant.minOrder.toInt()} • Est. ${cart.restaurant.prepTimeMinutes + 12} mins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk
                        )
                    }
                }
            }
        }

        items(cart.items, key = { it.key }) { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.menuItem.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = buildString {
                                append(item.selectedVariant)
                                if (item.selectedAddons.isNotEmpty()) append(" • ${item.selectedAddons.joinToString(", ")}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.instructions.isNotBlank()) {
                            Text("Note: ${item.instructions}", style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
                        }
                        Text("Rs. ${item.lineTotal.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonRed)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQuantity(item.key, -1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = CrimsonRed)
                            }
                            Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onUpdateQuantity(item.key, 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase", tint = CrimsonRed)
                            }
                        }
                    }
                }
            }
        }

        // Promo code section
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Apply Promo Code", style = MaterialTheme.typography.titleMedium)
                    if (cart.appliedCoupon != null) {
                        Surface(color = RatingGreenBg, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${cart.appliedCoupon.code} applied (-Rs. ${cart.discountAmount.toInt()})", color = RatingGreen, style = MaterialTheme.typography.labelLarge)
                                TextButton(onClick = onRemoveCoupon) { Text("Remove", color = CrimsonRed) }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = promoInput,
                                onValueChange = { promoInput = it.uppercase() },
                                placeholder = { Text("PAHARPUR20") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("promo_code_input")
                            )
                            Button(
                                onClick = { onApplyCoupon(promoInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp).testTag("apply_promo_button")
                            ) {
                                Text("Apply", color = Color.White)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            coupons.take(2).forEach { c ->
                                AssistChip(
                                    onClick = {
                                        promoInput = c.code
                                        onApplyCoupon(c.code)
                                    },
                                    label = { Text(c.code) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bill Summary
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bill Details", style = MaterialTheme.typography.titleMedium)
                    BillRow("Item Subtotal", "Rs. ${cart.subtotal.toInt()}")
                    BillRow("Delivery Fee", if (cart.deliveryFee == 0.0) "FREE" else "Rs. ${cart.deliveryFee.toInt()}")
                    BillRow("GST / Platform Tax (5%)", "Rs. ${cart.taxAmount.toInt()}")
                    if (cart.discountAmount > 0) {
                        BillRow("Promo Discount", "-Rs. ${cart.discountAmount.toInt()}", valueColor = RatingGreen)
                    }
                    HorizontalDivider()
                    BillRow("Grand Total", "Rs. ${cart.totalAmount.toInt()}", bold = true)
                }
            }
        }

        item {
            val meetsMinOrder = cart.subtotal >= cart.restaurant.minOrder
            if (!meetsMinOrder) {
                Text(
                    text = "Add Rs. ${(cart.restaurant.minOrder - cart.subtotal).toInt()} more to reach minimum order.",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonRed
                )
            }
            Button(
                onClick = onProceedToCheckout,
                enabled = meetsMinOrder,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("proceed_checkout_button")
            ) {
                Text("Proceed to Checkout • Rs. ${cart.totalAmount.toInt()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
    }
}

@Composable
private fun BillRow(label: String, value: String, bold: Boolean = false, valueColor: Color = Color.Unspecified) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cart: CartState,
    userProfile: UserProfile?,
    savedAddresses: List<SavedAddress>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSelectPayment: (PaymentMethod) -> Unit,
    onPlaceOrder: (name: String, phone: String, address: String, area: String, instructions: String) -> Unit
) {
    var name by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var phone by remember(userProfile) { mutableStateOf(userProfile?.phone?.ifBlank { "+92 300 0000000" } ?: "+92 300 0000000") }
    val defaultAddr = savedAddresses.firstOrNull { it.defaultAddress } ?: savedAddresses.firstOrNull()
    var streetAddress by remember(defaultAddr) { mutableStateOf(defaultAddr?.street ?: "House 14, Street 3, Near Jamia Masjid") }
    var selectedArea by remember(defaultAddr, cart.deliveryArea) { mutableStateOf(defaultAddr?.area ?: cart.deliveryArea) }
    var instructions by remember { mutableStateOf("") }
    var showAreaMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Delivery Details", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Customer Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Mobile Number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
            )

            ExposedDropdownMenuBox(
                expanded = showAreaMenu,
                onExpandedChange = { showAreaMenu = it }
            ) {
                OutlinedTextField(
                    value = selectedArea,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Paharpur Neighborhood / Pin") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showAreaMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = showAreaMenu, onDismissRequest = { showAreaMenu = false }) {
                    PaharpurSeedData.paharpurAreas.forEach { area ->
                        DropdownMenuItem(
                            text = { Text(area) },
                            onClick = {
                                selectedArea = area
                                showAreaMenu = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = streetAddress,
                onValueChange = { streetAddress = it },
                label = { Text("Full Street Address & Landmark") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
            )

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Delivery Instructions (e.g. call on arrival)") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Payment Method", style = MaterialTheme.typography.titleLarge)

            PaymentMethod.entries.forEach { method ->
                val selected = cart.paymentMethod == method
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectPayment(method) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) CrimsonLight else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, if (selected) CrimsonRed else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(selected = selected, onClick = { onSelectPayment(method) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(method.title, style = MaterialTheme.typography.titleSmall, color = if (selected) DarkInk else MaterialTheme.colorScheme.onSurface)
                            Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        }
                    }
                }
            }

            if (cart.paymentMethod != PaymentMethod.COD) {
                Surface(color = AmberBg, shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = AmberStatus)
                        Text(
                            text = "Provider Confirmation Guard: ${cart.paymentMethod.title} orders stay in 'Awaiting Provider Confirmation' until the payment gateway confirms settlement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkInk
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Order Summary (${cart.itemCount} items)", style = MaterialTheme.typography.titleMedium)
                    BillRow("Total Payable", "Rs. ${cart.totalAmount.toInt()}", bold = true)
                }
            }

            Button(
                onClick = { onPlaceOrder(name, phone, streetAddress, selectedArea, instructions) },
                enabled = !isBusy && name.trim().isNotEmpty() && phone.trim().length >= 4 && streetAddress.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("place_order_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Place Order • Rs. ${cart.totalAmount.toInt()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        }
    }
}
