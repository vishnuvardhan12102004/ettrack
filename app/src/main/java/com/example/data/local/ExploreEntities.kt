package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryId: String,
    val subType: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val imageUrl: String? = null,
    val openingHours: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val fee: String? = null,
    val description: String? = null,
    val isFavorite: Boolean = true,
    val wishlistName: String? = null,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishlists")
data class WishlistEntity(
    @PrimaryKey val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "place_reviews")
data class PlaceReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val placeId: String,
    val placeName: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_locations")
data class RecentLocationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val displayName: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val visitedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_trips")
data class SavedTripEntity(
    @PrimaryKey val id: String,
    val destinationName: String,
    val days: Int,
    val groupType: String,
    val budgetTier: String,
    val totalDistanceKm: Double,
    val summaryLine: String,
    val planJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
