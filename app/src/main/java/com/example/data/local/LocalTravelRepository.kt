package com.example.data.local

import com.example.data.remote.ExploreNetworkClient
import com.example.model.Destination
import com.example.model.PlaceCategory
import com.example.model.PlaceItem
import com.example.model.TripPlanResult
import kotlinx.coroutines.flow.Flow

class LocalTravelRepository(private val dao: ExploreDao) {
    val favorites: Flow<List<SavedPlaceEntity>> = dao.observeFavorites()
    val wishlistItems: Flow<List<SavedPlaceEntity>> = dao.observeWishlistItems()
    val wishlists: Flow<List<WishlistEntity>> = dao.observeWishlists()
    val allReviews: Flow<List<PlaceReviewEntity>> = dao.observeAllReviews()
    val recentLocations: Flow<List<RecentLocationEntity>> = dao.observeRecentLocations()
    val savedTrips: Flow<List<SavedTripEntity>> = dao.observeSavedTrips()

    private val tripAdapter = ExploreNetworkClient.moshi.adapter(TripPlanResult::class.java)

    suspend fun toggleFavorite(place: PlaceItem): Boolean {
        val existing = dao.getSavedPlaceById(place.id)
        return if (existing != null && existing.isFavorite) {
            if (existing.wishlistName != null) {
                dao.upsertSavedPlace(existing.copy(isFavorite = false))
            } else {
                dao.deleteSavedPlace(place.id)
            }
            false
        } else {
            dao.upsertSavedPlace(
                place.toEntity(
                    isFavorite = true,
                    wishlistName = existing?.wishlistName
                )
            )
            true
        }
    }

    suspend fun assignToWishlist(place: PlaceItem, wishlistName: String) {
        dao.insertWishlist(WishlistEntity(name = wishlistName.trim()))
        val existing = dao.getSavedPlaceById(place.id)
        dao.upsertSavedPlace(
            place.toEntity(
                isFavorite = existing?.isFavorite ?: true,
                wishlistName = wishlistName.trim()
            )
        )
    }

    suspend fun createWishlist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank()) {
            dao.insertWishlist(WishlistEntity(name = trimmed))
        }
    }

    suspend fun deleteWishlist(name: String) {
        dao.clearWishlistAssignment(name)
        dao.deleteWishlist(name)
    }

    suspend fun removeFavorite(id: String) {
        dao.deleteSavedPlace(id)
    }

    fun observeReviewsForPlace(placeId: String): Flow<List<PlaceReviewEntity>> =
        dao.observeReviewsForPlace(placeId)

    suspend fun addReview(placeId: String, placeName: String, authorName: String, rating: Int, comment: String) {
        val safeAuthor = authorName.trim().ifBlank { "Traveler" }
        val safeComment = comment.trim()
        if (safeComment.isBlank()) return
        dao.insertReview(
            PlaceReviewEntity(
                placeId = placeId,
                placeName = placeName,
                authorName = safeAuthor,
                rating = rating.coerceIn(1, 5),
                comment = safeComment
            )
        )
    }

    suspend fun deleteReview(id: Long) = dao.deleteReview(id)

    suspend fun recordRecentLocation(destination: Destination) {
        dao.upsertRecentLocation(
            RecentLocationEntity(
                id = destination.id,
                name = destination.name,
                displayName = destination.displayName,
                region = destination.region,
                country = destination.country,
                latitude = destination.latitude,
                longitude = destination.longitude,
                visitedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearHistory() = dao.clearRecentLocations()

    suspend fun saveTrip(result: TripPlanResult) {
        val json = runCatching { tripAdapter.toJson(result) }.getOrDefault("{}")
        val summary = "${result.days}-day ${result.groupType.lowercase()} · ${result.budgetTier} · ${
            String.format(java.util.Locale.US, "%.1f km", result.totalDistanceKm)
        }"
        dao.upsertSavedTrip(
            SavedTripEntity(
                id = result.id,
                destinationName = result.destinationName,
                days = result.days,
                groupType = result.groupType,
                budgetTier = result.budgetTier,
                totalDistanceKm = result.totalDistanceKm,
                summaryLine = summary,
                planJson = json,
                createdAtMs = result.createdAtMs
            )
        )
    }

    fun parseTrip(entity: SavedTripEntity): TripPlanResult? =
        runCatching { tripAdapter.fromJson(entity.planJson) }.getOrNull()

    suspend fun deleteTrip(id: String) = dao.deleteSavedTrip(id)

    private fun PlaceItem.toEntity(isFavorite: Boolean, wishlistName: String?) = SavedPlaceEntity(
        id = id,
        name = name,
        categoryId = category.id,
        subType = subType,
        latitude = latitude,
        longitude = longitude,
        address = address,
        imageUrl = imageUrl,
        openingHours = openingHours,
        phone = phone,
        website = website,
        fee = fee,
        description = description,
        isFavorite = isFavorite,
        wishlistName = wishlistName,
        savedAtMs = System.currentTimeMillis()
    )

    companion object {
        fun SavedPlaceEntity.toPlaceItem(): PlaceItem = PlaceItem(
            id = id,
            name = name,
            category = PlaceCategory.fromId(categoryId),
            subType = subType,
            latitude = latitude,
            longitude = longitude,
            address = address,
            distanceKm = 0.0,
            estTravelMinutes = 0,
            openingHours = openingHours,
            phone = phone,
            website = website,
            fee = fee,
            description = description,
            imageUrl = imageUrl,
            sourceLabel = "Saved locally"
        )
    }
}
