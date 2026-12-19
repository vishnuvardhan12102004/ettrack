package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatEntertainmentColor
import com.example.ui.theme.CatEssentialsColor
import com.example.ui.theme.CatFoodColor
import com.example.ui.theme.CatShoppingColor
import com.example.ui.theme.CatStayColor
import com.example.ui.theme.CatTempleColor
import com.example.ui.theme.CatTouristColor
import com.example.ui.theme.CatTransportColor

enum class PlaceCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
) {
    TEMPLES(
        id = "temples",
        label = "Famous Temples",
        shortLabel = "Temples",
        subtitle = "Sacred shrines, heritage & darshan",
        accent = CatTempleColor,
        icon = Icons.Rounded.AccountBalance
    ),
    TOURIST(
        id = "tourist",
        label = "Tourist Places",
        shortLabel = "Sights",
        subtitle = "Monuments, lakes, peaks & parks",
        accent = CatTouristColor,
        icon = Icons.Rounded.Landscape
    ),
    SHOPPING(
        id = "shopping",
        label = "Shopping & Markets",
        shortLabel = "Shopping",
        subtitle = "Malls, bazaars, crafts & jewellery",
        accent = CatShoppingColor,
        icon = Icons.Rounded.ShoppingBag
    ),
    FOOD(
        id = "food",
        label = "Food & Restaurants",
        shortLabel = "Food",
        subtitle = "Local dishes, street food & cafes",
        accent = CatFoodColor,
        icon = Icons.Rounded.Restaurant
    ),
    STAY(
        id = "stay",
        label = "Accommodation",
        shortLabel = "Stays",
        subtitle = "Hotels, resorts, hostels & lodges",
        accent = CatStayColor,
        icon = Icons.Rounded.Hotel
    ),
    TRANSPORT(
        id = "transport",
        label = "Transportation",
        shortLabel = "Transit",
        subtitle = "Rail, bus, airports & taxis",
        accent = CatTransportColor,
        icon = Icons.Rounded.DirectionsTransit
    ),
    ENTERTAINMENT(
        id = "entertainment",
        label = "Entertainment",
        shortLabel = "Fun",
        subtitle = "Cinemas, arcades, culture & parks",
        accent = CatEntertainmentColor,
        icon = Icons.Rounded.ConfirmationNumber
    ),
    ESSENTIALS(
        id = "essentials",
        label = "Important Places",
        shortLabel = "Essentials",
        subtitle = "Hospitals, police, ATMs & banks",
        accent = CatEssentialsColor,
        icon = Icons.Rounded.LocalHospital
    );

    companion object {
        fun fromId(id: String): PlaceCategory =
            entries.firstOrNull { it.id == id } ?: TOURIST
    }
}

data class Destination(
    val id: String,
    val name: String,
    val displayName: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val summary: String? = null,
    val imageUrl: String? = null,
    val lastUpdatedLabel: String = "Live OpenStreetMap"
)

data class PlaceItem(
    val id: String,
    val name: String,
    val category: PlaceCategory,
    val subType: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val distanceKm: Double,
    val estTravelMinutes: Int,
    val openingHours: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val fee: String? = null,
    val cuisine: String? = null,
    val description: String? = null,
    val religion: String? = null,
    val extraNotes: String? = null,
    val imageUrl: String? = null,
    val wikiTitle: String? = null,
    val sourceLabel: String = "OpenStreetMap"
) {
    fun formattedDistance(): String = when {
        distanceKm < 0.1 -> "< 100 m"
        distanceKm < 1.0 -> "${(distanceKm * 1000).toInt()} m"
        else -> String.format(java.util.Locale.US, "%.1f km", distanceKm)
    }

    fun formattedTravelTime(): String = when {
        estTravelMinutes <= 1 -> "1 min"
        estTravelMinutes < 60 -> "$estTravelMinutes min"
        else -> "${estTravelMinutes / 60}h ${estTravelMinutes % 60}m"
    }
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isSamplePreview: Boolean = !isUser
)

enum class GroupType(val label: String) {
    FAMILY("Family"),
    FRIENDS("Friends"),
    SOLO("Solo"),
    COUPLE("Couple")
}

enum class BudgetTier(val label: String) {
    BUDGET("Budget"),
    BALANCED("Balanced"),
    LUXURY("Luxury")
}

data class TripPlanRequest(
    val destination: Destination,
    val days: Int,
    val groupType: GroupType,
    val budgetTier: BudgetTier,
    val interests: Set<PlaceCategory>
)

data class TripStop(
    val order: Int,
    val timeSlot: String,
    val title: String,
    val category: PlaceCategory,
    val notes: String,
    val latitude: Double,
    val longitude: Double,
    val distanceFromPrevKm: Double
)

data class TripDayPlan(
    val dayNumber: Int,
    val theme: String,
    val stops: List<TripStop>,
    val totalDistanceKm: Double
)

data class TripPlanResult(
    val id: String,
    val destinationName: String,
    val days: Int,
    val groupType: String,
    val budgetTier: String,
    val totalDistanceKm: Double,
    val dayPlans: List<TripDayPlan>,
    val tips: List<String>,
    val isSamplePreview: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

sealed interface LoadState<out T> {
    data object Idle : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}
