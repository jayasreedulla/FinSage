package com.finsage.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.finsage.app.ui.screens.ai.AiAssistantScreen
import com.finsage.app.ui.screens.analytics.AnalyticsScreen
import com.finsage.app.ui.screens.auth.ForgotPasswordScreen
import com.finsage.app.ui.screens.auth.LoginScreen
import com.finsage.app.ui.screens.auth.SignupScreen
import com.finsage.app.ui.screens.budget.BudgetScreen
import com.finsage.app.ui.screens.dashboard.DashboardScreen
import com.finsage.app.ui.screens.expenses.ExpenseScreen
import com.finsage.app.ui.screens.onboarding.OnboardingScreen
import com.finsage.app.ui.screens.profile.ProfileScreen
import com.finsage.app.ui.screens.splash.SplashScreen
import com.finsage.app.viewmodel.AuthViewModel
import com.finsage.app.viewmodel.FinanceViewModel
import com.finsage.app.viewmodel.AiViewModel

@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    financeViewModel: FinanceViewModel,
    aiViewModel: AiViewModel
) {
    val currentUser by authViewModel.currentUser.collectAsState()

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigate = {
                    val startRoute = if (currentUser != null) {
                        Screen.Main.route
                    } else {
                        // We check onboarding inside SplashScreen/Onboarding screen logic
                        Screen.Onboarding.route
                    }
                    navController.navigate(startRoute) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToSignup = { navController.navigate(Screen.Signup.route) },
                onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) },
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Signup.route) {
            SignupScreen(
                viewModel = authViewModel,
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onSignupSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Signup.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Main.route) {
            MainScreenContainer(
                authViewModel = authViewModel,
                financeViewModel = financeViewModel,
                aiViewModel = aiViewModel,
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
    }
}

@Composable
fun MainScreenContainer(
    authViewModel: AuthViewModel,
    financeViewModel: FinanceViewModel,
    aiViewModel: AiViewModel,
    onLogout: () -> Unit
) {
    val bottomNavController = rememberNavController()
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                BottomTab.items.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != tab.route) {
                                bottomNavController.navigate(tab.route) {
                                    popUpTo(bottomNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(text = tab.title)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF6C63FF),
                            selectedTextColor = Color(0xFF6C63FF),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray,
                            indicatorColor = Color(0xFF6C63FF).copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = bottomNavController,
            startDestination = BottomTab.Dashboard.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(BottomTab.Dashboard.route) {
                DashboardScreen(
                    viewModel = financeViewModel,
                    authViewModel = authViewModel,
                    onNavigateToExpenses = { bottomNavController.navigate(BottomTab.Expenses.route) },
                    onNavigateToBudget = { bottomNavController.navigate(BottomTab.Budget.route) },
                    onNavigateToAi = { bottomNavController.navigate(BottomTab.AiAssistant.route) }
                )
            }
            composable(BottomTab.Expenses.route) {
                ExpenseScreen(viewModel = financeViewModel)
            }
            composable(BottomTab.Budget.route) {
                BudgetScreen(viewModel = financeViewModel)
            }
            composable(BottomTab.Analytics.route) {
                AnalyticsScreen(viewModel = financeViewModel)
            }
            composable(BottomTab.AiAssistant.route) {
                AiAssistantScreen(viewModel = aiViewModel)
            }
            composable(BottomTab.Profile.route) {
                ProfileScreen(
                    viewModel = authViewModel,
                    onLogout = onLogout
                )
            }
        }
    }
}
