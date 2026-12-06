package com.pm.ridepay.ui.ride

import com.pm.ridepay.FakeRideHistoryDao
import com.pm.ridepay.FakeRidePayApi
import com.pm.ridepay.MainDispatcherRule
import com.pm.ridepay.data.repository.RideRepository
import com.pm.ridepay.rideResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.math.BigDecimal

class RideStatusViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api = FakeRidePayApi()

    private fun viewModel() = RideStatusViewModel(RideRepository(api, FakeRideHistoryDao()), 1L)

    private fun httpError(code: Int, json: String) = HttpException(
        Response.error<Any>(code, json.toResponseBody("application/json".toMediaType()))
    )

    @Test
    fun `refresh loads the ride`() {
        val vm = viewModel()

        vm.refresh()

        assertEquals(1L, vm.uiState.value.ride?.rideId)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `adding cash sends plus one and shows the updated ride`() {
        api.onAdjustRide = { id, _ -> rideResponse(id).copy(collectedAmount = BigDecimal("20")) }
        val vm = viewModel()
        vm.refresh()

        vm.adjustCash(1)

        assertEquals(1, api.adjustRideCalls.size)
        assertEquals(1L, api.adjustRideCalls[0].first)
        assertEquals(1, api.adjustRideCalls[0].second.manualAdjustment)
        assertNull(api.adjustRideCalls[0].second.assignPaymentId)
        assertEquals(0, BigDecimal("20").compareTo(vm.uiState.value.ride?.collectedAmount))
        assertFalse(vm.uiState.value.isAdjusting)
    }

    @Test
    fun `removing cash sends minus one`() {
        val vm = viewModel()
        vm.refresh()

        vm.adjustCash(-1)

        assertEquals(-1, api.adjustRideCalls[0].second.manualAdjustment)
    }

    @Test
    fun `a rejected adjustment shows the backend message and keeps the ride`() {
        api.onAdjustRide = { _, _ ->
            throw httpError(400, """{"status":400,"message":"Only an active ride can be adjusted"}""")
        }
        val vm = viewModel()
        vm.refresh()

        vm.adjustCash(1)

        assertEquals("Only an active ride can be adjusted", vm.uiState.value.actionMessage)
        assertEquals(0, BigDecimal.ZERO.compareTo(vm.uiState.value.ride?.collectedAmount))
        assertFalse(vm.uiState.value.isAdjusting)
    }
}