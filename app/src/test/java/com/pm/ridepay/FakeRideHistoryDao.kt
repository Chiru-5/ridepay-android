package com.pm.ridepay

import com.pm.ridepay.data.local.RideHistoryDao
import com.pm.ridepay.data.local.RideHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeRideHistoryDao : RideHistoryDao {

    private val rows = MutableStateFlow<List<RideHistoryEntity>>(emptyList())

    override fun observeAll(): Flow<List<RideHistoryEntity>> =
        rows.map { list -> list.sortedByDescending { it.startedAt } }

    override suspend fun upsertAll(rides: List<RideHistoryEntity>) {
        val byId = rows.value.associateBy { it.rideId }.toMutableMap()
        rides.forEach { byId[it.rideId] = it }
        rows.value = byId.values.toList()
    }

    override suspend fun clear():Int {
        val count = rows.value.size
        rows.value = emptyList()
        return count
    }
}