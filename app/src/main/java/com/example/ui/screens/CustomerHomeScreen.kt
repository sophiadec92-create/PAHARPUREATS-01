package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.*
import com.example.data.seed.PaharpurSeedData
import com.example.ui.components.RatingBadge
import com.example.ui.components.RestaurantCard
import com.example.ui.i18n.LocalizedStrings
import com.example.ui.theme.*

@Composable
fun CustomerHomeScreen(
    strings: LocalizedStrings,
    selectedArea: String,
    searchQuery: String,
    selectedCategory: String,
    filterOpenOnly: Boolean,
    filterTopRated: Boolean,
    restaurants: List<Restaurant>,
    menuItems: List<MenuItem>,
    recentOrders: List<Order>,
    favoriteIds: Set<String>,
    isLoadingCatalog: Boolean,
    isActionBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onAreaSelect: (String) -> Unit,
    onToggleOpenOnly: () -> Unit,
    onToggleTopRated: () -> Unit,
    onOpenRestaurant: (Restaurant) -> Unit,
    onOpenDish: (Restaurant, MenuItem) -> Unit,
    onToggleFavorite: (Restaurant) -> Unit,
    onReorder: (Order) -> Unit,
    onSeedCatalog: () -> Unit,
    onOpenWorkspaceSwitcher: () -> Unit,
    onOpenNotifications: () -> Unit,
    unreadNotificationCount: Int
) {
    var showAreaPicker by remember { mutableStateOf(false) }

    val filteredRestaurants = remember(restaurants, menuItems, searchQuery, selectedCategory, filterOpenOnly, filterTopRated) {
        val q = searchQuery.trim().lowercase()
        restaurants.filter { r ->
            val matchesSearch = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.category.lowercase().contains(q) ||
                r.area.lowercase().contains(q) ||
                menuItems.any { it.restaurantId == r.id && it.name.lowercase().contains(q) }
            val matchesCat = selectedCategory == "All" ||
                r.category.equals(selectedCategory, ignoreCase = true) ||
                menuItems.any { it.restaurantId == r.id && it.category.equals(selectedCategory, ignoreCase = true) }
            val matchesOpen = !filterOpenOnly || r.openNow
            val matchesRating = !filterTopRated || r.rating >= 4.6
            matchesSearch && matchesCat && matchesOpen && matchesRating
        }
    }

    val bestSellingDishes = remember(menuItems, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        menuItems.filter { m ->
            (m.bestSeller || m.recommended) &&
                (selectedCategory == "All" || m.category.equals(selectedCategory, ignoreCase = true)) &&
                (q.isEmpty() || m.name.lowercase().contains(q) || m.restaurantName.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Location & Workspace Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showAreaPicker = true }
                            .padding(vertical = 4.dp)
                            .testTag("location_picker_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Delivery location",
                            tint = CrimsonRed,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = strings.deliverTo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonRed
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = CrimsonRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = selectedArea,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalButton(
                            onClick = onOpenWorkspaceSwitcher,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("workspace_switcher_button")
                        ) {
                            Icon(Icons.Filled.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Portals", style = MaterialTheme.typography.labelMedium)
                        }

                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(containerColor = CrimsonRed) {
                                        Text("$unreadNotificationCount", color = Color.White)
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                            }
                        }
                    }
                }

                // Zomato-style Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CrimsonRed) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonRed,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                // Quick Filters
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterOpenOnly,
                            onClick = onToggleOpenOnly,
                            label = { Text("Open Now") },
                            leadingIcon = {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterTopRated,
                            onClick = onToggleTopRated,
                            label = { Text("Rating 4.6+") },
                            leadingIcon = {
                                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onCategorySelect("Deals and Combos") },
                            label = { Text("Offers & Deals") },
                            leadingIcon = {
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // Promotional Banners
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PromoHeroBanner(
                        badge = "PAHARPUR20",
                        title = "20% OFF First Feast",
                        subtitle = "Fresh Karahi, Biryani & Charcoal BBQ",
                        imageRes = R.drawable.img_banner_feast,
                        onClick = { onCategorySelect("Pakistani Food") }
                    )
                }
                item {
                    PromoHeroBanner(
                        badge = "FREE DELIVERY",
                        title = "Orders Above Rs. 1,500",
                        subtitle = "Across Main Bazaar, D.I. Khan Rd & Bypass",
                        imageRes = R.drawable.img_dish_burger,
                        onClick = { onCategorySelect("Deals and Combos") }
                    )
                }
            }
        }

        // 12 Food Categories Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "What's on your mind?",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(PaharpurSeedData.foodCategories) { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        Surface(
                            onClick = { onCategorySelect(cat) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) CrimsonRed else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) CrimsonRed else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("category_chip_$cat")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = PaharpurSeedData.drawableForKey(cat)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Empty Firestore Catalog Quick Initializer
        if (!isLoadingCatalog && restaurants.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CrimsonLight)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Initialize PaharpurEats Live Catalog",
                            style = MaterialTheme.typography.titleLarge,
                            color = CrimsonDark
                        )
                        Text(
                            text = "No restaurants are in the live database yet. Tap below to populate Paharpur Darbar BBQ, Al-Madina Biryani, KPK Zinger House, Chai & Paratha Corner, and Walled City Chinese.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkInk
                        )
                        Button(
                            onClick = onSeedCatalog,
                            enabled = !isActionBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("seed_catalog_button")
                        ) {
                            if (isActionBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Load Paharpur Kitchens", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Recently Ordered Reorder Strip
        if (recentOrders.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Order Again",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentOrders.take(5), key = { it.id }) { order ->
                            Card(
                                modifier = Modifier.width(240.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(order.restaurantName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Rs. ${order.totalAmount.toInt()} • ${order.parsedItems().size} items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { onReorder(order) }) {
                                        Text("Reorder", color = CrimsonRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Best-Selling & Recommended Dishes
        if (bestSellingDishes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.bestSellers,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bestSellingDishes.take(8), key = { it.id }) { dish ->
                            val rest = restaurants.firstOrNull { it.id == dish.restaurantId }
                            Card(
                                modifier = Modifier
                                    .width(176.dp)
                                    .clickable { if (rest != null) onOpenDish(rest, dish) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column {
                                    Box(modifier = Modifier.height(112.dp).fillMaxWidth()) {
                                        Image(
                                            painter = painterResource(id = PaharpurSeedData.drawableForKey(dish.imageKey)),
                                            contentDescription = dish.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (dish.discountPercent > 0) {
                                            Surface(
                                                color = CrimsonRed,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                            ) {
                                                Text(
                                                    "${dish.discountPercent}% OFF",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(dish.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(dish.restaurantName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Rs. ${dish.effectivePrice().toInt()}", style = MaterialTheme.typography.titleSmall, color = CrimsonRed)
                                            RatingBadge(rating = dish.rating)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popular Restaurants Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.popularRestaurants, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${filteredRestaurants.size} kitchens",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isLoadingCatalog) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonRed)
                }
            }
        } else if (filteredRestaurants.isEmpty() && restaurants.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.SearchOff, contentDescription = null, modifier = Modifier.size(44.dp), tint = MutedInk)
                    Text("No restaurants match your filter", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onSearchChange(""); onCategorySelect("All") }) {
                        Text("Reset Filters", color = CrimsonRed)
                    }
                }
            }
        } else {
            items(filteredRestaurants, key = { it.id }) { restaurant ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    RestaurantCard(
                        restaurant = restaurant,
                        isFavorite = favoriteIds.contains(restaurant.id),
                        onFavoriteToggle = { onToggleFavorite(restaurant) },
                        onClick = { onOpenRestaurant(restaurant) }
                    )
                }
            }
        }
    }

    if (showAreaPicker) {
        AlertDialog(
            onDismissRequest = { showAreaPicker = false },
            title = { Text("Select Paharpur Delivery Area") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaharpurSeedData.paharpurAreas.forEach { area ->
                        ListItem(
                            headlineContent = { Text(area) },
                            leadingContent = {
                                RadioButton(
                                    selected = selectedArea == area,
                                    onClick = {
                                        onAreaSelect(area)
                                        showAreaPicker = false
                                    }
                                )
                            },
                            modifier = Modifier.clickable {
                                onAreaSelect(area)
                                showAreaPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAreaPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PromoHeroBanner(
    badge: String,
    title: String,
    subtitle: String,
    imageRes: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(300.dp)
            .height(148.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(CrimsonDark.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.35f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(color = SaffronGold, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkInk,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}
