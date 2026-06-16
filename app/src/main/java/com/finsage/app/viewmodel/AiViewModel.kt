package com.finsage.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsage.app.data.model.TransactionType
import com.finsage.app.data.repository.FinanceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class MessageSender {
    USER, AI
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class AiViewModel(private val financeRepository: FinanceRepository) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping: StateFlow<Boolean> = _isTyping.asStateFlow()

    init {
        _messages.value = listOf(
            ChatMessage(
                sender = MessageSender.AI,
                text = "Hello! I'm Sage, your AI Financial Assistant. 🧠💸\nI can analyze your spending, give custom budget tips, or help you reach your savings goals. Select one of the quick suggestions below or type your question!"
            )
        )
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage(sender = MessageSender.USER, text = text)
        _messages.value = _messages.value + userMsg

        _isTyping.value = true
        viewModelScope.launch {
            delay(1200) // simulate thinking delay
            
            val response = generateResponse(text)
            val aiMsg = ChatMessage(sender = MessageSender.AI, text = response)
            _messages.value = _messages.value + aiMsg
            _isTyping.value = false
        }
    }

    private fun generateResponse(input: String): String {
        val lower = input.lowercase()
        val expensesList = financeRepository.expenses.value
        val budgetsList = financeRepository.budgets.value
        val transactionsList = financeRepository.transactions.value

        val totalExpense = expensesList.sumOf { it.amount }
        val totalIncome = transactionsList.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        
        when {
            lower.contains("analyze") || lower.contains("spending") || lower.contains("expense") -> {
                if (expensesList.isEmpty()) {
                    return "I don't see any recorded expenses yet. Once you add some expenses, I can analyze your spending patterns!"
                }
                
                val categoryMap = expensesList.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
                val highestCategory = categoryMap.maxByOrNull { it.value }
                
                val builder = StringBuilder()
                builder.append("Here is your spending analysis: 📊\n\n")
                builder.append("• **Total Expenses**: $${String.format("%.2f", totalExpense)}\n")
                
                if (highestCategory != null) {
                    val pct = (highestCategory.value / totalExpense) * 100
                    builder.append("• **Highest Category**: ${highestCategory.key} ($${String.format("%.2f", highestCategory.value)}), which is **${String.format("%.1f", pct)}%** of your total spending.\n")
                }
                
                val exceeded = budgetsList.filter { it.spentAmount > it.limitAmount }
                if (exceeded.isNotEmpty()) {
                    builder.append("\n⚠️ **Budget Warnings**:\n")
                    exceeded.forEach { b ->
                        val over = b.spentAmount - b.limitAmount
                        builder.append("- You exceeded your **${b.category}** budget by **$${String.format("%.2f", over)}**!\n")
                    }
                } else {
                    builder.append("\n✅ Excellent! All your active categories are currently within their budget limits.")
                }

                return builder.toString()
            }
            
            lower.contains("saving") || lower.contains("tip") || lower.contains("invest") -> {
                val savings = totalIncome - totalExpense
                val savingsRate = if (totalIncome > 0) (savings / totalIncome) * 100 else 0.0
                
                val builder = StringBuilder()
                builder.append("Here are some custom savings tips for you: 💡\n\n")
                builder.append("• **Current Savings Rate**: ${String.format("%.1f", savingsRate)}% ")
                
                when {
                    savingsRate <= 0 -> {
                        builder.append("(Negative cashflow)\n\n⚠️ **Action Required**: Your expenses exceed or match your income. Let's fix this:\n")
                        builder.append("1. Audit fixed bills (subscriptions, memberships) and cancel at least one today.\n")
                        builder.append("2. Set a strict budget for discretionary spending like Shopping and Dining Out.\n")
                        builder.append("3. Try the '24-Hour Rule': wait 24 hours before making any non-essential purchase.")
                    }
                    savingsRate < 15 -> {
                        builder.append("(Below recommended 20%)\n\n📈 **Opportunity**: You have some savings, but let's optimize:\n")
                        builder.append("1. Automate your savings: transfer 10% of your income to a separate account immediately on payday.\n")
                        builder.append("2. Track micro-transactions: small coffees or snacks add up fast. Try to pack lunches 3 days a week.")
                    }
                    else -> {
                        builder.append("(Excellent! 🌟)\n\n💰 **Wealth Building**:\n")
                        builder.append("1. Since your savings rate is healthy, make sure you have 3-6 months of expenses in a High-Yield Savings Account (HYSA).\n")
                        builder.append("2. Consider index fund investing or retirement contributions to let compound interest work for you.")
                    }
                }
                return builder.toString()
            }
            
            lower.contains("budget") || lower.contains("suggest") || lower.contains("limit") -> {
                if (budgetsList.isEmpty()) {
                    return "It looks like you haven't created any budgets yet! Creating category budgets (like Food or Entertainment) is the best way to curb impulsive spending. Go to the Budget tab to get started!"
                }
                
                val totalBudgeted = budgetsList.sumOf { it.limitAmount }
                val builder = StringBuilder()
                builder.append("Budget Optimization suggestions: 🎯\n\n")
                builder.append("• **Total Budgeted monthly**: $${String.format("%.2f", totalBudgeted)}\n")
                
                if (totalIncome > 0 && totalBudgeted > totalIncome) {
                    builder.append("⚠️ **Critical**: Your category budgets ($${String.format("%.2f", totalBudgeted)}) exceed your income ($${String.format("%.2f", totalIncome)}). This is a deficit plan! Try lowering your limits.\n\n")
                } else if (totalIncome > 0) {
                    val remainingUnallocated = totalIncome - totalBudgeted
                    builder.append("• **Unallocated Income**: $${String.format("%.2f", remainingUnallocated)} (perfect to put towards savings/investments).\n\n")
                }

                builder.append("💡 **Sage Tips**:\n")
                budgetsList.forEach { b ->
                    val usage = (b.spentAmount / b.limitAmount) * 100
                    if (usage >= 80 && usage <= 100) {
                        builder.append("- Your **${b.category}** budget is at **${String.format("%.1f", usage)}%**. Slow down spending in this category for the rest of the month.\n")
                    }
                }
                
                if (budgetsList.none { (it.spentAmount / it.limitAmount) * 100 >= 80 }) {
                    builder.append("- All your budgets look very healthy! Keep tracking items carefully.")
                }
                
                return builder.toString()
            }
            
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") -> {
                return "Hey there! How can I help you manage your finances today? You can ask me to 'Analyze my spending', 'Give me savings tips', or 'Suggest budget rules'!"
            }
            
            else -> {
                return "I understand! To help you best, you can use one of these commands:\n" +
                       "• **'Analyze spending'** - To get category breakdowns and warnings.\n" +
                       "• **'Savings tips'** - To get tips based on your income-expense ratio.\n" +
                       "• **'Budget suggestions'** - To optimize category limits.\n\n" +
                       "Or let me know if you have a specific question about these!"
            }
        }
    }
}
