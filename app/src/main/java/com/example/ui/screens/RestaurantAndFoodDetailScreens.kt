package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MenuItem
import com.example.data.model.Restaurant
import com.example.data.model.Review
import com.example.data.seed.PaharpurSeedData
import com.example.ui.components.DishListRow
import com.example.ui.components.QrCodeMatrixCanvas
import com.example.ui.components.RatingBadge
import com.example.ui.theme.*

@Composable
fun RestaurantDetailScreen(
    restaurant: Restaurant,
    menuItems: List<MenuItem>,
    reviews: List<Review>,
    isFavorite: Boolean,
    cartCount: Int,
    cartTotal: Double,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenDish: (MenuItem) -> Unit,
    onQuickAddDish: (MenuItem) -> Unit,
    onSubmitReview: (Double, String) -> Unit,
    onOpenCart: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedMenuCategory by remember { mutableStateOf("All") }
    var showQrDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val categories = remember(menuItems) {
        listOf("All") + menuItems.map { it.category }.distinct()
    }
    val visibleItems = remember(menuItems, selectedMenuCategory) {
        if (selectedMenuCategory == "All") menuItems else menuItems.filter { it.category == selectedMenuCategory }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (cartCount > 0) {
                Surface(
                    color = CrimsonRed,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("$cartCount item(s) added", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                            Text("Rs. ${cartTotal.toInt()} + taxes", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenCart,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = CrimsonRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("view_cart_bar_button")
                        ) {
                            Text("View Cart", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                    Image(
                        painter = painterResource(id = PaharpurSeedData.drawableForKey(restaurant.imageKey)),
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { showQrDialog = true },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = "Restaurant QR Menu", tint = Color.White)
                            }
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) CrimsonRed else Color.White
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(restaurant.name, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${restaurant.category} • ${restaurant.area}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RatingBadge(restaurant.rating)
                                Text("${restaurant.reviewCount + reviews.size} ratings", style = MaterialTheme.typography.labelMedium)
                            }
                            Surface(
                                color = if (restaurant.openNow) RatingGreenBg else CrimsonLight,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (restaurant.openNow) "OPEN • ${restaurant.openingHours} - ${restaurant.closingHours}" else "CLOSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (restaurant.openNow) RatingGreen else CrimsonDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(restaurant.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            InfoChip(Icons.Filled.DeliveryDining, "Rs. ${restaurant.deliveryFee.toInt()} fee")
                            InfoChip(Icons.Filled.Schedule, "${restaurant.prepTimeMinutes}m prep")
                            InfoChip(Icons.Filled.ShoppingBag, "Min Rs. ${restaurant.minOrder.toInt()}")
                        }
                    }
                }
            }

            // Offers Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    color = AmberBg,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = AmberStatus)
                        Text(
                            text = "Use code PAHARPUR20 for 20% off or EATS150 on orders above Rs. 900!",
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkInk
                        )
                    }
                }
            }

            // Menu Categories
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedMenuCategory == cat,
                            onClick = { selectedMenuCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            items(visibleItems, key = { it.id }) { item ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    DishListRow(
                        item = item,
                        onClick = { onOpenDish(item) },
                        onQuickAdd = { onQuickAddDish(item) }
                    )
                }
            }

            // Reviews Section
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer Reviews", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { showReviewDialog = true }) {
                            Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Write Review", color = CrimsonRed)
                        }
                    }

                    if (reviews.isEmpty()) {
                        Text("Be the first to review ${restaurant.name}!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        reviews.take(5).forEach { rev ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.userName, style = MaterialTheme.typography.titleSmall)
                                        RatingBadge(rev.rating)
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Table & Pickup QR Menu") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QrCodeMatrixCanvas(token = "PAHARPUR-${restaurant.id}", modifier = Modifier.size(190.dp))
                    Text(restaurant.name, style = MaterialTheme.typography.titleMedium)
                    Text("Scan at counter for instant dine-in or self-pickup verification.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("Done") }
            }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableDoubleStateOf(5.0) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Review ${restaurant.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star.toDouble() }) {
                                Icon(
                                    imageVector = if (star <= rating.toInt()) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = SaffronGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("How was the food and delivery?") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (comment.trim().length >= 2) {
                            onSubmitReview(rating, comment)
                            showReviewDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) { Text("Submit", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun FoodDetailScreen(
    restaurant: Restaurant,
    item: MenuItem,
    onBack: () -> Unit,
    onAddToCart: (variant: String, addons: List<String>, addonExtraPrice: Double, quantity: Int, instructions: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedVariant by remember { mutableStateOf(item.variants.firstOrNull() ?: "Regular") }
    val selectedAddons = remember { mutableStateListOf<String>() }
    var quantity by remember { mutableIntStateOf(1) }
    var instructions by remember { mutableStateOf("") }

    val variantUpcharge = remember(selectedVariant, item.variants) {
        val idx = item.variants.indexOf(selectedVariant)
        if (idx > 0) idx * 120.0 else 0.0
    }

    val addonsTotal = remember(selectedAddons.toList()) {
        selectedAddons.sumOf { addon ->
            Regex("Rs\\.\\s*(\\d+)").find(addon)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 60.0
        }
    }

    val unitTotal = item.effectivePrice() + variantUpcharge + addonsTotal
    val finalTotal = unitTotal * quantity

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CrimsonRed)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (quantity > 1) quantity-- },
                                modifier = Modifier.testTag("food_qty_minus")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = CrimsonRed)
                            }
                            Text(
                                text = "$quantity",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = { quantity++ },
                                modifier = Modifier.testTag("food_qty_plus")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = CrimsonRed)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAddToCart(selectedVariant, selectedAddons.toList(), variantUpcharge + addonsTotal, quantity, instructions)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("add_to_cart_button")
                    ) {
                        Text(
                            text = "Add to Cart • Rs. ${finalTotal.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                Image(
                    painter = painterResource(id = PaharpurSeedData.drawableForKey(item.imageKey)),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(restaurant.name, style = MaterialTheme.typography.labelMedium, color = CrimsonRed)
                        Text(item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    RatingBadge(item.rating)
                }
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (item.variants.isNotEmpty()) {
                    Text("Choose Size / Portion", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.variants.forEachIndexed { idx, variant ->
                            val extra = if (idx > 0) "+Rs. ${idx * 120}" else "Base"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = selectedVariant == variant,
                                        onClick = { selectedVariant = variant }
                                    )
                                    Text(variant, style = MaterialTheme.typography.bodyLarge)
                                }
                                Text(extra, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (item.addons.isNotEmpty()) {
                    Text("Add-ons & Toppings", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        item.addons.forEach { addon ->
                            val checked = selectedAddons.contains(addon)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedAddons.add(addon) else selectedAddons.remove(addon)
                                    }
                                )
                                Text(addon, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Special kitchen instructions (e.g. less spicy, extra raita)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
