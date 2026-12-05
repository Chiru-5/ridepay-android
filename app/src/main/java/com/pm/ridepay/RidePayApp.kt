package com.pm.ridepay

import android.app.Application
import androidx.room.Room
import com.pm.ridepay.data.local.AppDatabase
import com.pm.ridepay.data.local.ImageSaver
import com.pm.ridepay.data.local.SessionEvents
import com.pm.ridepay.data.local.TokenStore
import com.pm.ridepay.data.remote.ApiClient
import com.pm.ridepay.data.remote.RidePayApi
import com.pm.ridepay.data.repository.AuthRepository
import com.pm.ridepay.data.repository.DriverRepository
import com.pm.ridepay.data.repository.PaymentRepository
import com.pm.ridepay.data.repository.RideRepository
import com.pm.ridepay.push.NotificationChannels
import com.pm.ridepay.push.PushRegistrar

class RidePayApp : Application() {

    lateinit var tokenStore: TokenStore
        private set
    lateinit var sessionEvents: SessionEvents
        private set
    lateinit var api: RidePayApi
        private set
    lateinit var database: AppDatabase
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var driverRepository: DriverRepository
        private set
    lateinit var rideRepository: RideRepository
        private set
    lateinit var paymentRepository: PaymentRepository
        private set
    lateinit var imageSaver: ImageSaver
        private set
    lateinit var pushRegistrar: PushRegistrar
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = TokenStore(this)
        sessionEvents = SessionEvents()
        api = ApiClient.create(tokenStore, sessionEvents)
        database = Room.databaseBuilder(this, AppDatabase::class.java, "ridepay.db").build()
        authRepository = AuthRepository(api, tokenStore, database.rideHistoryDao())
        driverRepository = DriverRepository(api)
        rideRepository = RideRepository(api, database.rideHistoryDao())
        paymentRepository = PaymentRepository(api)
        imageSaver = ImageSaver(this)
        NotificationChannels.create(this)
        pushRegistrar = PushRegistrar(driverRepository, tokenStore)
    }
}