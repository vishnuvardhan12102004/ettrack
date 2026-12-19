package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LoadState
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.ui.ExternalActions
import com.example.ui.components.AsyncPlaceImage
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard

@Composable
fun CategoryExploreScreen(
    category: PlaceCategory,
    destinationName: String,
    radiusMeters: Int,
    state: LoadState<List<PlaceItem>>,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onRadiusChange: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenPlace: (PlaceItem) -> Unit,
    onToggleFavorite: (PlaceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filterText by remember { mutableStateOf("") }
    val radii = listOf(2000 to "2 km", 5000 to "5 km", 8000 to "8 km", 15000 to "15 km")

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            CategoryIconBadge(category = category, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Around $destinationName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("category_refresh_button")) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Filter search + radius chips
        OutlinedTextField(
            value = filterText,
            onValueChange = { filterText = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Filter ${category.shortLabel.lowercase()} by name or type") },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("category_filter_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(radii) { (meters, label) ->
                FilterChip(
                    selected = radiusMeters == meters,
                    onClick = { onRadiusChange(meters) },
                    label = { Text(label) }
                )
            }
        }

        when (state) {
            is LoadState.Loading, is LoadState.Idle -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Searching ${category.label.lowercase()} near $destinationName…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is LoadState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        title = "Unable to load ${category.label}",
                        subtitle = state.message,
                        actionLabel = "Retry",
                        onAction = onRefresh
                    )
                }
            }

            is LoadState.Success -> {
                val filtered = remember(state.data, filterText) {
                    val q = filterText.trim().lowercase()
                    if (q.isEmpty()) state.data
                    else state.data.filter {
                        it.name.lowercase().contains(q) ||
                            it.subType.lowercase().contains(q) ||
                            it.address.lowercase().contains(q) ||
                            (it.cuisine?.lowercase()?.contains(q) == true)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            title = "No matches found",
                            subtitle = "Try expanding the search radius or clearing your filter.",
                            actionLabel = "Expand to 15 km",
                            onAction = { onRadiusChange(15000) }
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { place ->
                            GlassCard(
                                onClick = { onOpenPlace(place) },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncPlaceImage(
                                        imageUrl = place.imageUrl,
                                        category = place.category,
                                        contentDescription = place.name,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = place.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(place.cuisine ?: place.subType, place.fee).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = place.category.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = place.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${place.formattedDistance()} · ~${place.formattedTravelTime()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(onClick = { onToggleFavorite(place) }) {
                                            Icon(
                                                imageVector = if (place.id in favoriteIds) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = stringResource(R.string.cd_favorite),
                                                tint = if (place.id in favoriteIds) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            ExternalActions.openDirections(context, place.latitude, place.longitude, place.name)
                                        }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Directions,
                                                contentDescription = stringResource(R.string.cd_directions),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}
