package com.nearbarbers.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.presentation.academy.AcademyScreen
import com.nearbarbers.app.presentation.admin.AdminScreen
import com.nearbarbers.app.presentation.auth.WelcomeScreen
import com.nearbarbers.app.presentation.auth.login.LoginScreen
import com.nearbarbers.app.presentation.auth.signup.SignUpScreen
import com.nearbarbers.app.presentation.barber.*
import com.nearbarbers.app.presentation.booking.BookingScreen
import com.nearbarbers.app.presentation.confirmation.ConfirmationScreen
import com.nearbarbers.app.presentation.payment.PaymentScreen
import com.nearbarbers.app.presentation.profile.ProfileScreen
import com.nearbarbers.app.presentation.history.HistoryScreen
import com.nearbarbers.app.presentation.shop.ShopScreen
import com.nearbarbers.app.presentation.main.MainViewModel
import com.nearbarbers.app.presentation.payment.PaymentViewModel
import com.nearbarbers.app.presentation.appointments.AppointmentsScreen
import com.nearbarbers.app.presentation.messages.LocalMessageNavigation
import com.nearbarbers.app.presentation.messages.MessageNavigation
import com.nearbarbers.app.presentation.messages.MessagesScreen
import com.nearbarbers.app.presentation.messages.MessagesViewModel

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val userRole by mainViewModel.userRole.collectAsState()
    val messagesViewModel: MessagesViewModel = hiltViewModel()
    val messagesState by messagesViewModel.uiState.collectAsState()

    val onLogout: () -> Unit = {
        mainViewModel.logout() // ✅ Added call to MainViewModel logout to clear local state
        navController.navigate("welcome") {
            popUpTo(0) { inclusive = true }
        }
    }
    
    val onNavigateToHome: () -> Unit = {
        navController.navigate("barber_list") {
            popUpTo("barber_list") { inclusive = true }
        }
    }

    val onNavigateToDashboard: () -> Unit = {
        when (userRole) {
            UserRole.ADMIN -> navController.navigate("admin")
            UserRole.BARBER -> navController.navigate("barber_dashboard")
            UserRole.CLIENT -> navController.navigate("barber_list")
            null -> navController.navigate("login")
        }
    }

    val onNavigateToProfile: () -> Unit = { navController.navigate("profile") }
    val onNavigateToHistory: () -> Unit = { navController.navigate("history") }
    val onNavigateToShop: () -> Unit = { navController.navigate("shop") }
    val onNavigateToAcademy: () -> Unit = {
        navController.navigate("academy") { launchSingleTop = true }
    }
    val onNavigateBack: () -> Unit = { navController.popBackStack() }

    val openMessages: () -> Unit = {
        messagesViewModel.close()
        navController.navigate("messages") { launchSingleTop = true }
    }

    CompositionLocalProvider(
        LocalMessageNavigation provides MessageNavigation(
            openMessages, messagesState.conversations.any { it.unread }, messagesState.inboxError
        )
    ) {
    NavHost(
        navController = navController,
        startDestination = "welcome"
    ) {
        composable("welcome") {
            WelcomeScreen(
                onSignIn = { navController.navigate("login") },
                onLanguageChanged = mainViewModel::updateLanguage
            )
        }
        composable("login") {
            LoginScreen(
                onLoginSuccess = { role ->
                    mainViewModel.refreshUserRole()
                    when (role) {
                        UserRole.ADMIN -> {
                            navController.navigate("admin") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                        UserRole.BARBER -> {
                            navController.navigate("barber_dashboard") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                        UserRole.CLIENT -> {
                            navController.navigate("barber_list") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                },
                onNavigateToSignUp = {
                    navController.navigate("signup")
                },
                onLanguageChanged = mainViewModel::updateLanguage
            )
        }

        composable("signup") {
            SignUpScreen(
                onSignUpSuccess = { role ->
                    mainViewModel.refreshUserRole()
                    when (role) {
                        UserRole.BARBER -> {
                            navController.navigate("barber_onboarding") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                        UserRole.CLIENT,
                        UserRole.ADMIN -> {
                            navController.navigate("barber_list") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onLanguageChanged = mainViewModel::updateLanguage
            )
        }

        composable("barber_onboarding") {
            BarberOnboardingScreen(
                onNavigateToHome = onNavigateToHome,
                onNavigateBack = onNavigateBack,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout,
                onSkip = {
                    navController.navigate("barber_dashboard") {
                        popUpTo("barber_onboarding") { inclusive = true }
                    }
                }
            )
        }

        composable("admin") {
            AdminScreen(
                onLogout = onLogout,
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onNavigateToVerificationReview = { navController.navigate("verification_review") }
            )
        }

        composable("verification_review") {
            VerificationReviewScreen(onBack = onNavigateBack)
        }

        composable("barber_dashboard") {
            BarberDashboardScreen(
                onNavigateToHome = onNavigateToHome,
                onNavigateBack = onNavigateBack,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onNavigateToVerification = { navController.navigate("barber_onboarding") },
                onNavigateToAppointments = { navController.navigate("appointments") },
                onViewPublicProfile = { barber ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("barber", barber)
                    navController.currentBackStackEntry?.savedStateHandle?.set("isPreview", true)
                    navController.navigate("barber_profile")
                },
                onLogout = onLogout
            )
        }

        composable("barber_list") {
            BarberListScreen(
                onBarberSelected = { barber ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("barber", barber)
                    navController.currentBackStackEntry?.savedStateHandle?.set("isPreview", false)
                    navController.navigate("barber_profile")
                },
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }

        composable("barber_profile") {
            val barber = navController.previousBackStackEntry?.savedStateHandle?.get<Barber>("barber")
            val isPreview = navController.previousBackStackEntry?.savedStateHandle?.get<Boolean>("isPreview") ?: false
            barber?.let {
                BarberProfileScreen(
                    barber = it,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onBookNow = {
                        navController.navigate("booking")
                    },
                    onMessage = if (!isPreview && userRole == UserRole.CLIENT) {
                        {
                            openMessages()
                            messagesViewModel.start(it.id) {}
                        }
                    } else null,
                    isPreview = isPreview
                )
            }
        }

        composable("booking") {
            BookingScreen(
                onProceedToPayment = { tipAmount, totalAmount ->
                    navController.navigate("payment/temp_booking/$tipAmount/$totalAmount")
                },
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }

        composable(
            route = "payment/{bookingId}/{tipAmount}/{totalAmount}",
            arguments = listOf(
                navArgument("bookingId") { type = NavType.StringType },
                navArgument("tipAmount") { type = NavType.StringType },
                navArgument("totalAmount") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            val tipAmount = backStackEntry.arguments?.getString("tipAmount")?.toDoubleOrNull() ?: 0.0
            val totalAmount = backStackEntry.arguments?.getString("totalAmount")?.toDoubleOrNull() ?: 0.0
            
            val paymentViewModel: PaymentViewModel = hiltViewModel()
            paymentViewModel.initializePayment(bookingId, totalAmount - tipAmount, tipAmount)

            PaymentScreen(
                viewModel = paymentViewModel,
                onPaymentSuccess = {
                    navController.navigate("confirmation") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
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
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
        
        composable("profile") {
            ProfileScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
        
        composable("history") {
            HistoryScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
        
        composable("shop") {
            ShopScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }

        composable("academy") {
            AcademyScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
        composable("messages") {
            MessagesScreen(viewModel = messagesViewModel, onBack = onNavigateBack)
        }
        composable("appointments") {
            AppointmentsScreen(onBack = onNavigateBack)
        }
    }
    }
}
