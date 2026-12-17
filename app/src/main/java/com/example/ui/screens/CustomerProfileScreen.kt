package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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
import com.example.ui.i18n.LocalizedStrings
import com.example.ui.theme.*

@Composable
fun CustomerProfileScreen(
    strings: LocalizedStrings,
    userProfile: UserProfile?,
    addresses: List<SavedAddress>,
    favorites: List<FavoriteItem>,
    coupons: List<Coupon>,
    notifications: List<UserNotification>,
    supportTickets: List<SupportTicket>,
    onEditProfile: (String, String) -> Unit,
    onAddAddress: (String, String, String, String) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onCreateSupportTicket: (String, String) -> Unit,
    onOpenWorkspaceSwitcher: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Header Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CrimsonRed)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                modifier = Modifier.size(52.dp),
                                shape = CircleShape,
                                color = Color.White
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (userProfile?.displayName?.firstOrNull() ?: 'P').uppercase(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = CrimsonRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column {
                                Text(userProfile?.displayName ?: "Paharpur Foodie", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(userProfile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = Color.White)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Wallet", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                Text("Rs. ${(userProfile?.walletBalance ?: 0.0).toInt()}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Loyalty Points", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                Text("${userProfile?.loyaltyPoints ?: 150} pts", style = MaterialTheme.typography.titleMedium, color = SaffronGold, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Referral", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                Text(userProfile?.referralCode?.ifBlank { "PHR100" } ?: "PHR100", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Role / Portal Switcher
        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenWorkspaceSwitcher),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.DashboardCustomize, contentDescription = null, tint = CrimsonRed)
                        Column {
                            Text(strings.switchWorkspace, style = MaterialTheme.typography.titleMedium)
                            Text("Open Partner Dashboard, Rider App, or Super Admin", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                }
            }
        }

        // Preferences (Dark Mode & English/Urdu)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App Preferences", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.darkMode, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = userProfile?.darkMode == true,
                            onCheckedChange = onToggleDarkMode
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.urduLanguage, style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = userProfile?.preferredLanguage == "ur",
                            onCheckedChange = { isUr -> onToggleLanguage(if (isUr) "ur" else "en") }
                        )
                    }
                }
            }
        }

        // Saved Addresses
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Saved Addresses (${addresses.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showAddAddressDialog = true }) {
                            Text("+ Add", color = CrimsonRed)
                        }
                    }
                    if (addresses.isEmpty()) {
                        Text("No saved addresses yet. Add your Paharpur home or office.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        addresses.forEach { addr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${addr.label} • ${addr.area}", style = MaterialTheme.typography.titleSmall)
                                    Text(addr.street, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete address", tint = CrimsonRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorite Restaurants & Active Coupons
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saved Favourites (${favorites.size})", style = MaterialTheme.typography.titleMedium)
                    if (favorites.isEmpty()) {
                        Text("Tap the heart icon on any restaurant to save it here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        favorites.forEach { fav ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(fav.title, style = MaterialTheme.typography.bodyMedium)
                                Text("★ ${fav.rating}", style = MaterialTheme.typography.labelMedium, color = RatingGreen)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("Available Promo Coupons", style = MaterialTheme.typography.titleSmall)
                    val shownCoupons = coupons.ifEmpty { PaharpurSeedData.starterCoupons() }
                    shownCoupons.forEach { c ->
                        Text("• ${c.code} — ${c.title}", style = MaterialTheme.typography.bodySmall, color = CrimsonRed)
                    }
                }
            }
        }

        // Notifications
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Notifications (${notifications.count { it.unread }} unread)", style = MaterialTheme.typography.titleMedium)
                    if (notifications.isEmpty()) {
                        Text("No notifications yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        notifications.take(4).forEach { notif ->
                            Surface(
                                color = if (notif.unread) CrimsonLight else MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable { onMarkNotificationRead(notif.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.labelLarge, color = DarkInk)
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Help & Support
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Help & Support (${supportTickets.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showSupportDialog = true }) {
                            Text("New Ticket", color = CrimsonRed)
                        }
                    }
                    supportTickets.take(3).forEach { t ->
                        Surface(color = MaterialTheme.colorScheme.background, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t.subject, style = MaterialTheme.typography.labelLarge)
                                    Text(t.status, style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
                                }
                                Text(t.message, style = MaterialTheme.typography.bodySmall)
                                if (t.adminReply.isNotBlank()) {
                                    Text("Support Reply: ${t.adminReply}", style = MaterialTheme.typography.labelSmall, color = RatingGreen)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                border = BorderStroke(1.dp, CrimsonRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }

    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(userProfile?.displayName ?: "") }
        var phone by remember { mutableStateOf(userProfile?.phone ?: "") }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Personal Information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onEditProfile(name, phone); showEditProfileDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddAddressDialog) {
        var label by remember { mutableStateOf("Home") }
        var street by remember { mutableStateOf("") }
        var area by remember { mutableStateOf(PaharpurSeedData.paharpurAreas.first()) }
        var landmark by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAddressDialog = false },
            title = { Text("Save Paharpur Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area / Mohalla") }, singleLine = true)
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("House / Street") })
                    OutlinedTextField(value = landmark, onValueChange = { landmark = it }, label = { Text("Nearest Landmark") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (street.trim().length >= 2) {
                            onAddAddress(label, street, area, landmark)
                            showAddAddressDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showAddAddressDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Customer Support Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("How can we help?") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.trim().length >= 2 && message.trim().length >= 2) {
                            onCreateSupportTicket(subject, message)
                            showSupportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Send", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") } }
        )
    }
}
