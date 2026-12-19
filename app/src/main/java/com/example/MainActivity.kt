package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import coil.ImageLoader
import com.example.data.remote.ExploreNetworkClient
import com.example.model.PlaceCategory
import com.example.ui.ExploreRoute
import com.example.ui.ExploreXViewModel
import com.example.ui.MainTab
import com.example.ui.components.ExploreXBackdrop
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CategoryExploreScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PlaceDetailScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.ExploreXTheme
import com.example.ui.theme.LocalGlassTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Coil with custom User-Agent so OpenStreetMap tiles & Wikipedia images load properly
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .okHttpClient(ExploreNetworkClient.okHttpClient)
                .crossfade(true)
                .build()
        )
        enableEdgeToEdge()
        setContent {
            val viewModel: ExploreXViewModel = viewModel()
            val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            ExploreXTheme(darkTheme = isDark) {
                ExploreXApp(viewModel = viewModel, isDarkTheme = isDark)
            }
        }
    }
}

private data class NavTabMeta(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabMeta(MainTab.DISCOVER, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    NavTabMeta(MainTab.MAP, R.string.nav_map, Icons.Rounded.Map, Icons.Outlined.Map, "nav_map"),
    NavTabMeta(MainTab.ASSISTANT, R.string.nav_assistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_assistant"),
    NavTabMeta(MainTab.PLANNER, R.string.nav_planner, Icons.Rounded.Route, Icons.Outlined.Route, "nav_planner"),
    NavTabMeta(MainTab.SAVED, R.string.nav_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_saved")
)

@Composable
private fun ExploreXApp(
    viewModel: ExploreXViewModel,
    isDarkTheme: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val travelerName by viewModel.travelerName.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val wishlistItems by viewModel.wishlistItems.collectAsStateWithLifecycle()
    val wishlists by viewModel.wishlists.collectAsStateWithLifecycle()
    val allReviews by viewModel.allReviews.collectAsStateWithLifecycle()
    val recentLocations by viewModel.recentLocations.collectAsStateWithLifecycle()
    val savedTrips by viewModel.savedTrips.collectAsStateWithLifecycle()

    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
    val backStack = remember { mutableStateListOf<ExploreRoute>(ExploreRoute.Discover) }
    val currentRoute = backStack.last()
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectCurrentLocation()
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    val requestLocation: () -> Unit = {
        if (viewModel.hasLocationPermission()) {
            viewModel.detectCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val navigateTab: (MainTab) -> Unit = { tab ->
        backStack.clear()
        backStack.add(tab.route)
    }

    val openCategory: (PlaceCategory) -> Unit = { cat ->
        viewModel.loadCategory(cat)
        backStack.add(ExploreRoute.CategoryList(cat))
    }

    val isSubScreen = currentRoute is ExploreRoute.CategoryList || currentRoute is ExploreRoute.PlaceDetail
    BackHandler(enabled = backStack.size > 1) {
        backStack.removeAt(backStack.lastIndex)
    }

    val activeTab = when (currentRoute) {
        ExploreRoute.Discover -> MainTab.DISCOVER
        ExploreRoute.MapView -> MainTab.MAP
        ExploreRoute.Assistant -> MainTab.ASSISTANT
        ExploreRoute.Planner -> MainTab.PLANNER
        ExploreRoute.Saved -> MainTab.SAVED
        is ExploreRoute.CategoryList -> MainTab.DISCOVER
        is ExploreRoute.PlaceDetail -> MainTab.DISCOVER
    }

    ExploreXBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val glass = LocalGlassTokens.current

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && !isSubScreen) {
                        NavigationBar(
                            containerColor = glass.navBarFill,
                            tonalElevation = 0.dp
                        ) {
                            navTabs.forEach { meta ->
                                val selected = activeTab == meta.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(meta.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                            contentDescription = stringResource(meta.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(meta.labelRes), maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag(meta.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !isSubScreen) {
                        NavigationRail(
                            containerColor = glass.navBarFill,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets(0))
                        ) {
                            navTabs.forEach { meta ->
                                val selected = activeTab == meta.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(meta.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                            contentDescription = stringResource(meta.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(meta.labelRes)) },
                                    modifier = Modifier.testTag(meta.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = currentRoute,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "explorex_route"
                        ) { route ->
                            when (route) {
                                ExploreRoute.Discover -> DiscoverScreen(
                                    uiState = uiState,
                                    favoriteIds = favoriteIds,
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                                    onSearchSubmit = { viewModel.submitSearch(uiState.searchQuery) },
                                    onClearSearch = viewModel::clearSearch,
                                    onCurrentLocationClick = requestLocation,
                                    onSelectDestination = { viewModel.selectDestination(it) },
                                    onOpenCategory = openCategory,
                                    onOpenPlace = { backStack.add(ExploreRoute.PlaceDetail(it)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenAssistant = { navigateTab(MainTab.ASSISTANT) },
                                    onOpenPlanner = { navigateTab(MainTab.PLANNER) },
                                    onOpenMap = { navigateTab(MainTab.MAP) },
                                    onRefreshOverview = viewModel::refreshOverview
                                )

                                ExploreRoute.MapView -> MapScreen(
                                    uiState = uiState,
                                    onSelectCategory = viewModel::selectMapCategory,
                                    onSelectPlace = viewModel::selectMapPlace,
                                    onOpenPlaceDetail = { backStack.add(ExploreRoute.PlaceDetail(it)) }
                                )

                                ExploreRoute.Assistant -> AssistantScreen(
                                    uiState = uiState,
                                    onSendMessage = viewModel::sendAiMessage
                                )

                                ExploreRoute.Planner -> PlannerScreen(
                                    uiState = uiState,
                                    onSetDays = viewModel::setTripDays,
                                    onSetGroup = viewModel::setTripGroup,
                                    onSetBudget = viewModel::setTripBudget,
                                    onToggleInterest = viewModel::toggleTripInterest,
                                    onGeneratePlan = viewModel::generateTripPlan,
                                    onSavePlan = viewModel::saveCurrentTripPlan
                                )

                                ExploreRoute.Saved -> SavedScreen(
                                    travelerName = travelerName,
                                    isDarkTheme = isDarkTheme,
                                    favorites = favorites,
                                    wishlistItems = wishlistItems,
                                    wishlists = wishlists,
                                    reviews = allReviews,
                                    recentLocations = recentLocations,
                                    savedTrips = savedTrips,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onUpdateTravelerName = viewModel::updateTravelerName,
                                    onOpenPlace = { backStack.add(ExploreRoute.PlaceDetail(it)) },
                                    onRemoveFavorite = viewModel::removeFavorite,
                                    onCreateWishlist = viewModel::createWishlist,
                                    onDeleteWishlist = viewModel::deleteWishlist,
                                    onDeleteReview = viewModel::deleteReview,
                                    onSelectDestination = { dest ->
                                        viewModel.selectDestination(dest)
                                        navigateTab(MainTab.DISCOVER)
                                    },
                                    onOpenSavedTrip = { entity ->
                                        viewModel.openSavedTrip(entity)
                                        navigateTab(MainTab.PLANNER)
                                    },
                                    onDeleteSavedTrip = viewModel::deleteSavedTrip,
                                    onClearHistory = viewModel::clearHistory
                                )

                                is ExploreRoute.CategoryList -> CategoryExploreScreen(
                                    category = route.category,
                                    destinationName = uiState.selectedDestination.name,
                                    radiusMeters = uiState.categoryRadiusMeters,
                                    state = uiState.categoryState,
                                    favoriteIds = favoriteIds,
                                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                                    onRadiusChange = { r -> viewModel.loadCategory(route.category, r) },
                                    onRefresh = { viewModel.loadCategory(route.category, forceRefresh = true) },
                                    onOpenPlace = { backStack.add(ExploreRoute.PlaceDetail(it)) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )

                                is ExploreRoute.PlaceDetail -> {
                                    val reviewsFlow = remember(route.place.id) {
                                        viewModel.observeReviews(route.place.id)
                                    }
                                    val placeReviews by reviewsFlow.collectAsState(initial = emptyList())
                                    PlaceDetailScreen(
                                        place = route.place,
                                        isFavorite = route.place.id in favoriteIds,
                                        reviews = placeReviews,
                                        wishlists = wishlists,
                                        onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                                        onToggleFavorite = { viewModel.toggleFavorite(route.place) },
                                        onAddToWishlist = { name -> viewModel.addPlaceToWishlist(route.place, name) },
                                        onSubmitReview = { rating, comment ->
                                            viewModel.submitReview(route.place, rating, comment)
                                        },
                                        onDeleteReview = viewModel::deleteReview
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
