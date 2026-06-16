package com.finsage.app.data.repository

import android.content.Context
import com.finsage.app.data.model.Budget
import com.finsage.app.data.model.Expense
import com.finsage.app.data.model.Transaction
import com.finsage.app.data.model.TransactionType
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FinanceRepository(
    private val context: Context,
    private val authRepository: AuthRepository
) {
    private var db: FirebaseFirestore? = null
    
    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses

    private val _budgets = MutableStateFlow<List<Budget>>(emptyList())
    val budgets: StateFlow<List<Budget>> = _budgets

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions

    private var expensesListener: ListenerRegistration? = null
    private var budgetsListener: ListenerRegistration? = null
    private var transactionsListener: ListenerRegistration? = null

    private var isMockMode = false
    private val repositoryScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // In-memory mock stores for local mode
    private val mockExpenses = mutableListOf<Expense>()
    private val mockBudgets = mutableListOf<Budget>()
    private val mockTransactions = mutableListOf<Transaction>()

    init {
        try {
            db = FirebaseFirestore.getInstance()
            authRepository.currentUser.value?.let { user ->
                setupFirebaseListeners(user.uid)
            }
        } catch (e: Exception) {
            isMockMode = true
        }

        setupMockData()

        repositoryScope.launch {
            authRepository.currentUser.collect { user ->
                if (user != null) {
                    if (!isMockMode && db != null) {
                        setupFirebaseListeners(user.uid)
                    } else {
                        loadMockDataForUser(user.uid)
                    }
                } else {
                    clearData()
                }
            }
        }
    }

    private fun setupMockData() {
        val dummyUserId = "mock_uid"
        
        // Mock Budgets
        mockBudgets.addAll(listOf(
            Budget(id = "b1", userId = dummyUserId, category = "Food", limitAmount = 600.0, spentAmount = 145.50),
            Budget(id = "b2", userId = dummyUserId, category = "Rent", limitAmount = 1200.0, spentAmount = 1200.0),
            Budget(id = "b3", userId = dummyUserId, category = "Transport", limitAmount = 250.0, spentAmount = 65.00),
            Budget(id = "b4", userId = dummyUserId, category = "Utilities", limitAmount = 300.0, spentAmount = 115.80),
            Budget(id = "b5", userId = dummyUserId, category = "Entertainment", limitAmount = 200.0, spentAmount = 90.00),
            Budget(id = "b6", userId = dummyUserId, category = "Shopping", limitAmount = 300.0, spentAmount = 45.00)
        ))

        // Mock Expenses
        val now = System.currentTimeMillis()
        val oneDay = 24 * 60 * 60 * 1000L
        mockExpenses.addAll(listOf(
            Expense(id = "e1", userId = dummyUserId, amount = 12.50, category = "Food", description = "Starbucks Coffee", date = now - 2 * oneDay),
            Expense(id = "e2", userId = dummyUserId, amount = 1200.0, category = "Rent", description = "Apartment Rent", date = now - 10 * oneDay),
            Expense(id = "e3", userId = dummyUserId, amount = 45.00, category = "Transport", description = "Uber Ride", date = now - 1 * oneDay),
            Expense(id = "e4", userId = dummyUserId, amount = 115.80, category = "Utilities", description = "Electric Bill", date = now - 5 * oneDay),
            Expense(id = "e5", userId = dummyUserId, amount = 60.00, category = "Entertainment", description = "Concert Ticket", date = now - 3 * oneDay),
            Expense(id = "e6", userId = dummyUserId, amount = 20.00, category = "Transport", description = "Subway Pass", date = now - 4 * oneDay),
            Expense(id = "e7", userId = dummyUserId, amount = 30.00, category = "Entertainment", description = "Netflix Premium", date = now - 7 * oneDay),
            Expense(id = "e8", userId = dummyUserId, amount = 45.00, category = "Shopping", description = "New Hoodie", date = now - 6 * oneDay),
            Expense(id = "e9", userId = dummyUserId, amount = 133.00, category = "Food", description = "Supermarket Groceries", date = now)
        ))

        // Mock Transactions (Income)
        mockTransactions.addAll(listOf(
            Transaction(id = "t1", userId = dummyUserId, type = TransactionType.INCOME, amount = 4500.00, category = "Salary", description = "Monthly Job Salary", date = now - 12 * oneDay),
            Transaction(id = "t2", userId = dummyUserId, type = TransactionType.INCOME, amount = 600.00, category = "Freelance", description = "UI Design Consultation", date = now - 8 * oneDay)
        ))
        
        // Populate Transaction List from Expenses
        mockExpenses.forEach { exp ->
            mockTransactions.add(
                Transaction(
                    id = "t_exp_${exp.id}",
                    userId = exp.userId,
                    type = TransactionType.EXPENSE,
                    amount = exp.amount,
                    category = exp.category,
                    description = exp.description,
                    date = exp.date
                )
            )
        }
    }

    private fun loadMockDataForUser(userId: String) {
        val updatedExpenses = mockExpenses.map { it.copy(userId = userId) }
        val updatedBudgets = mockBudgets.map { it.copy(userId = userId) }
        val updatedTransactions = mockTransactions.map { it.copy(userId = userId) }
        
        _expenses.value = updatedExpenses.sortedByDescending { it.date }
        _budgets.value = updatedBudgets
        _transactions.value = updatedTransactions.sortedByDescending { it.date }
    }

    private fun clearData() {
        removeFirebaseListeners()
        _expenses.value = emptyList()
        _budgets.value = emptyList()
        _transactions.value = emptyList()
    }

    private fun removeFirebaseListeners() {
        expensesListener?.remove()
        budgetsListener?.remove()
        transactionsListener?.remove()
        expensesListener = null
        budgetsListener = null
        transactionsListener = null
    }

    private fun setupFirebaseListeners(userId: String) {
        if (db == null) return
        removeFirebaseListeners()

        expensesListener = db!!.collection("expenses")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    isMockMode = true
                    loadMockDataForUser(userId)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.toObjects(Expense::class.java)
                    _expenses.value = list.sortedByDescending { it.date }
                }
            }

        budgetsListener = db!!.collection("budgets")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = snapshot.toObjects(Budget::class.java)
                    _budgets.value = list
                }
            }

        transactionsListener = db!!.collection("transactions")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = snapshot.toObjects(Transaction::class.java)
                    _transactions.value = list.sortedByDescending { it.date }
                }
            }
    }

    suspend fun addExpense(amount: Double, category: String, description: String, date: Long) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        val id = UUID.randomUUID().toString()
        val expense = Expense(id = id, userId = user.uid, amount = amount, category = category, description = description, date = date)
        
        val transactionId = "t_exp_$id"
        val transaction = Transaction(
            id = transactionId,
            userId = user.uid,
            type = TransactionType.EXPENSE,
            amount = amount,
            category = category,
            description = description,
            date = date
        )

        updateBudgetSpentAmount(user.uid, category, amount)

        if (isMockMode || db == null) {
            mockExpenses.add(expense)
            mockTransactions.add(transaction)
            loadMockDataForUser(user.uid)
            return
        }

        try {
            val batch = db!!.batch()
            batch.set(db!!.collection("expenses").document(id), expense)
            batch.set(db!!.collection("transactions").document(transactionId), transaction)
            
            val budgetsSnapshot = db!!.collection("budgets")
                .whereEqualTo("userId", user.uid)
                .whereEqualTo("category", category)
                .get().await()
                
            for (doc in budgetsSnapshot.documents) {
                val budget = doc.toObject(Budget::class.java)
                if (budget != null) {
                    val newSpent = budget.spentAmount + amount
                    batch.update(doc.reference, "spentAmount", newSpent)
                }
            }
            
            batch.commit().await()
        } catch (e: Exception) {
            isMockMode = true
            mockExpenses.add(expense)
            mockTransactions.add(transaction)
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun editExpense(expenseId: String, amount: Double, category: String, description: String, date: Long) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        
        val oldExpense = _expenses.value.find { it.id == expenseId }
        val oldAmount = oldExpense?.amount ?: 0.0
        val oldCategory = oldExpense?.category ?: ""

        val updatedExpense = Expense(id = expenseId, userId = user.uid, amount = amount, category = category, description = description, date = date)
        val transactionId = "t_exp_$expenseId"
        val updatedTransaction = Transaction(
            id = transactionId,
            userId = user.uid,
            type = TransactionType.EXPENSE,
            amount = amount,
            category = category,
            description = description,
            date = date
        )

        updateBudgetSpentAmount(user.uid, oldCategory, -oldAmount)
        updateBudgetSpentAmount(user.uid, category, amount)

        if (isMockMode || db == null) {
            mockExpenses.removeAll { it.id == expenseId }
            mockExpenses.add(updatedExpense)
            
            mockTransactions.removeAll { it.id == transactionId }
            mockTransactions.add(updatedTransaction)
            
            loadMockDataForUser(user.uid)
            return
        }

        try {
            val batch = db!!.batch()
            batch.set(db!!.collection("expenses").document(expenseId), updatedExpense)
            batch.set(db!!.collection("transactions").document(transactionId), updatedTransaction)
            
            correctFirebaseBudgetSpent(user.uid, oldCategory, -oldAmount)
            correctFirebaseBudgetSpent(user.uid, category, amount)
            
            batch.commit().await()
        } catch (e: Exception) {
            isMockMode = true
            mockExpenses.removeAll { it.id == expenseId }
            mockExpenses.add(updatedExpense)
            mockTransactions.removeAll { it.id == transactionId }
            mockTransactions.add(updatedTransaction)
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun deleteExpense(expenseId: String) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        val oldExpense = _expenses.value.find { it.id == expenseId }
        val oldAmount = oldExpense?.amount ?: 0.0
        val oldCategory = oldExpense?.category ?: ""
        val transactionId = "t_exp_$expenseId"

        updateBudgetSpentAmount(user.uid, oldCategory, -oldAmount)

        if (isMockMode || db == null) {
            mockExpenses.removeAll { it.id == expenseId }
            mockTransactions.removeAll { it.id == transactionId }
            loadMockDataForUser(user.uid)
            return
        }

        try {
            val batch = db!!.batch()
            batch.delete(db!!.collection("expenses").document(expenseId))
            batch.delete(db!!.collection("transactions").document(transactionId))
            
            correctFirebaseBudgetSpent(user.uid, oldCategory, -oldAmount)
            
            batch.commit().await()
        } catch (e: Exception) {
            isMockMode = true
            mockExpenses.removeAll { it.id == expenseId }
            mockTransactions.removeAll { it.id == transactionId }
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun addIncome(amount: Double, category: String, description: String, date: Long) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        val transactionId = UUID.randomUUID().toString()
        val transaction = Transaction(
            id = transactionId,
            userId = user.uid,
            type = TransactionType.INCOME,
            amount = amount,
            category = category,
            description = description,
            date = date
        )

        if (isMockMode || db == null) {
            mockTransactions.add(transaction)
            loadMockDataForUser(user.uid)
            return
        }

        try {
            db!!.collection("transactions").document(transactionId).set(transaction).await()
        } catch (e: Exception) {
            isMockMode = true
            mockTransactions.add(transaction)
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun editIncome(transactionId: String, amount: Double, category: String, description: String, date: Long) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        val updatedTransaction = Transaction(
            id = transactionId,
            userId = user.uid,
            type = TransactionType.INCOME,
            amount = amount,
            category = category,
            description = description,
            date = date
        )

        if (isMockMode || db == null) {
            mockTransactions.removeAll { it.id == transactionId }
            mockTransactions.add(updatedTransaction)
            loadMockDataForUser(user.uid)
            return
        }

        try {
            db!!.collection("transactions").document(transactionId).set(updatedTransaction).await()
        } catch (e: Exception) {
            isMockMode = true
            mockTransactions.removeAll { it.id == transactionId }
            mockTransactions.add(updatedTransaction)
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun deleteTransaction(transactionId: String) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        
        if (transactionId.startsWith("t_exp_")) {
            val expenseId = transactionId.substringAfter("t_exp_")
            deleteExpense(expenseId)
            return
        }

        if (isMockMode || db == null) {
            mockTransactions.removeAll { it.id == transactionId }
            loadMockDataForUser(user.uid)
            return
        }

        try {
            db!!.collection("transactions").document(transactionId).delete().await()
        } catch (e: Exception) {
            isMockMode = true
            mockTransactions.removeAll { it.id == transactionId }
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun createOrUpdateBudget(category: String, limitAmount: Double) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        
        val existing = _budgets.value.find { it.category == category }
        val spent = _expenses.value.filter { it.category == category }.sumOf { it.amount }

        val budget = if (existing != null) {
            existing.copy(limitAmount = limitAmount, spentAmount = spent)
        } else {
            Budget(id = UUID.randomUUID().toString(), userId = user.uid, category = category, limitAmount = limitAmount, spentAmount = spent)
        }

        if (isMockMode || db == null) {
            mockBudgets.removeAll { it.category == category }
            mockBudgets.add(budget)
            loadMockDataForUser(user.uid)
            return
        }

        try {
            db!!.collection("budgets").document(budget.id).set(budget).await()
        } catch (e: Exception) {
            isMockMode = true
            mockBudgets.removeAll { it.category == category }
            mockBudgets.add(budget)
            loadMockDataForUser(user.uid)
        }
    }

    suspend fun deleteBudget(budgetId: String) {
        val user = authRepository.currentUser.value ?: throw Exception("User must be logged in")
        val budget = _budgets.value.find { it.id == budgetId }
        
        if (isMockMode || db == null) {
            mockBudgets.removeAll { it.id == budgetId }
            loadMockDataForUser(user.uid)
            return
        }

        try {
            db!!.collection("budgets").document(budgetId).delete().await()
        } catch (e: Exception) {
            isMockMode = true
            mockBudgets.removeAll { it.id == budgetId }
            loadMockDataForUser(user.uid)
        }
    }

    private fun updateBudgetSpentAmount(userId: String, category: String, delta: Double) {
        val index = mockBudgets.indexOfFirst { it.category == category }
        if (index != -1) {
            val budget = mockBudgets[index]
            mockBudgets[index] = budget.copy(spentAmount = (budget.spentAmount + delta).coerceAtLeast(0.0))
        }
    }

    private suspend fun correctFirebaseBudgetSpent(userId: String, category: String, delta: Double) {
        if (db == null) return
        try {
            val budgetsSnapshot = db!!.collection("budgets")
                .whereEqualTo("userId", userId)
                .whereEqualTo("category", category)
                .get().await()
                
            for (doc in budgetsSnapshot.documents) {
                val budget = doc.toObject(Budget::class.java)
                if (budget != null) {
                    val newSpent = (budget.spentAmount + delta).coerceAtLeast(0.0)
                    doc.reference.update("spentAmount", newSpent).await()
                }
            }
        } catch (e: Exception) {}
    }
}
