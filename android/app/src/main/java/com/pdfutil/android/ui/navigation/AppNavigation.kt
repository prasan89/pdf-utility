package com.pdfutil.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pdfutil.android.ui.screens.account.AccountScreen
import com.pdfutil.android.ui.screens.auth.LoginScreen
import com.pdfutil.android.ui.screens.auth.RegisterScreen
import com.pdfutil.android.ui.screens.dashboard.DashboardScreen
import com.pdfutil.android.ui.screens.history.HistoryScreen
import com.pdfutil.android.ui.screens.tools.ToolDetailScreen
import com.pdfutil.android.ui.screens.tools.ToolsScreen

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object Tools : Screen("tools")
    object ToolDetail : Screen("tools/{operation}") {
        fun createRoute(operation: String) = "tools/$operation"
    }
    object History : Screen("history")
    object Account : Screen("account")
}

@Composable
fun AppNavigation(startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToTools = { navController.navigate(Screen.Tools.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                onNavigateToTool = { op -> navController.navigate(Screen.ToolDetail.createRoute(op)) }
            )
        }

        composable(Screen.Tools.route) {
            ToolsScreen(
                onNavigateToDashboard = { navController.popBackStack() },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                onNavigateToTool = { op -> navController.navigate(Screen.ToolDetail.createRoute(op)) }
            )
        }

        composable(
            route = Screen.ToolDetail.route,
            arguments = listOf(navArgument("operation") { type = NavType.StringType })
        ) { backStackEntry ->
            val operation = backStackEntry.arguments?.getString("operation") ?: return@composable
            ToolDetailScreen(
                operation = operation,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.History.route) {
            HistoryScreen(
                onNavigateToDashboard = { navController.popBackStack() },
                onNavigateToTools = { navController.navigate(Screen.Tools.route) },
                onNavigateToAccount = { navController.navigate(Screen.Account.route) }
            )
        }

        composable(Screen.Account.route) {
            AccountScreen(
                onNavigateToDashboard = { navController.popBackStack() },
                onNavigateToTools = { navController.navigate(Screen.Tools.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
