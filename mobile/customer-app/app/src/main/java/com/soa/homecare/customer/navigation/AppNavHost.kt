package com.soa.homecare.customer.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.soa.homecare.customer.core.session.SessionManager
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.domain.repository.AuthRepository
import com.soa.homecare.customer.feature.auth.LoginScreen
import com.soa.homecare.customer.feature.auth.LoginViewModel
import com.soa.homecare.customer.feature.auth.RegisterScreen
import com.soa.homecare.customer.feature.auth.RegisterViewModel
import com.soa.homecare.customer.feature.dashboard.CustomerDashboardScreen
import com.soa.homecare.customer.feature.dashboard.defaultServiceCategories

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
            var currentTab by remember { mutableStateOf(CustomerTab.HOME) }

            CustomerDashboardScreen(
                uiState = UiState.Success(defaultServiceCategories),
                selectedTab = currentTab,
                onTabSelected = { tab ->
                    currentTab = tab
                },
                onCategoryClick = { _ ->
                    // Điều hướng chi tiết dịch vụ khi có route tương ứng
                },
                onProfileClick = {
                    // Tạm gắn đăng xuất/quay về Login để test luồng session nếu cần
                    sessionManager.clearSession()
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.HOME) { inclusive = true }
                    }
                }
            )
        }
    }
}