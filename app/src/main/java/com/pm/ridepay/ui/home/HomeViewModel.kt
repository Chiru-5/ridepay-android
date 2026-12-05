package com.pm.ridepay.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pm.ridepay.data.model.RideHistoryItem
import com.pm.ridepay.data.model.RideStatus
import com.pm.ridepay.data.model.RideStatusResponse
import com.pm.ridepay.data.repository.PaymentRepository
import com.pm.ridepay.data.repository.RideRepository
import com.pm.ridepay.util.isToday
import com.pm.ridepay.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class HomeUiState(
    val isLoading: Boolean = true,
    val todaysRides: List<RideHistoryItem> = emptyList(),
    val totalCollected: BigDecimal = BigDecimal.ZERO,
    val activeRide: RideStatusResponse? = null,
    val unassignedCount: Int = 0,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val rideRepository: RideRepository,
    private val paymentRepository: PaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        // The saved rides feed the screen. Whenever they change, so does Home.
        viewModelScope.launch {
            rideRepository.observeHistory().collect { rides ->
                val todays = rides.filter { ride -> isToday(ride.startedAt) }
                _uiState.update {
                    it.copy(
                        todaysRides = todays.filter { ride -> ride.status != RideStatus.ACTIVE },
                        totalCollected = todays.fold(BigDecimal.ZERO) { sum, ride ->
                            sum + ride.collectedAmount
                        }
                    )
                }
            }
        }
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val history = rideRepository.refreshHistory()
            val active = rideRepository.getActiveRide()
            val unmatched = paymentRepository.getUnmatched()

            val failure = history.exceptionOrNull()
                ?: active.exceptionOrNull()
                ?: unmatched.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    // On a failed call, keep what we last knew
                    activeRide = if (active.isSuccess) active.getOrNull() else it.activeRide,
                    unassignedCount = if (unmatched.isSuccess) {
                        unmatched.getOrDefault(emptyList()).size
                    } else {
                        it.unassignedCount
                    },
                    errorMessage = failure?.toUserMessage()
                )
            }
        }
    }
}

class HomeViewModelFactory(
    private val rideRepository: RideRepository,
    private val paymentRepository: PaymentRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        HomeViewModel(rideRepository, paymentRepository) as T
}