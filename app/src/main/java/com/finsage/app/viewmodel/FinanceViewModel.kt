package com.finsage.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsage.app.data.model.Budget
import com.finsage.app.data.model.Expense
import com.finsage.app.data.model.Transaction
import com.finsage.app.data.model.TransactionType
import com.finsage.app.data.repository.FinanceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class FinanceViewModel(private val financeRepository: FinanceRepository) : ViewModel() {

    val expenses = financeRepository.expenses
    val budgets = financeRepository.budgets
    val transactions = financeRepository.transactions

    // Derived States: Total Balance
    val totalBalance: StateFlow<Double> = transactions.map { transList ->
        transList.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Derived States: Monthly Income
    val monthlyIncome: StateFlow<Double> = transactions.map { transList ->
        val currentMonthAndYear = getCurrentMonthAndYear()
        transList.filter { 
            it.type == TransactionType.INCOME && isSameMonthAndYear(it.date, currentMonthAndYear)
        }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Derived States: Monthly Expenses
    val monthlyExpenses: StateFlow<Double> = transactions.map { transList ->
        val currentMonthAndYear = getCurrentMonthAndYear()
        transList.filter { 
            it.type == TransactionType.EXPENSE && isSameMonthAndYear(it.date, currentMonthAndYear)
        }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Derived States: Recent Transactions (Top 5)
    val recentTransactions: StateFlow<List<Transaction>> = transactions.map { transList ->
        transList.sortedByDescending { it.date }.take(5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category lists for dropdown menus
    val expenseCategories = listOf("Food", "Rent", "Transport", "Utilities", "Entertainment", "Shopping", "Health", "Education", "Other")
    val incomeCategories = listOf("Salary", "Freelance", "Investments", "Gifts", "Other")

    fun addExpense(amount: Double, category: String, description: String, date: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (amount <= 0) {
            onError("Amount must be greater than zero")
            return
        }
        if (category.isBlank()) {
            onError("Please select a category")
            return
        }
        viewModelScope.launch {
            try {
                financeRepository.addExpense(amount, category, description, date)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to add expense")
            }
        }
    }

    fun editExpense(id: String, amount: Double, category: String, description: String, date: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (amount <= 0) {
            onError("Amount must be greater than zero")
            return
        }
        if (category.isBlank()) {
            onError("Please select a category")
            return
        }
        viewModelScope.launch {
            try {
                financeRepository.editExpense(id, amount, category, description, date)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to edit expense")
            }
        }
    }

    fun deleteExpense(id: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                financeRepository.deleteExpense(id)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to delete expense")
            }
        }
    }

    fun addIncome(amount: Double, category: String, description: String, date: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (amount <= 0) {
            onError("Amount must be greater than zero")
            return
        }
        if (category.isBlank()) {
            onError("Please select a category")
            return
        }
        viewModelScope.launch {
            try {
                financeRepository.addIncome(amount, category, description, date)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to add income")
            }
        }
    }

    fun editIncome(id: String, amount: Double, category: String, description: String, date: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (amount <= 0) {
            onError("Amount must be greater than zero")
            return
        }
        if (category.isBlank()) {
            onError("Please select a category")
            return
        }
        viewModelScope.launch {
            try {
                financeRepository.editIncome(id, amount, category, description, date)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to edit income")
            }
        }
    }

    fun deleteTransaction(id: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                financeRepository.deleteTransaction(id)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to delete transaction")
            }
        }
    }

    fun createOrUpdateBudget(category: String, limitAmount: Double, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (limitAmount <= 0) {
            onError("Limit must be greater than zero")
            return
        }
        if (category.isBlank()) {
            onError("Please select a category")
            return
        }
        viewModelScope.launch {
            try {
                financeRepository.createOrUpdateBudget(category, limitAmount)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to save budget")
            }
        }
    }

    fun deleteBudget(id: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                financeRepository.deleteBudget(id)
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to delete budget")
            }
        }
    }

    private fun getCurrentMonthAndYear(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return Pair(cal.get(Calendar.MONTH), cal.get(Calendar.YEAR))
    }

    private fun isSameMonthAndYear(timestamp: Long, monthYear: Pair<Int, Int>): Boolean {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        return cal.get(Calendar.MONTH) == monthYear.first && cal.get(Calendar.YEAR) == monthYear.second
    }
}
