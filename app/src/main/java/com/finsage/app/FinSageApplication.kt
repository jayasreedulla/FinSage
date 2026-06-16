package com.finsage.app

import android.app.Application
import com.finsage.app.data.repository.AuthRepository
import com.finsage.app.data.repository.FinanceRepository
import com.google.firebase.FirebaseApp

class FinSageApplication : Application() {

    lateinit var authRepository: AuthRepository
        private set

    lateinit var financeRepository: FinanceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            // Silently fall back if Firebase credentials/app config fails
        }

        authRepository = AuthRepository(this)
        financeRepository = FinanceRepository(this, authRepository)
    }
}
