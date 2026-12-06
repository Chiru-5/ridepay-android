package com.pm.ridepay.data.repository

import com.pm.ridepay.data.local.RideHistoryDao
import com.pm.ridepay.data.local.toEntity
import com.pm.ridepay.data.local.toModel
import com.pm.ridepay.data.model.AdjustRideRequest
import com.pm.ridepay.data.model.RideHistoryItem
import com.pm.ridepay.data.model.RideStatusResponse
import com.pm.ridepay.data.model.StartRideRequest
import com.pm.ridepay.data.remote.RidePayApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

class RideRepository(
    private val api: RidePayApi,
    private val historyDao: RideHistoryDao
) {

    // Home reads this. It is the saved copy, always available.
    fun observeHistory(): Flow<List<RideHistoryItem>> =
        historyDao.observeAll().map { rows -> rows.map { it.toModel() } }

    // Fetch from the backend and save. The screen updates through the Flow above.
    suspend fun refreshHistory(): Result<Unit> = safeApiCall {
        val fresh = api.getHistory()
        historyDao.upsertAll(fresh.map { it.toEntity() })
    }

    suspend fun startRide(request: StartRideRequest): Result<RideStatusResponse> =
        safeApiCall { api.startRide(request) }

    suspend fun getRideStatus(rideId: Long): Result<RideStatusResponse> =
        safeApiCall { api.getRideStatus(rideId) }

    suspend fun cancelRide(rideId: Long): Result<RideStatusResponse> =
        safeApiCall { api.cancelRide(rideId) }

    suspend fun assignPayment(rideId: Long, paymentId: Long): Result<RideStatusResponse> =
        safeApiCall { api.adjustRide(rideId, AdjustRideRequest(assignPaymentId = paymentId)) }

    // The backend answers 204 (no body) when there is no active ride
    suspend fun getActiveRide(): Result<RideStatusResponse?> = safeApiCall {
        val response = api.getActiveRide()
        when {
            response.code() == 204 -> null
            response.isSuccessful -> response.body()
            else -> throw HttpException(response)
        }
    }

    suspend fun adjustManually(rideId: Long, passengers: Int): Result<RideStatusResponse> =
        safeApiCall { api.adjustRide(rideId, AdjustRideRequest(manualAdjustment = passengers)) }
}