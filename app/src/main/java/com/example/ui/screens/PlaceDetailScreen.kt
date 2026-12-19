package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaceReviewEntity
import com.example.data.local.WishlistEntity
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.ui.ExternalActions
import com.example.ui.components.AsyncPlaceImage
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveOsmMap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlaceDetailScreen(
    place: PlaceItem,
    isFavorite: Boolean,
    reviews: List<PlaceReviewEntity>,
    wishlists: List<WishlistEntity>,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToWishlist: (String) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onDeleteReview: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showWishlistDialog by remember { mutableStateOf(false) }
    var newWishlistName by remember { mutableStateOf("") }
    var ratingInput by remember { mutableIntStateOf(5) }
    var commentInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Image Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            ) {
                AsyncPlaceImage(
                    imageUrl = place.imageUrl,
                    category = place.category,
                    contentDescription = place.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x6607131A), Color.Transparent, Color(0xE607131A))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x8807131A))
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { showWishlistDialog = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x8807131A))
                                .testTag("detail_wishlist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = stringResource(R.string.cd_wishlist_add),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { ExternalActions.sharePlace(context, place) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x8807131A))
                                .testTag("detail_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x8807131A))
                                .testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (isFavorite) Color(0xFFFF6B6B) else Color.White
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = place.category.accent.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = place.subType,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF07131A),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    if (place.distanceKm > 0.0) {
                        Text(
                            text = "${place.formattedDistance()} away · ~${place.formattedTravelTime()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Primary Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { ExternalActions.openDirections(context, place.latitude, place.longitude, place.name) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_directions_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Directions")
                }
                place.phone?.let { phone ->
                    OutlinedButton(
                        onClick = { ExternalActions.dialPhone(context, phone) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call")
                    }
                }
                place.website?.let { url ->
                    OutlinedButton(
                        onClick = { ExternalActions.openWebsite(context, url) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Site")
                    }
                }
            }
        }

        // Description / Heritage Info
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = if (place.category == PlaceCategory.TEMPLES) "Temple Overview & Significance" else "About",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = place.description
                        ?: "Listed on OpenStreetMap under ${place.category.label}. Tap Directions for live navigation and route conditions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                place.extraNotes?.let { notes ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Source: ${place.sourceLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Key Metadata Rows
        item {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                InfoRow(Icons.Rounded.LocationOn, "Address", place.address)
                Spacer(Modifier.height(10.dp))
                InfoRow(
                    Icons.Rounded.Schedule,
                    if (place.category == PlaceCategory.TEMPLES) "Darshan / Opening Hours" else "Opening Hours",
                    place.openingHours ?: "Hours not listed on OpenStreetMap — verify before visiting"
                )
                Spacer(Modifier.height(10.dp))
                InfoRow(Icons.Rounded.Paid, "Entry Fee", place.fee ?: "Not specified")
                place.cuisine?.let {
                    Spacer(Modifier.height(10.dp))
                    InfoRow(Icons.Rounded.Star, "Cuisine / Specialty", it)
                }
                place.religion?.let {
                    Spacer(Modifier.height(10.dp))
                    InfoRow(Icons.Rounded.Star, "Tradition", it)
                }
            }
        }

        // Mini Interactive Map
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Location Map",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                InteractiveOsmMap(
                    centerLat = place.latitude,
                    centerLon = place.longitude,
                    initialZoom = 15,
                    places = listOf(place),
                    selectedPlaceId = place.id,
                    showControls = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }
        }

        // Local Reviews Section
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Traveler Notes & Reviews (${reviews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Stored locally on this device. No fabricated reviews are displayed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { ratingInput = star }) {
                            Icon(
                                imageVector = if (star <= ratingInput) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star stars",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = commentInput,
                    onValueChange = { commentInput = it },
                    placeholder = { Text("Share your real experience or tip…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input"),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            onSubmitReview(ratingInput, commentInput)
                            commentInput = ""
                        }
                    },
                    enabled = commentInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text("Save Review")
                }
            }
        }

        items(reviews, key = { it.id }) { rev ->
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(rev.authorName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(rev.createdAtMs)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${rev.rating}/5",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        IconButton(onClick = { onDeleteReview(rev.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete review",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showWishlistDialog) {
        AlertDialog(
            onDismissRequest = { showWishlistDialog = false },
            title = { Text("Save to Wishlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wishlists.forEach { w ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddToWishlist(w.name)
                                    showWishlistDialog = false
                                }
                        ) {
                            Text(
                                text = w.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newWishlistName,
                        onValueChange = { newWishlistName = it },
                        placeholder = { Text("Or create new wishlist…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newWishlistName.isNotBlank()) {
                            onAddToWishlist(newWishlistName.trim())
                            newWishlistName = ""
                            showWishlistDialog = false
                        }
                    }
                ) { Text("Create & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showWishlistDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
