package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.ui.ExploreUiState
import com.example.ui.ExternalActions
import com.example.ui.components.AsyncPlaceImage
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveOsmMap

@Composable
fun MapScreen(
    uiState: ExploreUiState,
    onSelectCategory: (PlaceCategory?) -> Unit,
    onSelectPlace: (PlaceItem?) -> Unit,
    onOpenPlaceDetail: (PlaceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val markers = remember(uiState.overviewPlaces, uiState.mapSelectedCategory) {
        if (uiState.mapSelectedCategory == null) {
            uiState.overviewPlaces.values.flatten()
        } else {
            uiState.overviewPlaces[uiState.mapSelectedCategory].orEmpty()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = "Interactive Map",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${uiState.selectedDestination.name} · ${markers.size} places shown",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = uiState.mapSelectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All") },
                    modifier = Modifier.testTag("map_chip_all")
                )
            }
            items(PlaceCategory.entries, key = { it.id }) { cat ->
                FilterChip(
                    selected = uiState.mapSelectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.shortLabel) },
                    leadingIcon = {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = cat.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("map_chip_${cat.id}")
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            InteractiveOsmMap(
                centerLat = uiState.selectedDestination.latitude,
                centerLon = uiState.selectedDestination.longitude,
                initialZoom = 13,
                places = markers,
                selectedPlaceId = uiState.mapSelectedPlace?.id,
                onPlaceClick = { onSelectPlace(it) },
                modifier = Modifier.fillMaxSize()
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.mapSelectedPlace != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
            ) {
                uiState.mapSelectedPlace?.let { selected ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncPlaceImage(
                                imageUrl = selected.imageUrl,
                                category = selected.category,
                                contentDescription = selected.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selected.category.shortLabel} · ${selected.formattedDistance()} · ~${selected.formattedTravelTime()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = selected.category.accent
                                )
                            }
                            IconButton(onClick = { onSelectPlace(null) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenPlaceDetail(selected) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Details")
                            }
                            OutlinedButton(
                                onClick = {
                                    ExternalActions.openDirections(context, selected.latitude, selected.longitude, selected.name)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Route")
                            }
                        }
                    }
                }
            }
        }
    }
}
