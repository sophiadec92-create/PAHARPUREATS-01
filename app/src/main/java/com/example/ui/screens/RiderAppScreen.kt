package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryRequest
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.RiderProfile
import com.example.data.seed.PaharpurSeedData
import com.example.ui.components.LivePaharpurMapCanvas
import com.example.ui.theme.*

@Composable
fun RiderAppScreen(
    riderProfile: RiderProfile?,
    openRequests: List<DeliveryRequest>,
    riderOrders: List<Order>,
    isBusy: Boolean,
    onRegisterRider: (name: String, phone: String, vehicleType: String, vehicleNumber: String, area: String) -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onClaimDelivery: (DeliveryRequest, RiderProfile) -> Unit,
    onAdvanceOrder: (Order, OrderStatus, String?) -> Unit,
    onSwitchBackToCustomer: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var otpVerifyOrder by remember { mutableStateOf<Order?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("PaharpurEats Rider", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = riderProfile?.let { "${it.name} • ${it.vehicleType}" } ?: "Become a Paharpur Delivery Partner",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonRed
                        )
                    }
                    FilledTonalButton(onClick = onSwitchBackToCustomer, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Customer App")
                    }
                }

                if (riderProfile != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (riderProfile.approvalStatus == "APPROVED") RatingGreenBg else AmberBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Status: ${riderProfile.approvalStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (riderProfile.approvalStatus == "APPROVED") RatingGreen else DarkInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (riderProfile.online) "Online" else "Offline", style = MaterialTheme.typography.labelMedium)
                            Switch(checked = riderProfile.online, onCheckedChange = onToggleOnline)
                        }
                    }
                }
            }
        }

        if (riderProfile == null) {
            RiderRegistrationForm(isBusy = isBusy, onRegister = onRegisterRider)
            return@Column
        }

        val activeDeliveries = riderOrders.filter { it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name }
        val completedDeliveries = riderOrders.filter { it.status == OrderStatus.DELIVERED.name }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Requests (${openRequests.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Active (${activeDeliveries.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Earnings") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!riderProfile.online) {
                        item {
                            Surface(color = AmberBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("Go Online above to accept Paharpur delivery requests.", style = MaterialTheme.typography.bodyMedium, color = DarkInk, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    if (openRequests.isEmpty()) {
                        item {
                            Text("No open delivery requests right now.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(openRequests, key = { it.id }) { req ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${req.orderNumber} • ${req.restaurantName}", style = MaterialTheme.typography.titleMedium)
                                    Text("Rs. ${req.payoutAmount.toInt()}", style = MaterialTheme.typography.titleMedium, color = RatingGreen, fontWeight = FontWeight.Bold)
                                }
                                Text("Pickup: ${req.restaurantArea}", style = MaterialTheme.typography.bodySmall)
                                Text("Dropoff: ${req.deliveryArea}", style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = { onClaimDelivery(req, riderProfile) },
                                    enabled = riderProfile.online,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Accept Delivery", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeDeliveries.isEmpty()) {
                        item {
                            Text("No active deliveries. Accept a request from the Requests tab.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(activeDeliveries, key = { it.id }) { order ->
                        val status = OrderStatus.safeFrom(order.status)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.orderNumber} • ${status.title}", style = MaterialTheme.typography.titleMedium, color = CrimsonRed)
                                    Text("Rs. ${order.totalAmount.toInt()} (${order.paymentMethod})", style = MaterialTheme.typography.labelLarge)
                                }
                                LivePaharpurMapCanvas(
                                    progressFraction = when (status) {
                                        OrderStatus.RIDER_ASSIGNED -> 0.3f
                                        OrderStatus.PICKED_UP -> 0.6f
                                        OrderStatus.ON_THE_WAY -> 0.85f
                                        else -> 0.2f
                                    },
                                    restaurantLabel = order.restaurantName,
                                    customerLabel = order.deliveryArea,
                                    etaMinutes = order.etaMinutes
                                )
                                Text("Customer: ${order.customerName} (${order.customerPhone})", style = MaterialTheme.typography.bodyMedium)
                                Text("Address: ${order.deliveryAddress}, ${order.deliveryArea}", style = MaterialTheme.typography.bodySmall)
                                Text("QR Pickup Token: ${order.qrToken}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val uri = Uri.parse("geo:32.1045,70.9718?q=${Uri.encode("${order.deliveryArea}, Paharpur")}")
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Maps")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone}")))
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call")
                                    }
                                }

                                when (status) {
                                    OrderStatus.RIDER_ASSIGNED -> {
                                        Button(
                                            onClick = { onAdvanceOrder(order, OrderStatus.PICKED_UP, null) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) { Text("Confirm QR Pickup & Picked Up", color = Color.White) }
                                    }
                                    OrderStatus.PICKED_UP -> {
                                        Button(
                                            onClick = { onAdvanceOrder(order, OrderStatus.ON_THE_WAY, null) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) { Text("On the Way to Customer", color = Color.White) }
                                    }
                                    OrderStatus.ON_THE_WAY -> {
                                        Button(
                                            onClick = { otpVerifyOrder = order },
                                            colors = ButtonDefaults.buttonColors(containerColor = RatingGreen),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) { Text("Verify OTP & Complete Delivery", color = Color.White) }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CrimsonRed)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Total Rider Earnings", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                                Text("Rs. ${riderProfile.totalEarnings.toInt()}", style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("${riderProfile.completedDeliveries} Completed Deliveries • Rating ★ ${riderProfile.rating}", style = MaterialTheme.typography.bodyMedium, color = SaffronGold)
                            }
                        }
                    }
                    items(completedDeliveries, key = { it.id }) { order ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${order.orderNumber} • ${order.restaurantName}", style = MaterialTheme.typography.titleSmall)
                                    Text(order.deliveryArea, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("+Rs. ${order.deliveryFee.toInt()}", style = MaterialTheme.typography.titleSmall, color = RatingGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    otpVerifyOrder?.let { order ->
        var otpInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { otpVerifyOrder = null },
            title = { Text("Enter Customer Delivery OTP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ask ${order.customerName} for their 4-digit delivery OTP.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { otpInput = it },
                        label = { Text("4-Digit OTP") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdvanceOrder(order, OrderStatus.DELIVERED, otpInput)
                        otpVerifyOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RatingGreen)
                ) { Text("Verify & Deliver", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { otpVerifyOrder = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun RiderRegistrationForm(
    isBusy: Boolean,
    onRegister: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+92 3") }
    var vehicle by remember { mutableStateOf("Honda CD70 Motorbike") }
    var plate by remember { mutableStateOf("DIK-") }
    var area by remember { mutableStateOf(PaharpurSeedData.paharpurAreas.first()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Register as a PaharpurEats Rider", style = MaterialTheme.typography.titleLarge)
            Text("Earn per delivery across Paharpur Bazaar, D.I. Khan Rd & Bypass Chowk.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Vehicle Type") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = plate, onValueChange = { plate = it }, label = { Text("Vehicle Number") }, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Primary Zone") }, modifier = Modifier.fillMaxWidth()) }
        item {
            Button(
                onClick = { onRegister(name, phone, vehicle, plate, area) },
                enabled = !isBusy && name.trim().length >= 2 && phone.trim().length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_rider_button")
            ) { Text("Submit Rider Application", color = Color.White) }
        }
    }
}
