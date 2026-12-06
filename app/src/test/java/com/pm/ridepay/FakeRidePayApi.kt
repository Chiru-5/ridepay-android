package com.pm.ridepay

import com.pm.ridepay.data.model.AdjustRideRequest
import com.pm.ridepay.data.model.AuthResponse
import com.pm.ridepay.data.model.DeviceTokenRequest
import com.pm.ridepay.data.model.DriverProfileResponse
import com.pm.ridepay.data.model.DriverStatusResponse
import com.pm.ridepay.data.model.FirebaseLoginRequest
import com.pm.ridepay.data.model.OnboardRequest
import com.pm.ridepay.data.model.PaymentDto
import com.pm.ridepay.data.model.RideHistoryItem
import com.pm.ridepay.data.model.RideStatus
import com.pm.ridepay.data.model.RideStatusResponse
import com.pm.ridepay.data.model.StartRideRequest
import com.pm.ridepay.data.remote.RidePayApi
import okhttp3.ResponseBody
import retrofit2.Response
import java.math.BigDecimal


// Fake implementation of RidePayApi used in unit tests instead of making real network calls
class FakeRidePayApi : RidePayApi {


    var onStartRide: (StartRideRequest) -> RideStatusResponse = { rideResponse(1L) }
    var onAdjustRide: (Long, AdjustRideRequest) -> RideStatusResponse = { id, _ -> rideResponse(id) }
    var historyResult: () -> List<RideHistoryItem> = { emptyList() }
    var activeRideResult: () -> RideStatusResponse? = { null }
    var unmatchedResult: () -> List<PaymentDto> = { emptyList() }

    // Lists that record incoming request objects so tests can assert what the app sent to the API.
    val startRideRequests = mutableListOf<StartRideRequest>()
    val adjustRideCalls = mutableListOf<Pair<Long, AdjustRideRequest>>()

    override suspend fun startRide(request: StartRideRequest): RideStatusResponse {
        startRideRequests += request
        return onStartRide(request)
    }

    override suspend fun adjustRide(rideId: Long, request: AdjustRideRequest): RideStatusResponse {
        adjustRideCalls += rideId to request
        return onAdjustRide(rideId, request)
    }

    override suspend fun getHistory(): List<RideHistoryItem> = historyResult()

    override suspend fun getActiveRide(): Response<RideStatusResponse> =
        Response.success(activeRideResult())

    override suspend fun getUnmatchedPayments(): List<PaymentDto> = unmatchedResult()


    var onGetRideStatus: (Long) -> RideStatusResponse = { id -> rideResponse(id) }

    override suspend fun getRideStatus(rideId: Long): RideStatusResponse = onGetRideStatus(rideId)

    // Endpoints not currently being tested throw TODO() if unexpectedly called.
    override suspend fun firebaseLogin(request: FirebaseLoginRequest): AuthResponse = TODO()
    override suspend fun onboard(request: OnboardRequest): DriverStatusResponse = TODO()
    override suspend fun getDriverStatus(): DriverStatusResponse = TODO()
    override suspend fun cancelRide(rideId: Long): RideStatusResponse = TODO()
    override suspend fun ignorePayment(paymentId: Long): PaymentDto = TODO()
    override suspend fun getProfile(): DriverProfileResponse = TODO()
    override suspend fun registerDeviceToken(request: DeviceTokenRequest) { TODO() }
    override suspend fun downloadFile(url: String): ResponseBody = TODO()
}

//  Helper function that generates default mock RideStatusResponse objects for testing.
fun rideResponse(id: Long, status: RideStatus = RideStatus.ACTIVE) = RideStatusResponse(
    rideId = id,
    targetAmount = BigDecimal("80"),
    collectedAmount = BigDecimal.ZERO,
    estimatedPaid = 0,
    passengerCount = 4,
    status = status,
    payments = emptyList()
)