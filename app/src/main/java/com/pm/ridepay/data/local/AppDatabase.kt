package com.pm.ridepay.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [RideHistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun rideHistoryDao(): RideHistoryDao
}