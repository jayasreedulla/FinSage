package com.finsage.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object ForgotPassword : Screen("forgot_password")
    object Main : Screen("main")
}

sealed class BottomTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : BottomTab("dashboard", "Dashboard", Icons.Default.Wallet)
    object Expenses : BottomTab("expenses", "Expenses", Icons.Default.List)
    object Budget : BottomTab("budget", "Budget", Icons.Default.PieChart)
    object Analytics : BottomTab("analytics", "Analytics", Icons.Default.Analytics)
    object AiAssistant : BottomTab("ai_assistant", "AI Sage", Icons.Default.ChatBubble)
    object Profile : BottomTab("profile", "Profile", Icons.Default.Person)

    companion object {
        val items = listOf(Dashboard, Expenses, Budget, Analytics, AiAssistant, Profile)
    }
}
