package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.MenuItem
import com.example.data.model.Restaurant
import com.example.data.seed.PaharpurSeedData
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun PaharpurBrandEmblem(size: Dp = 56.dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = CrimsonRed,
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.RestaurantMenu,
                contentDescription = "PaharpurEats logo",
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun RatingBadge(rating: Double, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = RatingGreen,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = String.format("%.1f", rating),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun RestaurantCard(
    restaurant: Restaurant,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("restaurant_card_${restaurant.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = PaharpurSeedData.drawableForKey(restaurant.imageKey)),
                    contentDescription = restaurant.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (restaurant.featured) {
                            Surface(
                                color = CrimsonRed,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "FEATURED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (!restaurant.openNow) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "CLOSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            .testTag("fav_btn_${restaurant.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite ${restaurant.name}",
                            tint = if (isFavorite) CrimsonRed else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = CrimsonRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${restaurant.prepTimeMinutes}–${restaurant.prepTimeMinutes + 12} mins",
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkInk
                            )
                        }
                    }
                    if (restaurant.approved) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(13.dp))
                                Text("Verified", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = restaurant.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    RatingBadge(rating = restaurant.rating)
                }
                Text(
                    text = "${restaurant.category} • ${restaurant.area}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Delivery Rs. ${restaurant.deliveryFee.toInt()} • Min Rs. ${restaurant.minOrder.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${restaurant.reviewCount} reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun DishListRow(
    item: MenuItem,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dish_row_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.bestSeller) {
                        Surface(color = CrimsonLight, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "BESTSELLER",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (item.discountPercent > 0) {
                        Surface(color = RatingGreenBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "${item.discountPercent}% OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = RatingGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Rs. ${item.effectivePrice().toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.discountPercent > 0) {
                        Text(
                            text = "Rs. ${item.price.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
            }

            Box(modifier = Modifier.width(108.dp)) {
                Image(
                    painter = painterResource(id = PaharpurSeedData.drawableForKey(item.imageKey)),
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(108.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Button(
                    onClick = onQuickAdd,
                    enabled = item.available,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = CrimsonRed
                    ),
                    border = BorderStroke(1.dp, CrimsonRed),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 10.dp)
                        .heightIn(min = 36.dp)
                        .testTag("quick_add_${item.id}")
                ) {
                    Text(
                        text = if (item.available) "+ ADD" else "SOLD",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun QrCodeMatrixCanvas(token: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SoftGrey)
    ) {
        Canvas(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxSize()
        ) {
            val grid = 15
            val cell = size.minDimension / grid
            val hashSeed = token.hashCode()
            fun drawFinder(col: Int, row: Int) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(col * cell, row * cell),
                    size = Size(cell * 5, cell * 5)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset((col + 1) * cell, (row + 1) * cell),
                    size = Size(cell * 3, cell * 3)
                )
                drawRect(
                    color = Color.Black,
                    topLeft = Offset((col + 2) * cell, (row + 2) * cell),
                    size = Size(cell, cell)
                )
            }
            drawFinder(0, 0)
            drawFinder(grid - 5, 0)
            drawFinder(0, grid - 5)

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 6 && c < 6
                    val inTopRight = r < 6 && c >= grid - 6
                    val inBottomLeft = r >= grid - 6 && c < 6
                    if (!inTopLeft && !inTopRight && !inBottomLeft) {
                        val v = abs((hashSeed * 31 + r * 17 + c * 13 + token.getOrElse((r + c) % token.length.coerceAtLeast(1)) { 'A' }.code))
                        if (v % 2 == 0) {
                            drawRect(
                                color = Color(0xFF1C1C1C),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell * 0.92f, cell * 0.92f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LivePaharpurMapCanvas(
    progressFraction: Float,
    restaurantLabel: String,
    customerLabel: String,
    etaMinutes: Long,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "rider_pulse")
    val pulseRadius by pulse.animateFloat(
        initialValue = 12f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse_r"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF1F5F2),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Paharpur urban street grid
                val roadColor = Color.White
                val majorRoad = Color(0xFFFFE7C2)
                drawLine(roadColor, Offset(0f, h * 0.28f), Offset(w, h * 0.28f), strokeWidth = 14f)
                drawLine(roadColor, Offset(0f, h * 0.72f), Offset(w, h * 0.72f), strokeWidth = 14f)
                drawLine(majorRoad, Offset(w * 0.16f, 0f), Offset(w * 0.16f, h), strokeWidth = 20f)
                drawLine(roadColor, Offset(w * 0.52f, 0f), Offset(w * 0.52f, h), strokeWidth = 14f)
                drawLine(majorRoad, Offset(w * 0.84f, 0f), Offset(w * 0.84f, h), strokeWidth = 18f)

                val start = Offset(w * 0.18f, h * 0.72f)
                val mid = Offset(w * 0.52f, h * 0.34f)
                val end = Offset(w * 0.83f, h * 0.28f)

                // Route path
                val routePath = Path().apply {
                    moveTo(start.x, start.y)
                    lineTo(mid.x, start.y)
                    lineTo(mid.x, mid.y)
                    lineTo(end.x, end.y)
                }
                drawPath(
                    path = routePath,
                    color = CrimsonRed.copy(alpha = 0.35f),
                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                )

                // Active rider progress point
                val t = progressFraction.coerceIn(0f, 1f)
                val riderPos = when {
                    t < 0.33f -> {
                        val lt = t / 0.33f
                        Offset(start.x + (mid.x - start.x) * lt, start.y)
                    }
                    t < 0.66f -> {
                        val lt = (t - 0.33f) / 0.33f
                        Offset(mid.x, start.y + (mid.y - start.y) * lt)
                    }
                    else -> {
                        val lt = (t - 0.66f) / 0.34f
                        Offset(mid.x + (end.x - mid.x) * lt, mid.y + (end.y - mid.y) * lt)
                    }
                }

                // Restaurant marker
                drawCircle(color = SaffronGold, radius = 14f, center = start)
                drawCircle(color = Color.White, radius = 6f, center = start)

                // Customer marker
                drawCircle(color = RatingGreen, radius = 14f, center = end)
                drawCircle(color = Color.White, radius = 6f, center = end)

                // Rider pulse + marker
                drawCircle(color = CrimsonRed.copy(alpha = 0.25f), radius = pulseRadius, center = riderPos)
                drawCircle(color = CrimsonRed, radius = 13f, center = riderPos)
                drawCircle(color = Color.White, radius = 5f, center = riderPos)
            }

            // Road & pin overlays
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "Paharpur Live GPS • D.I. Khan Rd",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                color = CrimsonRed,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = if (etaMinutes > 0) "ETA $etaMinutes min" else "Arrived",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(color = Color.White.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Kitchen: $restaurantLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(color = Color.White.copy(alpha = 0.92f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Drop: $customerLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = RatingGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
