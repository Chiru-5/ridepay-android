package com.pm.ridepay.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RideHistoryDao {

    @Query("SELECT * FROM ride_history ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<RideHistoryEntity>>

    @Upsert
    suspend fun upsertAll(rides: List<RideHistoryEntity>)

    @Query("DELETE FROM ride_history")
    suspend fun clear(): Int
}