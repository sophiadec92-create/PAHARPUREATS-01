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
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.utils.ReportExporter

@Composable
fun SuperAdminDashboardScreen(
    isBootstrapAdmin: Boolean,
    orders: List<Order>,
    restaurants: List<Restaurant>,
    riders: List<RiderProfile>,
    users: List<UserProfile>,
    coupons: List<Coupon>,
    tickets: List<SupportTicket>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    onSeedCatalog: () -> Unit,
    onApproveRestaurant: (String, Boolean) -> Unit,
    onApproveRider: (String, String) -> Unit,
    onUpdatePayment: (String, PaymentStatus, String) -> Unit,
    onCreateCoupon: (String, String, String, Double, Double) -> Unit,
    onResolveTicket: (String, String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSwitchBackToCustomer: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateCouponDialog by remember { mutableStateOf(false) }

    val totalRevenue = orders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.totalAmount }
    val totalCommission = orders.filter { it.status != OrderStatus.CANCELLED.name }.sumOf { it.commissionAmount }
    val pendingOrders = orders.count { it.status in listOf("PLACED", "CONFIRMED", "PREPARING", "READY") }
    val completedOrders = orders.count { it.status == OrderStatus.DELIVERED.name }
    val cancelledOrders = orders.count { it.status == OrderStatus.CANCELLED.name }
    val pendingApprovals = restaurants.count { !it.approved } + riders.count { it.approvalStatus == "PENDING" }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Super Admin Console", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isBootstrapAdmin) "Full Platform Authority • PaharpurEats" else "Admin Preview (Restricted Write Scope)",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonRed
                    )
                }
                FilledTonalButton(onClick = onSwitchBackToCustomer, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Customer App")
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Analytics & Reports") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Approvals ($pendingApprovals)") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Orders & Payments") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Coupons, Support & Logs") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Total Orders", "${orders.size}", CrimsonRed, Modifier.weight(1f))
                            AdminStatTile("Total Revenue", "Rs. ${totalRevenue.toInt()}", RatingGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Commission", "Rs. ${totalCommission.toInt()}", InfoBlue, Modifier.weight(1f))
                            AdminStatTile("Restaurants", "${restaurants.size}", AmberStatus, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Pending / Active", "$pendingOrders", AmberStatus, Modifier.weight(1f))
                            AdminStatTile("Delivered / Cancelled", "$completedOrders / $cancelledOrders", DarkInk, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatTile("Customers", "${users.size}", InfoBlue, Modifier.weight(1f))
                            AdminStatTile("Riders", "${riders.size}", RatingGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Platform Actions & Reporting", style = MaterialTheme.typography.titleMedium)
                                Button(
                                    onClick = onSeedCatalog,
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) { Text("Seed / Refresh Paharpur Catalog & Zones", color = Color.White) }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onShowMessage(ReportExporter.shareCsvExcelReport(context, "Super Admin Platform Report", orders)) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Excel / CSV Export") }
                                    Button(
                                        onClick = { onShowMessage(ReportExporter.exportPdfReport(context, "Super Admin Platform Report", orders)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkInk),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("PDF Export", color = Color.White) }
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
                    item { Text("Restaurants (${restaurants.size})", style = MaterialTheme.typography.titleLarge) }
                    items(restaurants, key = { it.id }) { rest ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rest.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${rest.area} • Commission ${rest.commissionRate}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { onApproveRestaurant(rest.id, !rest.approved) },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (rest.approved) MutedInk else RatingGreen),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (rest.approved) "Revoke" else "Approve", color = Color.White)
                                }
                            }
                        }
                    }

                    item { Text("Riders (${riders.size})", style = MaterialTheme.typography.titleLarge) }
                    items(riders, key = { it.id }) { rider ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rider.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${rider.vehicleType} • ${rider.approvalStatus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        val next = if (rider.approvalStatus == "APPROVED") "SUSPENDED" else "APPROVED"
                                        onApproveRider(rider.id, next)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (rider.approvalStatus == "APPROVED") CrimsonRed else RatingGreen),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (rider.approvalStatus == "APPROVED") "Suspend" else "Approve", color = Color.White)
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
                    items(orders, key = { it.id }) { order ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.orderNumber} • ${order.restaurantName}", style = MaterialTheme.typography.titleSmall)
                                    Text("Rs. ${order.totalAmount.toInt()}", style = MaterialTheme.typography.titleSmall, color = CrimsonRed)
                                }
                                Text("Status: ${order.status} • Payment: ${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdatePayment(order.id, PaymentStatus.CONFIRMED, "NONE") },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Confirm Pay") }
                                    OutlinedButton(
                                        onClick = { onUpdatePayment(order.id, PaymentStatus.REFUNDED, "REFUNDED") },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Refund", color = CrimsonRed) }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCreateCouponDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("+ Create Promo Coupon", color = Color.White) }
                    }
                    items(coupons, key = { it.id }) { c ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${c.code} • ${c.title}", style = MaterialTheme.typography.titleSmall)
                                Text(if (c.active) "ACTIVE" else "PAUSED", style = MaterialTheme.typography.labelSmall, color = RatingGreen)
                            }
                        }
                    }
                    item { Text("Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleLarge) }
                    items(tickets, key = { it.id }) { ticket ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ticket.subject} (${ticket.status})", style = MaterialTheme.typography.titleSmall)
                                Text(ticket.message, style = MaterialTheme.typography.bodySmall)
                                if (ticket.status != "RESOLVED") {
                                    Button(
                                        onClick = { onResolveTicket(ticket.id, "Resolved by PaharpurEats Support Team.", "RESOLVED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = RatingGreen),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text("Mark Resolved", color = Color.White) }
                                }
                            }
                        }
                    }
                    item { Text("Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleLarge) }
                    items(auditLogs.take(15), key = { it.id }) { log ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${log.action} -> ${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.labelLarge)
                                Text("${log.actorEmail} • ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCouponDialog) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("15") }
        var minOrder by remember { mutableStateOf("500") }
        AlertDialog(
            onDismissRequest = { showCreateCouponDialog = false },
            title = { Text("Create Promo Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Code (e.g. EID25)") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Percent Discount") }, singleLine = true)
                    OutlinedTextField(value = minOrder, onValueChange = { minOrder = it }, label = { Text("Min Order (Rs.)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCoupon(code, title, "PERCENT", value.toDoubleOrNull() ?: 15.0, minOrder.toDoubleOrNull() ?: 500.0)
                        showCreateCouponDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Create", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCreateCouponDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
