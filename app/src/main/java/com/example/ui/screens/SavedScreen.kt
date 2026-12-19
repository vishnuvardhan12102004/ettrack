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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalTravelRepository.Companion.toPlaceItem
import com.example.data.local.PlaceReviewEntity
import com.example.data.local.RecentLocationEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedTripEntity
import com.example.data.local.WishlistEntity
import com.example.model.Destination
import com.example.model.PlaceItem
import com.example.ui.components.AsyncPlaceImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.GlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedScreen(
    travelerName: String,
    isDarkTheme: Boolean,
    favorites: List<SavedPlaceEntity>,
    wishlistItems: List<SavedPlaceEntity>,
    wishlists: List<WishlistEntity>,
    reviews: List<PlaceReviewEntity>,
    recentLocations: List<RecentLocationEntity>,
    savedTrips: List<SavedTripEntity>,
    onToggleTheme: () -> Unit,
    onUpdateTravelerName: (String) -> Unit,
    onOpenPlace: (PlaceItem) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onCreateWishlist: (String) -> Unit,
    onDeleteWishlist: (String) -> Unit,
    onDeleteReview: (Long) -> Unit,
    onSelectDestination: (Destination) -> Unit,
    onOpenSavedTrip: (SavedTripEntity) -> Unit,
    onDeleteSavedTrip: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showWishlistDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Favorites", "Wishlists", "Reviews", "History")

    Column(modifier = modifier.fillMaxSize()) {
        // Local Profile Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = travelerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${favorites.size} saved · ${savedTrips.size} trips · ${reviews.size} notes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showNameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit traveler name",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isDarkTheme) "Dark Glass Theme" else "Light Glass Theme",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleTheme() },
                        modifier = Modifier.testTag("saved_theme_switch")
                    )
                }
            }
            FirebaseNoticeBanner(text = stringResource(R.string.local_storage_notice))
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (favorites.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No favorites yet",
                                subtitle = "Tap the heart icon on any temple, restaurant, or sight to save it here."
                            )
                        }
                    } else {
                        items(favorites, key = { it.id }) { fav ->
                            SavedPlaceRow(
                                entity = fav,
                                onOpen = { onOpenPlace(fav.toPlaceItem()) },
                                onDelete = { onRemoveFavorite(fav.id) }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        GlassCard(
                            onClick = { showWishlistDialog = true },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Create New Wishlist", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (wishlists.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No wishlists created",
                                subtitle = "Organize places into collections like \"Weekend Trip\" or \"Must-Try Food\"."
                            )
                        }
                    } else {
                        items(wishlists, key = { it.name }) { wl ->
                            val itemsInList = wishlistItems.filter { it.wishlistName == wl.name }
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(wl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${itemsInList.size} places", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteWishlist(wl.name) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete wishlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                itemsInList.forEach { entry ->
                                    Text(
                                        text = "• ${entry.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clickable { onOpenPlace(entry.toPlaceItem()) }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (reviews.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No reviews yet",
                                subtitle = "Open any place detail page to leave your own travel notes and rating."
                            )
                        }
                    } else {
                        items(reviews, key = { it.id }) { rev ->
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rev.placeName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(rev.createdAtMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                        Text("${rev.rating}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                        IconButton(onClick = { onDeleteReview(rev.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete review", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                else -> {
                    if (savedTrips.isNotEmpty()) {
                        item {
                            Text("Saved Trip Plans", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                        items(savedTrips, key = { it.id }) { trip ->
                            GlassCard(onClick = { onOpenSavedTrip(trip) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Route, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(trip.destinationName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(trip.summaryLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteSavedTrip(trip.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete trip", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recently Viewed Locations", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            if (recentLocations.isNotEmpty()) {
                                TextButton(onClick = onClearHistory) { Text("Clear") }
                            }
                        }
                    }

                    if (recentLocations.isEmpty() && savedTrips.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No travel history yet",
                                subtitle = "Destinations you search and itineraries you save will appear here."
                            )
                        }
                    } else {
                        items(recentLocations, key = { it.id }) { loc ->
                            GlassCard(
                                onClick = {
                                    onSelectDestination(
                                        Destination(
                                            id = loc.id,
                                            name = loc.name,
                                            displayName = loc.displayName,
                                            region = loc.region,
                                            country = loc.country,
                                            latitude = loc.latitude,
                                            longitude = loc.longitude
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(loc.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            loc.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(travelerName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Local Traveler Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text("Display name for local reviews") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateTravelerName(nameInput)
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWishlistDialog) {
        var wlName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWishlistDialog = false },
            title = { Text("New Wishlist") },
            text = {
                OutlinedTextField(
                    value = wlName,
                    onValueChange = { wlName = it },
                    singleLine = true,
                    placeholder = { Text("e.g., Family Pilgrimage") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (wlName.isNotBlank()) {
                        onCreateWishlist(wlName)
                        showWishlistDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showWishlistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SavedPlaceRow(
    entity: SavedPlaceEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val place = entity.toPlaceItem()
    GlassCard(onClick = onOpen, contentPadding = PaddingValues(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncPlaceImage(
                imageUrl = place.imageUrl,
                category = place.category,
                contentDescription = place.name,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(place.category.label, style = MaterialTheme.typography.labelSmall, color = place.category.accent)
                Text(place.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Remove favorite", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
