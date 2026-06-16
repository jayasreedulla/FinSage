package com.finsage.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.finsage.app.data.repository.AuthRepository
import com.finsage.app.data.repository.FinanceRepository

class ViewModelFactory(
    private val authRepository: AuthRepository,
    private val financeRepository: FinanceRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(FinanceViewModel::class.java) -> {
                FinanceViewModel(financeRepository) as T
            }
            modelClass.isAssignableFrom(AiViewModel::class.java) -> {
                AiViewModel(financeRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
