package com.pm.ridepay.ui.home

import com.pm.ridepay.FakeRidePayApi
import com.pm.ridepay.FakeRideHistoryDao
import com.pm.ridepay.MainDispatcherRule
import com.pm.ridepay.data.local.toEntity
import com.pm.ridepay.data.model.PaymentDto
import com.pm.ridepay.data.model.RideHistoryItem
import com.pm.ridepay.data.model.RideStatus
import com.pm.ridepay.data.repository.PaymentRepository
import com.pm.ridepay.data.repository.RideRepository
import com.pm.ridepay.rideResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDateTime

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api = FakeRidePayApi()
    private val dao = FakeRideHistoryDao()

    private fun viewModel() = HomeViewModel(RideRepository(api, dao), PaymentRepository(api))

    private fun item(
        id: Long,
        collected: String,
        target: String,
        status: RideStatus,
        startedAt: LocalDateTime
    ) = RideHistoryItem(
        rideId = id,
        targetAmount = BigDecimal(target),
        collectedAmount = BigDecimal(collected),
        status = status,
        startedAt = startedAt.toString()
    )

    private fun payment(id: Long) = PaymentDto(
        id = id,
        amount = BigDecimal("20"),
        payerUpiId = null,
        receivedAt = LocalDateTime.now().toString()
    )

    @Test
    fun `only todays rides are shown and the total adds up their collected amounts`() {
        val now = LocalDateTime.now()
        api.historyResult = {
            listOf(
                item(1, "80", "80", RideStatus.COMPLETED, now),
                item(2, "0", "75", RideStatus.CANCELLED, now),
                item(3, "100", "100", RideStatus.COMPLETED, now.minusDays(1))
            )
        }
        val vm = viewModel()

        vm.load()

        val state = vm.uiState.value
        assertEquals(listOf(1L, 2L), state.todaysRides.map { it.rideId })
        assertEquals(0, BigDecimal("80").compareTo(state.totalCollected))
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun `a ride in progress is the banner not a list row but still counts toward the total`() {
        val now = LocalDateTime.now()
        api.historyResult = {
            listOf(
                item(5, "40", "80", RideStatus.ACTIVE, now),
                item(4, "80", "80", RideStatus.COMPLETED, now)
            )
        }
        api.activeRideResult = { rideResponse(5L) }
        val vm = viewModel()

        vm.load()

        val state = vm.uiState.value
        assertEquals(listOf(4L), state.todaysRides.map { it.rideId })
        assertEquals(5L, state.activeRide?.rideId)
        assertEquals(0, BigDecimal("120").compareTo(state.totalCollected))
    }

    @Test
    fun `the unassigned payments count comes from the backend`() {
        api.unmatchedResult = { listOf(payment(1), payment(2), payment(3)) }
        val vm = viewModel()

        vm.load()

        assertEquals(3, vm.uiState.value.unassignedCount)
    }

    @Test
    fun `a network failure with nothing saved becomes a readable error`() {
        api.historyResult = { throw IOException("no network") }
        val vm = viewModel()

        vm.load()

        val state = vm.uiState.value
        assertEquals("Cannot reach the server. Check your internet connection.", state.errorMessage)
        assertEquals(emptyList<RideHistoryItem>(), state.todaysRides)
        assertFalse(state.isLoading)
    }

    @Test
    fun `saved rides appear immediately before any network call`() {
        val now = LocalDateTime.now()
        runBlocking {
            dao.upsertAll(listOf(item(7, "80", "80", RideStatus.COMPLETED, now).toEntity()))
        }

        val vm = viewModel() // no load() yet

        assertEquals(listOf(7L), vm.uiState.value.todaysRides.map { it.rideId })
        assertEquals(0, BigDecimal("80").compareTo(vm.uiState.value.totalCollected))
    }

    @Test
    fun `saved rides stay visible when the network fails`() {
        val now = LocalDateTime.now()
        api.historyResult = { listOf(item(1, "80", "80", RideStatus.COMPLETED, now)) }
        val vm = viewModel()
        vm.load()

        api.historyResult = { throw IOException("offline") }
        vm.load()

        val state = vm.uiState.value
        assertEquals(listOf(1L), state.todaysRides.map { it.rideId })
        assertEquals("Cannot reach the server. Check your internet connection.", state.errorMessage)
    }
}