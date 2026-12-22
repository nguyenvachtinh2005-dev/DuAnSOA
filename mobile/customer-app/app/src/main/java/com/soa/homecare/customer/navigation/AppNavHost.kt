package com.soa.homecare.customer.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soa.homecare.customer.core.model.CategoryDto
import com.soa.homecare.customer.core.network.CareApiService
import com.soa.homecare.customer.core.network.RetrofitProvider
import com.soa.homecare.customer.core.session.SessionManager
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.domain.repository.AuthRepository
import com.soa.homecare.customer.data.repository.ProfileRepository
import com.soa.homecare.customer.feature.activity.ActivityBookingItem
import com.soa.homecare.customer.feature.activity.ActivityScreen
import com.soa.homecare.customer.feature.activity.defaultActivityItems
import com.soa.homecare.customer.feature.activity.toActivityItem
import com.soa.homecare.customer.feature.auth.LoginScreen
import com.soa.homecare.customer.feature.auth.LoginViewModel
import com.soa.homecare.customer.feature.auth.RegisterScreen
import com.soa.homecare.customer.feature.auth.RegisterViewModel
import com.soa.homecare.customer.feature.booking.ServiceBookingDraft
import com.soa.homecare.customer.feature.booking.ServiceBookingScreen
import com.soa.homecare.customer.feature.dashboard.CustomerDashboardScreen
import com.soa.homecare.customer.feature.dashboard.DashboardViewModel
import com.soa.homecare.customer.feature.payment.PaymentScreen
import com.soa.homecare.customer.feature.profile.EditProfileScreen
import com.soa.homecare.customer.feature.profile.ProfileViewModel

private const val ACTIVITY_ROUTE = "activity"

@Composable
fun AppNavHost(
    authRepository: AuthRepository,
    sessionManager: SessionManager,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val startDestination = remember(sessionManager) {
        if (sessionManager.getRole() != null) AppRoutes.HOME else AppRoutes.LOGIN
    }

    val retrofit = remember(sessionManager) {
        val okHttpClient = RetrofitProvider.createOkHttpClient(
            sessionManager = sessionManager,
            enableLogging = true,
            clearSessionOnUnauthorized = false
        )
        RetrofitProvider.createRetrofit(okHttpClient)
    }

    val careApiService = remember(retrofit) {
        retrofit.create(CareApiService::class.java)
    }

    val profileRepository = remember(retrofit) {
        ProfileRepository(RetrofitProvider.createProfileApi(retrofit))
    }

    val authViewModelFactory = remember(authRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(LoginViewModel::class.java) ->
                        LoginViewModel(authRepository) as T
                    modelClass.isAssignableFrom(RegisterViewModel::class.java) ->
                        RegisterViewModel(authRepository) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }

    val appViewModelFactory = remember(careApiService, profileRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                        DashboardViewModel(careApiService) as T
                    modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                        ProfileViewModel(profileRepository) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }

    val categories = remember { mutableStateListOf<CategoryDto>() }
    var pendingBooking by remember { mutableStateOf<ServiceBookingDraft?>(null) }
    val activityItems = remember {
        mutableStateListOf<ActivityBookingItem>().apply {
            addAll(defaultActivityItems())
        }
    }

    val handleTabSelected: (CustomerTab) -> Unit = { tab ->
        when (tab) {
            CustomerTab.HOME -> {
                navController.navigate(AppRoutes.HOME) {
                    popUpTo(AppRoutes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
            CustomerTab.PAYMENT -> {
                navController.navigate(AppRoutes.PAYMENT) {
                    launchSingleTop = true
                }
            }
            CustomerTab.ACTIVITY -> {
                navController.navigate(ACTIVITY_ROUTE) {
                    launchSingleTop = true
                }
            }
            CustomerTab.MESSAGES -> {
                navController.navigate(AppRoutes.HOME) {
                    popUpTo(AppRoutes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(AppRoutes.LOGIN) {
            val loginViewModel: LoginViewModel = viewModel(factory = authViewModelFactory)
            val loginUiState by loginViewModel.uiState.collectAsState()

            LoginScreen(
                uiState = loginUiState,
                onIdentifierChange = loginViewModel::onIdentifierChange,
                onIdentifierBlur = loginViewModel::onIdentifierFocusLost,
                onPasswordChange = loginViewModel::onPasswordChange,
                onPasswordBlur = loginViewModel::onPasswordFocusLost,
                onTogglePasswordVisibility = loginViewModel::onTogglePasswordVisibility,
                onLoginClick = loginViewModel::onLoginClick,
                onRegisterClick = {
                    navController.navigate(AppRoutes.REGISTER)
                },
                onLoginSuccess = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                },
                onConsumeLoginSuccess = loginViewModel::onConsumeLoginSuccess
            )
        }

        composable(AppRoutes.REGISTER) {
            val registerViewModel: RegisterViewModel = viewModel(factory = authViewModelFactory)
            val registerUiState by registerViewModel.uiState.collectAsState()

            RegisterScreen(
                uiState = registerUiState,
                onFullNameChange = registerViewModel::onFullNameChange,
                onEmailChange = registerViewModel::onEmailChange,
                onEmailBlur = registerViewModel::onEmailFocusLost,
                onPhoneChange = registerViewModel::onPhoneChange,
                onPhoneBlur = registerViewModel::onPhoneFocusLost,
                onDateOfBirthChange = registerViewModel::onDateOfBirthChange,
                onGenderSelect = registerViewModel::onGenderSelect,
                onPasswordChange = registerViewModel::onPasswordChange,
                onPasswordBlur = registerViewModel::onPasswordFocusLost,
                onConfirmPasswordChange = registerViewModel::onConfirmPasswordChange,
                onConfirmPasswordBlur = registerViewModel::onConfirmPasswordFocusLost,
                onTogglePasswordVisibility = registerViewModel::onTogglePasswordVisibility,
                onToggleConfirmPasswordVisibility = registerViewModel::onToggleConfirmPasswordVisibility,
                onRegisterClick = registerViewModel::onRegisterClick,
                onLoginClick = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    }
                },
                onConsumeRegisterSuccess = registerViewModel::onConsumeRegisterSuccess
            )
        }

        composable(AppRoutes.HOME) {
            val dashboardViewModel: DashboardViewModel = viewModel(factory = appViewModelFactory)
            val dashboardUiState by dashboardViewModel.uiState.collectAsState()

            LaunchedEffect(dashboardUiState) {
                val successState = dashboardUiState as? UiState.Success
                if (successState != null) {
                    categories.clear()
                    categories.addAll(successState.data)
                }
            }

            CustomerDashboardScreen(
                uiState = dashboardUiState,
                selectedTab = CustomerTab.HOME,
                onRetry = dashboardViewModel::loadCategories,
                onTabSelected = handleTabSelected,
                onCategoryClick = { category ->
                    val encodedName = Uri.encode(category.name)
                    navController.navigate(AppRoutes.serviceDetailRoute(encodedName))
                },
                onProfileClick = {
                    navController.navigate(AppRoutes.PROFILE)
                }
            )
        }

        composable(ACTIVITY_ROUTE) {
            ActivityScreen(
                items = activityItems,
                onTabSelected = handleTabSelected,
                onPayItem = { selectedItem ->
                    pendingBooking = ServiceBookingDraft(
                        serviceName = selectedItem.serviceName,
                        optionTitle = selectedItem.optionTitle,
                        timeSlot = selectedItem.timeSlot,
                        recipientName = selectedItem.recipientName,
                        address = selectedItem.address,
                        startDateTime = selectedItem.startDateTime,
                        note = selectedItem.note,
                        estimatedCost = selectedItem.estimatedCost,
                        status = selectedItem.status
                    )
                    navController.navigate(AppRoutes.PAYMENT) {
                        launchSingleTop = true
                    }
                },
                onCreateNewBooking = {
                    val firstCategory = categories.firstOrNull()
                    if (firstCategory != null) {
                        navController.navigate(AppRoutes.serviceDetailRoute(Uri.encode(firstCategory.name)))
                    } else {
                        navController.navigate(AppRoutes.HOME) {
                            launchSingleTop = true
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(AppRoutes.PROFILE) {
            val profileViewModel: ProfileViewModel = viewModel(factory = appViewModelFactory)

            EditProfileScreen(
                viewModel = profileViewModel,
                currentTab = CustomerTab.HOME,
                onTabSelected = handleTabSelected,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = AppRoutes.SERVICE_DETAIL,
            arguments = listOf(
                navArgument("categoryName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString("categoryName").orEmpty()
            val selectedCategory = categories.find { it.name == categoryName }
                ?: CategoryDto(
                    id = 0L,
                    name = categoryName.ifBlank { "Dịch vụ" },
                    description = null,
                    isActive = true
                )

            ServiceBookingScreen(
                category = selectedCategory,
                onBookedSuccess = { draft ->
                    pendingBooking = draft
                    activityItems.add(0, draft.toActivityItem())
                },
                onNavigateToPayment = {
                    navController.navigate(AppRoutes.PAYMENT) {
                        launchSingleTop = true
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(AppRoutes.PAYMENT) {
            PaymentScreen(
                booking = pendingBooking,
                onPaymentCompleted = { updated ->
                    pendingBooking = updated
                    if (updated != null) {
                        val matchIndex = activityItems.indexOfFirst {
                            it.serviceName == updated.serviceName &&
                                    it.startDateTime == updated.startDateTime &&
                                    it.recipientName == updated.recipientName
                        }
                        if (matchIndex >= 0) {
                            activityItems[matchIndex] = activityItems[matchIndex].copy(
                                status = updated.status.ifBlank { "Đã xác nhận" },
                                estimatedCost = updated.estimatedCost
                            )
                        }
                    }
                },
                onTabSelected = handleTabSelected,
                onProfileClick = {
                    navController.navigate(AppRoutes.PROFILE)
                },
                onNavigateHome = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }
    }
}