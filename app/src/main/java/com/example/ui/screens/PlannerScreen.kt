package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BudgetTier
import com.example.model.GroupType
import com.example.model.LoadState
import com.example.model.PlaceCategory
import com.example.model.TripPlanResult
import com.example.ui.ExploreUiState
import com.example.ui.ExternalActions
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveOsmMap
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerScreen(
    uiState: ExploreUiState,
    onSetDays: (Int) -> Unit,
    onSetGroup: (GroupType) -> Unit,
    onSetBudget: (BudgetTier) -> Unit,
    onToggleInterest: (PlaceCategory) -> Unit,
    onGeneratePlan: () -> Unit,
    onSavePlan: (TripPlanResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "Smart Trip Planner",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Destination: ${uiState.selectedDestination.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FirebaseNoticeBanner(text = stringResource(R.string.ai_firebase_notice))
            }
        }

        // Configuration card
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Trip Length", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    (1..5).forEach { d ->
                        FilterChip(
                            selected = uiState.tripDays == d,
                            onClick = { onSetDays(d) },
                            label = { Text("$d ${if (d == 1) "Day" else "Days"}") },
                            modifier = Modifier.testTag("planner_days_$d")
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Who is traveling?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    GroupType.entries.forEach { group ->
                        FilterChip(
                            selected = uiState.tripGroup == group,
                            onClick = { onSetGroup(group) },
                            label = { Text(group.label) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Budget Style", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    BudgetTier.entries.forEach { tier ->
                        FilterChip(
                            selected = uiState.tripBudget == tier,
                            onClick = { onSetBudget(tier) },
                            label = { Text(tier.label) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("Interests", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    listOf(
                        PlaceCategory.TEMPLES,
                        PlaceCategory.TOURIST,
                        PlaceCategory.FOOD,
                        PlaceCategory.SHOPPING,
                        PlaceCategory.ENTERTAINMENT,
                        PlaceCategory.STAY
                    ).forEach { cat ->
                        FilterChip(
                            selected = cat in uiState.tripInterests,
                            onClick = { onToggleInterest(cat) },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onGeneratePlan,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_itinerary_button")
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Sample Itinerary")
                }
            }
        }

        when (val state = uiState.tripPlanState) {
            is LoadState.Idle -> {
                item {
                    EmptyStateCard(
                        title = "Plan your ${uiState.selectedDestination.name} route",
                        subtitle = "Choose days, group style, and interests above to build an ordered route map with distances."
                    )
                }
            }

            is LoadState.Loading -> {
                item {
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Building your ${uiState.tripDays}-day itinerary…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            is LoadState.Error -> {
                item {
                    EmptyStateCard(
                        title = "Couldn't generate itinerary",
                        subtitle = state.message,
                        actionLabel = "Retry",
                        onAction = onGeneratePlan
                    )
                }
            }

            is LoadState.Success -> {
                val plan = state.data
                val isSaved = uiState.activeSavedTripId == plan.id
                val allStops = plan.dayPlans.flatMap { it.stops }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${plan.destinationName} · ${plan.days}-Day Plan",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${plan.groupType} · ${plan.budgetTier} · ~${
                                        String.format(Locale.US, "%.1f km", plan.totalDistanceKm)
                                    } total",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            OutlinedButton(
                                onClick = { onSavePlan(plan) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("save_itinerary_button")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSaved) "Saved" else "Save")
                            }
                        }
                    }
                }

                // Route map preview
                item {
                    InteractiveOsmMap(
                        centerLat = allStops.firstOrNull()?.latitude ?: uiState.selectedDestination.latitude,
                        centerLon = allStops.firstOrNull()?.longitude ?: uiState.selectedDestination.longitude,
                        initialZoom = 13,
                        routeStops = allStops,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }

                items(plan.dayPlans, key = { it.dayNumber }) { day ->
                    GlassCard {
                        Text(
                            text = "Day ${day.dayNumber}: ${day.theme}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Approx. route distance: ${String.format(Locale.US, "%.1f km", day.totalDistanceKm)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            day.stops.forEach { stop ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(stop.category.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${stop.order}",
                                            color = Color(0xFF07131A),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${stop.timeSlot} · ${stop.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stop.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (stop.distanceFromPrevKm > 0.05) {
                                            Text(
                                                text = String.format(Locale.US, "+%.1f km from previous stop", stop.distanceFromPrevKm),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            ExternalActions.openDirections(context, stop.latitude, stop.longitude, stop.title)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Route,
                                            contentDescription = stringResource(R.string.cd_directions),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Travel Tips", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        plan.tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
