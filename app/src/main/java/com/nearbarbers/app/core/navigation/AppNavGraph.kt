package com.nearbarbers.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.presentation.admin.AdminScreen
import com.nearbarbers.app.presentation.auth.login.LoginScreen
import com.nearbarbers.app.presentation.auth.signup.SignUpScreen
import com.nearbarbers.app.presentation.barber.BarberDashboardScreen
import com.nearbarbers.app.presentation.barber.BarberListScreen
import com.nearbarbers.app.presentation.barber.BarberProfileScreen
import com.nearbarbers.app.presentation.booking.BookingScreen
import com.nearbarbers.app.presentation.confirmation.ConfirmationScreen
import com.nearbarbers.app.presentation.payment.PaymentScreen
import com.nearbarbers.app.domain.barber.Barber

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val onLogout = {
        navController.navigate("login") {
            popUpTo(0) { inclusive = true }
        }
    }
    
    val onNavigateToHome = {
        navController.navigate("barber_list") {
            popUpTo("barber_list") { inclusive = true }
        }
    }
    val onNavigateToProfile = { navController.navigate("profile") }
    val onNavigateToHistory = { navController.navigate("history") }
    val onNavigateToShop = { navController.navigate("shop") }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { role ->
                    when (role) {
                        UserRole.ADMIN -> {
                            navController.navigate("admin") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                        UserRole.BARBER -> {
                            navController.navigate("barber_dashboard") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                        UserRole.CLIENT -> {
                            navController.navigate("barber_list") {
                                popUpTo("login") { inclusive = true }
                            }
                        }
                    }
                },
                onNavigateToSignUp = {
                    navController.navigate("signup")
                }
            )
        }

        composable("signup") {
            SignUpScreen(
                onSignUpSuccess = {
                    navController.navigate("barber_list") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable("admin") {
            AdminScreen(
                onLogout = onLogout,
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop
            )
        }

        composable("barber_dashboard") {
            BarberDashboardScreen(
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onLogout = onLogout
            )
        }

        composable("barber_list") {
            BarberListScreen(
                onBarberSelected = { barber ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("barber", barber)
                    navController.navigate("barber_profile")
                },
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onLogout = onLogout
            )
        }

        composable("barber_profile") {
            val barber = navController.previousBackStackEntry?.savedStateHandle?.get<Barber>("barber")
            barber?.let {
                BarberProfileScreen(
                    barber = it,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onBookNow = {
                        navController.navigate("booking")
                    }
                )
            }
        }

        composable("booking") {
            BookingScreen(
                onProceedToPayment = { _, _ ->
                    navController.navigate("payment")
                },
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onLogout = onLogout
            )
        }

        composable("payment") {
            PaymentScreen(
                onPaymentSuccess = {
                    navController.navigate("confirmation") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onLogout = onLogout
            )
        }

        composable("confirmation") {
            ConfirmationScreen(
                onNewBooking = {
                    navController.navigate("barber_list") {
                        popUpTo("barber_list") { inclusive = true }
                    }
                },
                onNavigateToHome = onNavigateToHome,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onLogout = onLogout
            )
        }
        
        composable("profile") { /* TODO */ }
        composable("history") { /* TODO */ }
        composable("shop") { /* TODO */ }
    }
}
