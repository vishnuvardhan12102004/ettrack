package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.ExploreDatabase
import com.example.data.local.LocalTravelRepository
import com.example.data.local.PlaceReviewEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecentLocationEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedTripEntity
import com.example.data.local.WishlistEntity
import com.example.data.location.DeviceLocationProvider
import com.example.data.remote.DiscoveryRepository
import com.example.model.AiChatMessage
import com.example.model.BudgetTier
import com.example.model.Destination
import com.example.model.ExplorePresets
import com.example.model.GroupType
import com.example.model.LoadState
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.model.TripPlanRequest
import com.example.model.TripPlanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ExploreRoute {
    data object Discover : ExploreRoute
    data object MapView : ExploreRoute
    data object Assistant : ExploreRoute
    data object Planner : ExploreRoute
    data object Saved : ExploreRoute
    data class CategoryList(val category: PlaceCategory) : ExploreRoute
    data class PlaceDetail(val place: PlaceItem) : ExploreRoute
}

enum class MainTab(val route: ExploreRoute) {
    DISCOVER(ExploreRoute.Discover),
    MAP(ExploreRoute.MapView),
    ASSISTANT(ExploreRoute.Assistant),
    PLANNER(ExploreRoute.Planner),
    SAVED(ExploreRoute.Saved)
}

data class ExploreUiState(
    val selectedDestination: Destination = ExplorePresets.popularDestinations.first(),
    val overviewState: LoadState<Map<PlaceCategory, List<PlaceItem>>> = LoadState.Idle,
    val overviewPlaces: Map<PlaceCategory, List<PlaceItem>> = emptyMap(),
    val activeCategory: PlaceCategory = PlaceCategory.TEMPLES,
    val categoryState: LoadState<List<PlaceItem>> = LoadState.Idle,
    val categoryRadiusMeters: Int = 8000,
    val searchQuery: String = "",
    val searchSuggestions: List<Destination> = emptyList(),
    val isSearching: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val locationStatusMessage: String? = null,
    val mapSelectedCategory: PlaceCategory? = null,
    val mapSelectedPlace: PlaceItem? = null,
    val chatMessages: List<AiChatMessage> = emptyList(),
    val isAiThinking: Boolean = false,
    val tripDays: Int = 2,
    val tripGroup: GroupType = GroupType.FAMILY,
    val tripBudget: BudgetTier = BudgetTier.BALANCED,
    val tripInterests: Set<PlaceCategory> = setOf(
        PlaceCategory.TEMPLES,
        PlaceCategory.TOURIST,
        PlaceCategory.FOOD,
        PlaceCategory.SHOPPING
    ),
    val tripPlanState: LoadState<TripPlanResult> = LoadState.Idle,
    val activeSavedTripId: String? = null,
    val statusBanner: String? = null
)

class ExploreXViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context = application.applicationContext
    private val discoveryRepo = DiscoveryRepository()
    private val locationProvider = DeviceLocationProvider(context)
    private val db = ExploreDatabase.getInstance(context)
    private val localRepo = LocalTravelRepository(db.exploreDao())
    private val prefsRepo = PreferencesRepository(context)
    private val aiRepo: AiRepository = PlaceholderAiRepository()

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    val isDarkTheme: StateFlow<Boolean> = prefsRepo.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val travelerName: StateFlow<String> = prefsRepo.travelerName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Explorer")

    val favorites: StateFlow<List<SavedPlaceEntity>> = localRepo.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistItems: StateFlow<List<SavedPlaceEntity>> = localRepo.wishlistItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlists: StateFlow<List<WishlistEntity>> = localRepo.wishlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReviews: StateFlow<List<PlaceReviewEntity>> = localRepo.allReviews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentLocations: StateFlow<List<RecentLocationEntity>> = localRepo.recentLocations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedTrips: StateFlow<List<SavedTripEntity>> = localRepo.savedTrips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var searchJob: Job? = null
    private var overviewJob: Job? = null
    private var categoryJob: Job? = null

    init {
        val initial = ExplorePresets.popularDestinations.first()
        _uiState.update {
            it.copy(
                chatMessages = listOf(
                    AiChatMessage(
                        id = "welcome",
                        isUser = false,
                        text = "[Sample Preview — enable Firebase for live Gemini AI]\n\n" +
                            "Welcome to ExploreX! Pick any destination worldwide and ask me about famous temples, " +
                            "local food, shopping markets, places within 5 km, budget ideas, or a 1-day itinerary.",
                        isSamplePreview = true
                    )
                )
            )
        }
        selectDestination(initial, recordHistory = false)
    }

    fun toggleTheme() {
        viewModelScope.launch {
            prefsRepo.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun updateTravelerName(name: String) {
        viewModelScope.launch {
            prefsRepo.setTravelerName(name)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchSuggestions = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isSearching = true) }
            val result = discoveryRepo.searchLocations(query)
            result.onSuccess { list ->
                _uiState.update { it.copy(searchSuggestions = list, isSearching = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        searchSuggestions = emptyList(),
                        isSearching = false,
                        locationStatusMessage = "Search unavailable: ${err.localizedMessage ?: "check network"}"
                    )
                }
            }
        }
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, locationStatusMessage = null) }
            val result = discoveryRepo.searchLocations(trimmed)
            result.onSuccess { list ->
                val first = list.firstOrNull()
                if (first != null) {
                    _uiState.update { it.copy(searchSuggestions = emptyList(), isSearching = false, searchQuery = first.name) }
                    selectDestination(first)
                } else {
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchSuggestions = emptyList(),
                            locationStatusMessage = "No matching destination found for \"$trimmed\"."
                        )
                    }
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        locationStatusMessage = "Unable to search right now. Check your internet connection."
                    )
                }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", searchSuggestions = emptyList(), isSearching = false) }
    }

    fun selectDestination(destination: Destination, recordHistory: Boolean = true) {
        _uiState.update {
            it.copy(
                selectedDestination = destination,
                searchQuery = "",
                searchSuggestions = emptyList(),
                overviewState = LoadState.Loading,
                mapSelectedPlace = null,
                locationStatusMessage = null
            )
        }
        if (recordHistory) {
            viewModelScope.launch { localRepo.recordRecentLocation(destination) }
        }
        overviewJob?.cancel()
        overviewJob = viewModelScope.launch {
            try {
                val enriched = discoveryRepo.enrichDestination(destination)
                _uiState.update { it.copy(selectedDestination = enriched) }
                val overview = discoveryRepo.fetchDestinationOverview(enriched)
                _uiState.update {
                    it.copy(
                        overviewPlaces = overview,
                        overviewState = LoadState.Success(overview)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        overviewState = LoadState.Error(
                            e.localizedMessage ?: "Couldn't load nearby places. Tap retry."
                        )
                    )
                }
            }
        }
    }

    fun refreshOverview() {
        selectDestination(_uiState.value.selectedDestination, recordHistory = false)
    }

    fun loadCategory(category: PlaceCategory, radiusMeters: Int = _uiState.value.categoryRadiusMeters, forceRefresh: Boolean = false) {
        _uiState.update {
            it.copy(
                activeCategory = category,
                categoryRadiusMeters = radiusMeters,
                categoryState = LoadState.Loading
            )
        }
        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            val dest = _uiState.value.selectedDestination
            val result = discoveryRepo.fetchPlacesByCategory(
                lat = dest.latitude,
                lon = dest.longitude,
                category = category,
                radiusMeters = radiusMeters,
                forceRefresh = forceRefresh
            )
            result.onSuccess { list ->
                _uiState.update { current ->
                    val merged = current.overviewPlaces.toMutableMap()
                    if (list.isNotEmpty()) merged[category] = list
                    current.copy(
                        categoryState = LoadState.Success(list),
                        overviewPlaces = merged
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        categoryState = LoadState.Error(
                            err.localizedMessage ?: "Could not load ${category.label}. Please retry."
                        )
                    )
                }
            }
        }
    }

    fun detectCurrentLocation() {
        viewModelScope.launch {
            if (!locationProvider.hasLocationPermission()) {
                _uiState.update { it.copy(locationStatusMessage = "Location permission is needed to detect nearby places.") }
                return@launch
            }
            _uiState.update { it.copy(isDetectingLocation = true, locationStatusMessage = "Detecting your GPS location…") }
            val point = locationProvider.getCurrentLocation()
            if (point == null) {
                _uiState.update {
                    it.copy(
                        isDetectingLocation = false,
                        locationStatusMessage = "Couldn't get a GPS fix. Try enabling location services or searching a city."
                    )
                }
                return@launch
            }
            val geo = discoveryRepo.reverseGeocode(point.latitude, point.longitude)
            _uiState.update { it.copy(isDetectingLocation = false) }
            geo.onSuccess { dest ->
                selectDestination(dest)
            }.onFailure {
                selectDestination(
                    Destination(
                        id = "gps_${point.latitude}_${point.longitude}",
                        name = "Current Location",
                        displayName = String.format(java.util.Locale.US, "%.4f° N, %.4f° E", point.latitude, point.longitude),
                        region = "",
                        country = "",
                        latitude = point.latitude,
                        longitude = point.longitude
                    )
                )
            }
        }
    }

    fun selectMapCategory(category: PlaceCategory?) {
        _uiState.update { it.copy(mapSelectedCategory = category, mapSelectedPlace = null) }
        if (category != null && _uiState.value.overviewPlaces[category].isNullOrEmpty()) {
            loadCategory(category, radiusMeters = _uiState.value.categoryRadiusMeters)
        }
    }

    fun selectMapPlace(place: PlaceItem?) {
        _uiState.update { it.copy(mapSelectedPlace = place) }
    }

    fun sendAiMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _uiState.value.isAiThinking) return
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            isSamplePreview = false
        )
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                isAiThinking = true
            )
        }
        viewModelScope.launch {
            val state = _uiState.value
            val reply = aiRepo.askTravelAssistant(
                question = trimmed,
                destination = state.selectedDestination,
                placesByCategory = state.overviewPlaces,
                history = state.chatMessages
            )
            val aiMsg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = reply,
                isSamplePreview = !aiRepo.isLiveAiEnabled
            )
            _uiState.update {
                it.copy(
                    chatMessages = it.chatMessages + aiMsg,
                    isAiThinking = false
                )
            }
        }
    }

    fun setTripDays(days: Int) {
        _uiState.update { it.copy(tripDays = days.coerceIn(1, 5)) }
    }

    fun setTripGroup(group: GroupType) {
        _uiState.update { it.copy(tripGroup = group) }
    }

    fun setTripBudget(budget: BudgetTier) {
        _uiState.update { it.copy(tripBudget = budget) }
    }

    fun toggleTripInterest(category: PlaceCategory) {
        _uiState.update { state ->
            val updated = state.tripInterests.toMutableSet()
            if (!updated.add(category) && updated.size > 1) {
                updated.remove(category)
            }
            state.copy(tripInterests = updated)
        }
    }

    fun generateTripPlan() {
        val state = _uiState.value
        _uiState.update { it.copy(tripPlanState = LoadState.Loading) }
        viewModelScope.launch {
            try {
                val request = TripPlanRequest(
                    destination = state.selectedDestination,
                    days = state.tripDays,
                    groupType = state.tripGroup,
                    budgetTier = state.tripBudget,
                    interests = state.tripInterests
                )
                val result = aiRepo.generateSmartItinerary(request, state.overviewPlaces)
                _uiState.update { it.copy(tripPlanState = LoadState.Success(result), activeSavedTripId = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(tripPlanState = LoadState.Error(e.localizedMessage ?: "Failed to build itinerary.")) }
            }
        }
    }

    fun saveCurrentTripPlan(result: TripPlanResult) {
        viewModelScope.launch {
            localRepo.saveTrip(result)
            _uiState.update { it.copy(activeSavedTripId = result.id, statusBanner = "Itinerary saved locally.") }
        }
    }

    fun openSavedTrip(entity: SavedTripEntity) {
        val parsed = localRepo.parseTrip(entity) ?: return
        _uiState.update {
            it.copy(
                tripPlanState = LoadState.Success(parsed),
                activeSavedTripId = entity.id
            )
        }
    }

    fun deleteSavedTrip(id: String) {
        viewModelScope.launch { localRepo.deleteTrip(id) }
    }

    fun toggleFavorite(place: PlaceItem) {
        viewModelScope.launch {
            val saved = localRepo.toggleFavorite(place)
            _uiState.update {
                it.copy(statusBanner = if (saved) "Saved to Favorites" else "Removed from Favorites")
            }
        }
    }

    fun removeFavorite(id: String) {
        viewModelScope.launch { localRepo.removeFavorite(id) }
    }

    fun createWishlist(name: String) {
        viewModelScope.launch { localRepo.createWishlist(name) }
    }

    fun deleteWishlist(name: String) {
        viewModelScope.launch { localRepo.deleteWishlist(name) }
    }

    fun addPlaceToWishlist(place: PlaceItem, wishlistName: String) {
        viewModelScope.launch {
            localRepo.assignToWishlist(place, wishlistName)
            _uiState.update { it.copy(statusBanner = "Added to \"$wishlistName\"") }
        }
    }

    fun observeReviews(placeId: String): Flow<List<PlaceReviewEntity>> =
        localRepo.observeReviewsForPlace(placeId)

    fun submitReview(place: PlaceItem, rating: Int, comment: String) {
        viewModelScope.launch {
            localRepo.addReview(
                placeId = place.id,
                placeName = place.name,
                authorName = travelerName.value,
                rating = rating,
                comment = comment
            )
            _uiState.update { it.copy(statusBanner = "Review saved locally.") }
        }
    }

    fun deleteReview(id: Long) {
        viewModelScope.launch { localRepo.deleteReview(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { localRepo.clearHistory() }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null, locationStatusMessage = null) }
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasLocationPermission()
}
