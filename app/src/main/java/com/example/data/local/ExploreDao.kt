package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExploreDao {
    // Saved places / favorites
    @Query("SELECT * FROM saved_places WHERE isFavorite = 1 ORDER BY savedAtMs DESC")
    fun observeFavorites(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM saved_places WHERE wishlistName IS NOT NULL ORDER BY savedAtMs DESC")
    fun observeWishlistItems(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM saved_places WHERE id = :id LIMIT 1")
    suspend fun getSavedPlaceById(id: String): SavedPlaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPlace(entity: SavedPlaceEntity)

    @Query("DELETE FROM saved_places WHERE id = :id")
    suspend fun deleteSavedPlace(id: String)

    // Wishlists
    @Query("SELECT * FROM wishlists ORDER BY createdAtMs DESC")
    fun observeWishlists(): Flow<List<WishlistEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWishlist(entity: WishlistEntity)

    @Query("DELETE FROM wishlists WHERE name = :name")
    suspend fun deleteWishlist(name: String)

    @Query("UPDATE saved_places SET wishlistName = NULL WHERE wishlistName = :name")
    suspend fun clearWishlistAssignment(name: String)

    // Reviews
    @Query("SELECT * FROM place_reviews WHERE placeId = :placeId ORDER BY createdAtMs DESC")
    fun observeReviewsForPlace(placeId: String): Flow<List<PlaceReviewEntity>>

    @Query("SELECT * FROM place_reviews ORDER BY createdAtMs DESC")
    fun observeAllReviews(): Flow<List<PlaceReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(entity: PlaceReviewEntity)

    @Query("DELETE FROM place_reviews WHERE id = :id")
    suspend fun deleteReview(id: Long)

    // Recently viewed locations
    @Query("SELECT * FROM recent_locations ORDER BY visitedAtMs DESC LIMIT 20")
    fun observeRecentLocations(): Flow<List<RecentLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentLocation(entity: RecentLocationEntity)

    @Query("DELETE FROM recent_locations")
    suspend fun clearRecentLocations()

    // Saved trips
    @Query("SELECT * FROM saved_trips ORDER BY createdAtMs DESC")
    fun observeSavedTrips(): Flow<List<SavedTripEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedTrip(entity: SavedTripEntity)

    @Query("DELETE FROM saved_trips WHERE id = :id")
    suspend fun deleteSavedTrip(id: String)
}
