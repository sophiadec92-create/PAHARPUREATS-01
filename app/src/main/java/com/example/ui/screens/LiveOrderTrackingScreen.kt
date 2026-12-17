package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.ui.components.LivePaharpurMapCanvas
import com.example.ui.components.QrCodeMatrixCanvas
import com.example.ui.theme.*

@Composable
fun CustomerOrdersTrackingScreen(
    orders: List<Order>,
    selectedOrderId: String?,
    onSelectOrder: (String) -> Unit,
    onCancelOrder: (String, String) -> Unit,
    onReorder: (Order) -> Unit
) {
    val context = LocalContext.current
    val activeOrder = remember(orders, selectedOrderId) {
        orders.firstOrNull { it.id == selectedOrderId } ?: orders.firstOrNull()
    }
    var showQrOrder by remember { mutableStateOf<Order?>(null) }

    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(64.dp))
                Text("No orders yet", style = MaterialTheme.typography.titleLarge)
                Text("Place an order from any Paharpur kitchen to watch live preparation and rider GPS tracking here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        activeOrder?.let { order ->
            val statusEnum = OrderStatus.safeFrom(order.status)
            val payStatusEnum = PaymentStatus.safeFrom(order.paymentStatus)
            val progressFraction = when (statusEnum) {
                OrderStatus.PLACED -> 0.05f
                OrderStatus.CONFIRMED -> 0.15f
                OrderStatus.PREPARING -> 0.25f
                OrderStatus.READY -> 0.35f
                OrderStatus.RIDER_ASSIGNED -> 0.45f
                OrderStatus.PICKED_UP -> 0.65f
                OrderStatus.ON_THE_WAY -> 0.85f
                OrderStatus.DELIVERED -> 1.0f
                OrderStatus.CANCELLED -> 0f
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Live Order ${order.orderNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(order.restaurantName, style = MaterialTheme.typography.bodyMedium, color = CrimsonRed)
                            }
                            Surface(
                                color = when (statusEnum) {
                                    OrderStatus.DELIVERED -> RatingGreenBg
                                    OrderStatus.CANCELLED -> CrimsonLight
                                    else -> AmberBg
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = statusEnum.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (statusEnum) {
                                        OrderStatus.DELIVERED -> RatingGreen
                                        OrderStatus.CANCELLED -> CrimsonDark
                                        else -> DarkInk
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (statusEnum != OrderStatus.CANCELLED) {
                            LivePaharpurMapCanvas(
                                progressFraction = progressFraction,
                                restaurantLabel = order.restaurantName,
                                customerLabel = order.deliveryArea,
                                etaMinutes = order.etaMinutes
                            )
                        }

                        // Stepper milestones
                        val steps = listOf(
                            OrderStatus.PLACED,
                            OrderStatus.CONFIRMED,
                            OrderStatus.PREPARING,
                            OrderStatus.READY,
                            OrderStatus.RIDER_ASSIGNED,
                            OrderStatus.PICKED_UP,
                            OrderStatus.ON_THE_WAY,
                            OrderStatus.DELIVERED
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            steps.forEach { step ->
                                val reached = statusEnum != OrderStatus.CANCELLED && statusEnum.stepIndex >= step.stepIndex
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(20.dp),
                                        shape = CircleShape,
                                        color = if (reached) RatingGreen else SoftGrey
                                    ) {
                                        if (reached) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.padding(3.dp))
                                        }
                                    }
                                    Text(
                                        text = step.title,
                                        style = if (reached) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                                        color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Delivery OTP: ${order.deliveryOtp}", style = MaterialTheme.typography.titleMedium, color = CrimsonRed, fontWeight = FontWeight.Bold)
                                Text("Payment: ${order.paymentMethod} (${payStatusEnum.title})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = { showQrOrder = order },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR Pass")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (order.riderPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.riderPhone}"))
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call Rider")
                                }
                            }
                            if (statusEnum == OrderStatus.PLACED) {
                                OutlinedButton(
                                    onClick = { onCancelOrder(order.id, "Cancelled by customer before confirmation") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_order_button")
                                ) {
                                    Text("Cancel Order")
                                }
                            } else {
                                Button(
                                    onClick = { onReorder(order) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Reorder", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("All Orders (${orders.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(orders, key = { it.id }) { order ->
            val isSelected = order.id == activeOrder?.id
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectOrder(order.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) CrimsonLight else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(0.5.dp, if (isSelected) CrimsonRed else MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${order.orderNumber} • ${order.restaurantName}", style = MaterialTheme.typography.titleSmall, color = DarkInk)
                        Text("${order.parsedItems().size} item(s) • Rs. ${order.totalAmount.toInt()}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                    }
                    Text(
                        text = OrderStatus.safeFrom(order.status).title,
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonRed
                    )
                }
            }
        }
    }

    showQrOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { showQrOrder = null },
            title = { Text("Order Pickup & Delivery QR") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QrCodeMatrixCanvas(token = order.qrToken, modifier = Modifier.size(190.dp))
                    Text("${order.orderNumber} • OTP: ${order.deliveryOtp}", style = MaterialTheme.typography.titleMedium)
                    Text("Show this QR to rider or restaurant counter for instant verification.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrOrder = null }) { Text("Close") }
            }
        )
    }
}
