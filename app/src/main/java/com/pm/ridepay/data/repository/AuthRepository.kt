package com.pm.ridepay.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.pm.ridepay.data.local.RideHistoryDao
import com.pm.ridepay.data.local.TokenStore
import com.pm.ridepay.data.model.AuthResponse
import com.pm.ridepay.data.model.FirebaseLoginRequest
import com.pm.ridepay.data.remote.RidePayApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AuthRepository(
    private val api: RidePayApi,
    private val tokenStore: TokenStore,
    private val rideHistoryDao: RideHistoryDao
) {
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun loginWithFirebaseToken(firebaseIdToken: String): Result<AuthResponse> =
        safeApiCall { api.firebaseLogin(FirebaseLoginRequest(firebaseIdToken)) }
            .onSuccess { response -> tokenStore.saveToken(response.token) }

    fun isLoggedIn(): Boolean = tokenStore.getToken() != null

    fun logout() {
        tokenStore.clear()
        FirebaseAuth.getInstance().signOut()
        FirebaseMessaging.getInstance().deleteToken()
        // The saved rides belong to the driver who just logged out
        cleanupScope.launch { rideHistoryDao.clear() }
    }
}