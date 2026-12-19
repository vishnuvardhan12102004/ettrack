package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedPlaceEntity::class,
        WishlistEntity::class,
        PlaceReviewEntity::class,
        RecentLocationEntity::class,
        SavedTripEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExploreDatabase : RoomDatabase() {
    abstract fun exploreDao(): ExploreDao

    companion object {
        @Volatile
        private var INSTANCE: ExploreDatabase? = null

        fun getInstance(context: Context): ExploreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExploreDatabase::class.java,
                    "explorex_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
