package com.example.ui.screens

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
import com.example.data.model.MenuItem
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Restaurant
import com.example.data.seed.PaharpurSeedData
import com.example.ui.components.QrCodeMatrixCanvas
import com.example.ui.theme.*
import com.example.utils.ReportExporter

@Composable
fun PartnerDashboardScreen(
    partnerRestaurants: List<Restaurant>,
    partnerMenuItems: List<MenuItem>,
    partnerOrders: List<Order>,
    isBusy: Boolean,
    onRegisterRestaurant: (name: String, desc: String, cat: String, area: String, phone: String, fee: Double, minOrder: Double, prep: Long) -> Unit,
    onToggleRestaurantOpen: (String, Boolean) -> Unit,
    onSaveMenuItem: (existingId: String?, restaurant: Restaurant, name: String, desc: String, cat: String, price: Double, discount: Long, available: Boolean) -> Unit,
    onToggleItemAvailable: (String, Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, Long) -> Unit,
    onShowMessage: (String) -> Unit,
    onSwitchBackToCustomer: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var editingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var showNewItemDialog by remember { mutableStateOf(false) }
    var showQrMenuFor by remember { mutableStateOf<Restaurant?>(null) }

    val activeRestaurant = partnerRestaurants.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        // Partner Top Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Partner Dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = activeRestaurant?.name ?: "Register your Paharpur kitchen",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonRed
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (activeRestaurant != null) {
                            IconButton(onClick = { showQrMenuFor = activeRestaurant }) {
                                Icon(Icons.Filled.QrCode2, contentDescription = "QR Menu", tint = CrimsonRed)
                            }
                        }
                        FilledTonalButton(
                            onClick = onSwitchBackToCustomer,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Customer App")
                        }
                    }
                }

                if (activeRestaurant != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (activeRestaurant.approved) RatingGreenBg else AmberBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (activeRestaurant.approved) "Admin Approved" else "Pending Admin Approval",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeRestaurant.approved) RatingGreen else DarkInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (activeRestaurant.openNow) "Accepting Orders" else "Kitchen Closed", style = MaterialTheme.typography.labelMedium)
                            Switch(
                                checked = activeRestaurant.openNow,
                                onCheckedChange = { onToggleRestaurantOpen(activeRestaurant.id, it) }
                            )
                        }
                    }
                }
            }
        }

        if (activeRestaurant == null) {
            PartnerRegistrationCard(isBusy = isBusy, onSubmit = onRegisterRestaurant)
            return@Column
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Orders (${partnerOrders.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Menu (${partnerMenuItems.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Sales") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (partnerOrders.isEmpty()) {
                        item {
                            Text("No incoming orders for ${activeRestaurant.name} yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(partnerOrders, key = { it.id }) { order ->
                        val status = OrderStatus.safeFrom(order.status)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleMedium)
                                    Text(status.title, style = MaterialTheme.typography.labelMedium, color = CrimsonRed)
                                }
                                Text("${order.deliveryArea} • ${order.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                order.parsedItems().forEach { line ->
                                    Text("• ${line.quantity}x ${line.name} (${line.variant})", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Total: Rs. ${order.totalAmount.toInt()} • ${order.paymentMethod}", style = MaterialTheme.typography.labelLarge)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    when (status) {
                                        OrderStatus.PLACED -> {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.CONFIRMED, activeRestaurant.prepTimeMinutes) },
                                                colors = ButtonDefaults.buttonColors(containerColor = RatingGreen),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Accept", color = Color.White) }
                                            OutlinedButton(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.CANCELLED, 0L) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) { Text("Reject", color = CrimsonRed) }
                                        }
                                        OrderStatus.CONFIRMED -> {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.PREPARING, activeRestaurant.prepTimeMinutes) },
                                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) { Text("Start Preparing", color = Color.White) }
                                        }
                                        OrderStatus.PREPARING -> {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, OrderStatus.READY, 5L) },
                                                colors = ButtonDefaults.buttonColors(containerColor = RatingGreen),
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) { Text("Mark Food Ready for Rider", color = Color.White) }
                                        }
                                        else -> {
                                            Text("QR Token: ${order.qrToken}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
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
                    item {
                        Button(
                            onClick = { showNewItemDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("partner_add_dish_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Add New Menu Item", color = Color.White)
                        }
                    }
                    items(partnerMenuItems, key = { it.id }) { item ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${item.category} • Rs. ${item.price.toInt()} (${item.discountPercent}% off)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = item.available,
                                        onCheckedChange = { onToggleItemAvailable(item.id, it) }
                                    )
                                    IconButton(onClick = { editingMenuItem = item }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit dish")
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete dish", tint = CrimsonRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val completed = partnerOrders.filter { it.status == OrderStatus.DELIVERED.name }
                val grossSales = partnerOrders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.subtotal }
                val commission = partnerOrders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.commissionAmount }
                val netEarnings = (grossSales - commission).coerceAtLeast(0.0)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PartnerKpiCard("Gross Sales", "Rs. ${grossSales.toInt()}", Modifier.weight(1f))
                            PartnerKpiCard("Net Payout", "Rs. ${netEarnings.toInt()}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PartnerKpiCard("Commission", "Rs. ${commission.toInt()}", Modifier.weight(1f))
                            PartnerKpiCard("Delivered", "${completed.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onShowMessage(ReportExporter.shareCsvExcelReport(context, "${activeRestaurant.name} Sales", partnerOrders))
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Export Excel/CSV") }
                            Button(
                                onClick = {
                                    onShowMessage(ReportExporter.exportPdfReport(context, "${activeRestaurant.name} Sales", partnerOrders))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Export PDF", color = Color.White) }
                        }
                    }
                }
            }
        }
    }

    if ((showNewItemDialog || editingMenuItem != null) && activeRestaurant != null) {
        val currentRestaurant = activeRestaurant
        val editing = editingMenuItem
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var desc by remember(editing) { mutableStateOf(editing?.description ?: "") }
        var cat by remember(editing) { mutableStateOf(editing?.category ?: "BBQ") }
        var price by remember(editing) { mutableStateOf(editing?.price?.toInt()?.toString() ?: "450") }
        var discount by remember(editing) { mutableStateOf(editing?.discountPercent?.toString() ?: "0") }

        AlertDialog(
            onDismissRequest = { showNewItemDialog = false; editingMenuItem = null },
            title = { Text(if (editing == null) "Add Menu Dish" else "Edit Menu Dish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dish Name") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category (Biryani, BBQ, Burgers...)") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (Rs.)") }, singleLine = true)
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount %") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = price.toDoubleOrNull() ?: 450.0
                        val d = discount.toLongOrNull() ?: 0L
                        if (name.trim().length >= 2) {
                            onSaveMenuItem(editing?.id, currentRestaurant, name, desc, cat, p, d, true)
                            showNewItemDialog = false
                            editingMenuItem = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showNewItemDialog = false; editingMenuItem = null }) { Text("Cancel") }
            }
        )
    }

    showQrMenuFor?.let { rest ->
        AlertDialog(
            onDismissRequest = { showQrMenuFor = null },
            title = { Text("Partner Table QR Menu") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QrCodeMatrixCanvas(token = "PARTNER-MENU-${rest.id}", modifier = Modifier.size(190.dp))
                    Text(rest.name, style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showQrMenuFor = null }) { Text("Done") } }
        )
    }
}

@Composable
private fun PartnerKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = CrimsonRed, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PartnerRegistrationCard(
    isBusy: Boolean,
    onSubmit: (String, String, String, String, String, Double, Double, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("BBQ") }
    var area by remember { mutableStateOf(PaharpurSeedData.paharpurAreas.first()) }
    var phone by remember { mutableStateOf("+92 3") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Register Your Restaurant in Paharpur", style = MaterialTheme.typography.titleLarge)
            Text("Start receiving real-time orders from customers across Paharpur, KPK.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Restaurant Name") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Primary Category (BBQ, Biryani, Pizza...)") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Paharpur Area") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Kitchen Phone") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Specialties & Story") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = { onSubmit(name, desc, cat, area, phone, 60.0, 300.0, 25L) },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_restaurant_button")
            ) {
                Text("Register Restaurant", color = Color.White)
            }
        }
    }
}
