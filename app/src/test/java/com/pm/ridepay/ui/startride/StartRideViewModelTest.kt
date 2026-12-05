package com.pm.ridepay.ui.startride

import com.pm.ridepay.FakeRideHistoryDao
import retrofit2.HttpException
import com.pm.ridepay.FakeRidePayApi
import com.pm.ridepay.MainDispatcherRule
import com.pm.ridepay.data.repository.RideRepository
import com.pm.ridepay.rideResponse
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

class StartRideViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api= FakeRidePayApi()
    private val rideRepository = RideRepository(api, FakeRideHistoryDao())

    private fun viewModel(assignPaymentId: Long?=null)=StartRideViewModel(rideRepository, assignPaymentId)

    private fun StartRideViewModel.fill(fare: String, passengers: String){
        onFareChange(fare)
        onPassengersChange(passengers)
    }

    private fun assertMoney(expected: String, actual: BigDecimal?){
        assertEquals(0, BigDecimal(expected).compareTo(requireNotNull(actual)))
    }

    private fun httpError(code: Int, json: String) = HttpException(
        Response.error<Any>(code, json.toResponseBody("application/json".toMediaType()))
    )


    @Test
    fun `total is fare time passengers and update as the driver types`(){
        val vm=viewModel()
        assertNull(vm.uiState.value.total)

        vm.onFareChange("20")
        assertNull(vm.uiState.value.total)

        vm.onPassengersChange("4")
        assertMoney("80", vm.uiState.value.total)

        vm.onFareChange("22.50")
        assertMoney("90", vm.uiState.value.total)
    }

    @Test
    fun `fare input keeps digits and at most two decimals`() {
        val vm = viewModel()

        vm.onFareChange("20.555")
        assertEquals("20.55", vm.uiState.value.fareText)

        vm.onFareChange("a2b0")
        assertEquals("20", vm.uiState.value.fareText)

        vm.onFareChange("123456789")
        assertEquals("12345", vm.uiState.value.fareText)
    }


    @Test
    fun `passenger input keeps only two digits`() {
        val vm = viewModel()

        vm.onPassengersChange("1a2b3")

        assertEquals("12", vm.uiState.value.passengersText)
    }


    @Test
    fun `starting with an empty form shows errors and calls nothing`() {
        val vm = viewModel()

        vm.start()

        val state = vm.uiState.value
        assertEquals("Enter a fare of 1 or more", state.fareError)
        assertEquals("Enter 1 to 20 passengers", state.passengersError)
        assertTrue(api.startRideRequests.isEmpty())
        assertFalse(state.isSubmitting)
    }

    @Test
    fun `a fare below one is rejected`() {
        val vm = viewModel()
        vm.fill("0.5", "4")

        vm.start()

        assertEquals("Enter a fare of 1 or more", vm.uiState.value.fareError)
        assertTrue(api.startRideRequests.isEmpty())
    }


    @Test
    fun `passenger counts of zero and above twenty are rejected`() {
        val vm = viewModel()
        vm.fill("20", "0")
        vm.start()
        assertEquals("Enter 1 to 20 passengers", vm.uiState.value.passengersError)

        vm.onPassengersChange("21")
        vm.start()
        assertEquals("Enter 1 to 20 passengers", vm.uiState.value.passengersError)
        assertTrue(api.startRideRequests.isEmpty())
    }



    @Test
    fun `a valid ride is sent to the backend and its id is exposed`() {
        api.onStartRide = { rideResponse(99L) }
        val vm = viewModel()
        vm.fill("20", "4")

        vm.start()

        assertEquals(99L, vm.uiState.value.startedRideId)
        assertFalse(vm.uiState.value.isSubmitting)
        assertEquals(1, api.startRideRequests.size)
        assertMoney("20", api.startRideRequests[0].farePerPerson)
        assertEquals(4, api.startRideRequests[0].passengerCount)
        assertTrue(api.adjustRideCalls.isEmpty())
    }


    @Test
    fun `when started from an unassigned payment, that payment is attached to the new ride`() {
        api.onStartRide = { rideResponse(99L) }
        val vm = viewModel(assignPaymentId = 7L)
        vm.fill("20", "4")

        vm.start()

        assertEquals(1, api.adjustRideCalls.size)
        assertEquals(99L, api.adjustRideCalls[0].first)
        assertEquals(7L, api.adjustRideCalls[0].second.assignPaymentId)
        assertNull(api.adjustRideCalls[0].second.manualAdjustment)
        assertEquals(99L, vm.uiState.value.startedRideId)
    }


    @Test
    fun `a backend error is shown to the driver and no ride is started`() {
        api.onStartRide = {
            throw httpError(400, """{"status":400,"message":"A ride is already active"}""")
        }
        val vm = viewModel()
        vm.fill("20", "4")

        vm.start()

        val state = vm.uiState.value
        assertEquals("A ride is already active", state.errorMessage)
        assertNull(state.startedRideId)
        assertFalse(state.isSubmitting)
    }
}