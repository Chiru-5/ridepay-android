package com.pm.ridepay.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ride_history")
data class RideHistoryEntity(
    @PrimaryKey val rideId: Long,
    val targetAmount: String,
    val collectedAmount: String,
    val status: String,
    val startedAt: String
)