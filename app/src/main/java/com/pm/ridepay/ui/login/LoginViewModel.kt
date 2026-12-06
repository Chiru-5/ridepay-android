package com.pm.ridepay.ui.login

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.pm.ridepay.data.repository.AuthRepository
import com.pm.ridepay.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class LoginStep { PHONE, OTP }

data class LoginUiState(
    val step: LoginStep = LoginStep.PHONE,
    val phone: String = "",
    val otp: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loggedIn: Boolean = false,
    val resendSecondsLeft: Int = 0
)

//Regex validating 10-digit Indian mobile number starting from 6-0
private val PHONE_REGEX = Regex("^[6-9]\\d{9}$")

// Duration in seconds before the driver can tap "Resend OTP"
private const val RESEND_SECONDS = 30

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var verificationId: String? = null

    // Firebase token is required to force resend and SMS OTP
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var countdownJob: Job? = null


    fun onPhoneChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(10)
        _uiState.update { it.copy(phone = digits, errorMessage = null) }
    }

    // Sanitizes and formats OTP input --> (Keeps only digits, max 6 characters)
    fun onOtpChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otp = digits, errorMessage = null) }
    }


    // Triggers the initial OTP request
    fun sendOtp(activity: Activity) = startVerification(activity, isResend = false)

    // Triggers OTP resend request if the cooldown timer has expired
    fun resendOtp(activity: Activity) {
        if (_uiState.value.resendSecondsLeft > 0) return
        startVerification(activity, isResend = true)
    }

    // Sends or resends phone verification request via Firebase Phone Auth
    private fun startVerification(activity: Activity, isResend: Boolean) {
        if (_uiState.value.isLoading) return
        val phone = _uiState.value.phone
        if (!PHONE_REGEX.matches(phone)) {
            fail("Enter a valid 10-digit mobile number")
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(credential)
            }

            // called when firebase phone verification fails
            override fun onVerificationFailed(e: FirebaseException) {
                fail(e.toUserMessage())
            }

            // called when firebase successfully dispatches the SMS code
            override fun onCodeSent(
                id: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                verificationId = id
                resendToken = token
                _uiState.update {
                    it.copy(isLoading = false, step = LoginStep.OTP, otp = "")
                }
                startCountdown()
            }
        }

        val builder = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber("+91$phone")
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        val token = resendToken
        if (isResend && token != null) {
            builder.setForceResendingToken(token)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    // verifies the 6-digit  OTP code that user entered
    fun verifyOtp() {
        if (_uiState.value.isLoading) return
        val id = verificationId ?: return
        val code = _uiState.value.otp
        if (code.length != 6) {
            fail("Enter the 6-digit code")
            return
        }
        signInWithCredential(PhoneAuthProvider.getCredential(id, code))
    }

    // resets OTP input and returns to the phone number input screen
    fun backToPhone() {
        stopCountdown()
        verificationId = null
        resendToken = null
        _uiState.update {
            it.copy(step = LoginStep.PHONE, otp = "", errorMessage = null, resendSecondsLeft = 0)
        }
    }

    // resets the entire login state
    fun reset() {
        stopCountdown()
        verificationId = null
        resendToken = null
        _uiState.value = LoginUiState()
    }

    // It will start a coroutine timer counting down from 30 seconds
    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (seconds in RESEND_SECONDS downTo 1) {
                _uiState.update { it.copy(resendSecondsLeft = seconds) }
                delay(1_000)
            }
            _uiState.update { it.copy(resendSecondsLeft = 0) }
        }
    }

    // It will cancels the active countdown timer
    private fun stopCountdown() {
        countdownJob?.cancel()
        countdownJob = null
    }

    // signs into firebase auth using the phone credential
    private fun signInWithCredential(credential: PhoneAuthCredential) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        firebaseAuth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    fail("Login failed. Please try again.")
                    return@addOnSuccessListener
                }

                // It fetches the firebase ID token to send to the backend server
                user.getIdToken(false)
                    .addOnSuccessListener { tokenResult ->
                        val idToken = tokenResult.token
                        if (idToken == null) {
                            fail("Login failed. Please try again.")
                        } else {
                            loginToBackend(idToken)
                        }
                    }
                    .addOnFailureListener { error -> fail(error.toUserMessage()) }
            }
            .addOnFailureListener { error -> fail(error.toUserMessage()) }
    }

    // Authenticates the firebase ID toke with the RidePay backend server
    private fun loginToBackend(idToken: String) {
        viewModelScope.launch {
            authRepository.loginWithFirebaseToken(idToken)
                .onSuccess {
                    _uiState.update { state -> state.copy(isLoading = false, loggedIn = true) }
                }
                .onFailure { error -> fail(error.toUserMessage()) }
        }
    }

    private fun fail(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }
}

class LoginViewModelFactory(
    private val authRepository: AuthRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        LoginViewModel(authRepository) as T
}