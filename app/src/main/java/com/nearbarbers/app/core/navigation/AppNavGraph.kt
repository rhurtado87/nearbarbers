package com.nearbarbers.app.core.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nearbarbers.app.domain.auth.UserRole
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.core.components.LocalSettingsNavigation
import com.nearbarbers.app.core.components.LocalFavoritesNavigation
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.presentation.favorites.FavoriteEvent
import com.nearbarbers.app.presentation.favorites.FavoriteKind
import com.nearbarbers.app.presentation.favorites.FavoritesScreen
import com.nearbarbers.app.presentation.favorites.FavoritesViewModel
import com.nearbarbers.app.presentation.academy.AcademyScreen
import com.nearbarbers.app.presentation.admin.AdminScreen
import com.nearbarbers.app.presentation.auth.WelcomeScreen
import com.nearbarbers.app.presentation.auth.login.LoginScreen
import com.nearbarbers.app.presentation.auth.signup.SignUpScreen
import com.nearbarbers.app.presentation.barber.*
import com.nearbarbers.app.presentation.booking.BookingScreen
import com.nearbarbers.app.presentation.booking.ScheduleScreen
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
import com.nearbarbers.app.presentation.settings.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val userRole by mainViewModel.userRole.collectAsState()
    val messagesViewModel: MessagesViewModel = hiltViewModel()
    val messagesState by messagesViewModel.uiState.collectAsState()
    val favoritesViewModel: FavoritesViewModel = hiltViewModel()
    val favoritesState by favoritesViewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) scope.launch {
            snackbar.showSnackbar(if (spanish) "Activa las notificaciones en los ajustes del teléfono." else "Enable notifications in your phone settings.")
        }
    }
    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(userRole) { favoritesViewModel.activate(userRole == UserRole.CLIENT) }
    LaunchedEffect(lifecycle, spanish) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            favoritesViewModel.events.collect { event ->
                when (event) {
                    is FavoriteEvent.Alert -> snackbar.showSnackbar(
                        if (spanish) "¡${event.name} está disponible hoy!" else "${event.name} is in today!"
                    )
                    FavoriteEvent.Saved -> requestNotifications()
                    FavoriteEvent.Error -> snackbar.showSnackbar(
                        if (spanish) "No se pudo actualizar favoritos o avisos. Reintenta." else "Couldn't update favorites or alerts. Please retry."
                    )
                }
            }
        }
    }

    val onLogout: () -> Unit = {
        favoritesViewModel.activate(false)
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
    val onNavigateToHistory: () -> Unit = {
        navController.navigate(if (userRole == UserRole.CLIENT) "client_appointments" else "history")
    }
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
        ),
        LocalSettingsNavigation provides { navController.navigate("settings") { launchSingleTop = true } },
        LocalFavoritesNavigation provides if (userRole == UserRole.CLIENT) {
            { navController.navigate("favorites") { launchSingleTop = true } }
        } else null
    ) {
    Box(Modifier.fillMaxSize()) {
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
                            navController.navigate("barber_dashboard") {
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
                onNavigateToVerificationReview = { navController.navigate("teacher_review") }
            )
        }

        composable("teacher_review") {
            com.nearbarbers.app.presentation.teacher.TeacherReviewScreen(onBack = onNavigateBack)
        }

        composable("settings") {
            SettingsScreen(onBackClick = onNavigateBack)
        }

        composable("favorites") {
            FavoritesScreen(
                state = favoritesState,
                onBack = onNavigateBack,
                onRetry = favoritesViewModel::retry,
                onOpen = { barber, kind ->
                    navController.currentBackStackEntry?.savedStateHandle?.set("barber", barber)
                    navController.currentBackStackEntry?.savedStateHandle?.set("favoriteKind", kind.name)
                    navController.currentBackStackEntry?.savedStateHandle?.set("isPreview", false)
                    navController.navigate("barber_profile")
                },
                onAlertsChanged = { favorite, enabled ->
                    favoritesViewModel.setAlerts(favorite, enabled)
                    if (enabled) requestNotifications()
                },
                onRemove = { favoritesViewModel.toggle(it.providerId, it.kind) }
            )
        }

        composable("teacher_dashboard") {
            com.nearbarbers.app.presentation.teacher.TeacherDashboardScreen(onBack = onNavigateBack)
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
                onNavigateToVerification = { navController.navigate("teacher_dashboard") },
                onNavigateToAppointments = { navController.navigate("appointments") },
                onNavigateToSchedule = { navController.navigate("appointment_schedule") },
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
                    navController.currentBackStackEntry?.savedStateHandle?.set("favoriteKind", FavoriteKind.BARBER.name)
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
            val favoriteKind = if (navController.previousBackStackEntry?.savedStateHandle?.get<String>("favoriteKind") == FavoriteKind.TEACHER.name) {
                FavoriteKind.TEACHER
            } else FavoriteKind.BARBER
            barber?.let {
                val favorite = favoritesState.favorites.find { saved -> saved.providerId == it.id && saved.kind == favoriteKind }
                BarberProfileScreen(
                    barber = it,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onBookNow = if (!isPreview && userRole == UserRole.CLIENT && favoriteKind == FavoriteKind.BARBER) {
                        { navController.navigate("booking/${Uri.encode(it.id)}") }
                    } else null,
                    onMessage = if (!isPreview && userRole == UserRole.CLIENT) {
                        {
                            openMessages()
                            messagesViewModel.start(it.id) {}
                        }
                    } else null,
                    isPreview = isPreview,
                    onFavorite = if (!isPreview && userRole == UserRole.CLIENT) {
                        { favoritesViewModel.toggle(it.id, favoriteKind) }
                    } else null,
                    favoriteSaved = favorite != null,
                    favoriteEnabled = favoritesState.loaded && !favoritesViewModel.isBusy(it.id, favoriteKind),
                    favoriteTeacher = favoriteKind == FavoriteKind.TEACHER,
                    onFavoriteRetry = if (favoritesState.error && userRole == UserRole.CLIENT) favoritesViewModel::retry else null
                )
            }
        }

        dialog(
            "booking/{barberId}",
            arguments = listOf(navArgument("barberId") { type = NavType.StringType }),
            dialogProperties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
        ) { entry ->
            BookingScreen(
                barberId = requireNotNull(entry.arguments?.getString("barberId")),
                onBack = onNavigateBack,
                onAppointments = { navController.navigate("client_appointments") }
            )
        }
        composable("appointment_schedule") { ScheduleScreen(onBack = onNavigateBack) }
        composable("client_appointments") { AppointmentsScreen(onBack = onNavigateBack, isClient = true) }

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

        composable("academy") { academyEntry ->
            AcademyScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onViewTeacherProfile = { barber ->
                    if (navController.currentBackStackEntry == academyEntry) {
                        academyEntry.savedStateHandle["barber"] = barber
                        academyEntry.savedStateHandle["isPreview"] = false
                        academyEntry.savedStateHandle["favoriteKind"] = FavoriteKind.TEACHER.name
                        navController.navigate("barber_profile")
                    }
                },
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
    SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
    }
}
