package com.soa.homecare.caregiver.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import com.soa.homecare.caregiver.feature.auth.CaregiverCredentialScreen
import com.soa.homecare.caregiver.feature.auth.CaregiverLoginScreen
import com.soa.homecare.caregiver.feature.auth.CaregiverLoginViewModel
import com.soa.homecare.caregiver.feature.auth.CaregiverRegisterScreen
import com.soa.homecare.caregiver.feature.auth.CaregiverRegisterViewModel
import com.soa.homecare.caregiver.feature.home.CaregiverMainScreen

@Composable
fun AppNavHost(
    repository: CaregiverAuthRepository,
    sessionManager: SessionManager,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val hasValidSession = remember(sessionManager) {
        sessionManager.getRole() == "CAREGIVER" && !sessionManager.getAccessToken().isNullOrBlank()
    }
    val startDestination = if (hasValidSession) AppRoutes.HOME else AppRoutes.LOGIN

    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(CaregiverLoginViewModel::class.java) ->
                        CaregiverLoginViewModel(repository) as T
                    modelClass.isAssignableFrom(CaregiverRegisterViewModel::class.java) ->
                        CaregiverRegisterViewModel(repository) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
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
            val vm: CaregiverLoginViewModel = viewModel(factory = factory)
            val state by vm.uiState.collectAsState()

            CaregiverLoginScreen(
                uiState = state,
                onIdentifierChange = vm::onIdentifierChange,
                onPasswordChange = vm::onPasswordChange,
                onTogglePasswordVisibility = vm::togglePasswordVisibility,
                onLoginClick = vm::submitLogin,
                onRegisterClick = { navController.navigate(AppRoutes.REGISTER) },
                onLoginSuccess = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                },
                onConsumeLoginSuccess = vm::consumeLoginSuccess,
                onIdentifierFocusLost = vm::onIdentifierFocusLost,
                onPasswordFocusLost = vm::onPasswordFocusLost
            )
        }

        composable(AppRoutes.REGISTER) { backStackEntry ->
            val vm: CaregiverRegisterViewModel = viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = factory
            )
            val state by vm.uiState.collectAsState()

            val cancelProfileToLogin = {
                vm.onCancelProfile()
                if (!navController.popBackStack(AppRoutes.LOGIN, inclusive = false)) {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    }
                }
            }

            BackHandler {
                cancelProfileToLogin()
            }

            CaregiverRegisterScreen(
                uiState = state,
                onFullNameChange = vm::onFullNameChange,
                onEmailChange = vm::onEmailChange,
                onPhoneChange = vm::onPhoneChange,
                onDateOfBirthChange = vm::onDateOfBirthChange,
                onGenderSelect = vm::onGenderSelect,
                onExperienceYearsChange = vm::onExperienceYearsChange,
                onIntroductionChange = vm::onIntroductionChange,
                onIdCardNumberChange = vm::onIdCardNumberChange,
                onPrepareIdCardCamera = vm::onPrepareIdCardCamera,
                onIdCardCameraResult = vm::onIdCardCameraResult,
                onPasswordChange = vm::onPasswordChange,
                onConfirmPasswordChange = vm::onConfirmPasswordChange,
                onTogglePasswordVisibility = vm::togglePasswordVisibility,
                onToggleConfirmPasswordVisibility = vm::toggleConfirmPasswordVisibility,
                onAddCredentialClick = {
                    if (vm.onAddCredentialAction(isOnCredentialScreen = false)) {
                        navController.navigate(AppRoutes.ADD_CREDENTIAL)
                    }
                },
                onRegisterClick = {
                    vm.submitRegister(isOnCredentialScreen = false)
                },
                onCancelClick = cancelProfileToLogin,
                onLoginClick = cancelProfileToLogin,
                onRegisterSuccess = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    }
                },
                onConsumeRegisterSuccess = vm::consumeRegisterSuccess,
                onEmailFocusLost = vm::onEmailFocusLost,
                onPhoneFocusLost = vm::onPhoneFocusLost,
                onDateOfBirthFocusLost = vm::onDateOfBirthFocusLost,
                onPasswordFocusLost = vm::onPasswordFocusLost,
                onConfirmPasswordFocusLost = vm::onConfirmPasswordFocusLost,
                onEditCredential = { credentialId ->
                    vm.onEditCredential(credentialId)
                    navController.navigate(AppRoutes.ADD_CREDENTIAL)
                },
                onRemoveCredential = vm::onRemoveCredential
            )
        }

        composable(AppRoutes.ADD_CREDENTIAL) { currentBackStackEntry ->
            val registerEntry = remember(navController, currentBackStackEntry) {
                navController.getBackStackEntry(AppRoutes.REGISTER)
            }
            val vm: CaregiverRegisterViewModel = viewModel(
                viewModelStoreOwner = registerEntry,
                factory = factory
            )
            val state by vm.uiState.collectAsState()

            val cancelCredentialsBackToRegister: () -> Unit = {
                vm.onCancelAllCredentials()
                navController.popBackStack()
            }

            BackHandler(onBack = cancelCredentialsBackToRegister)

            CaregiverCredentialScreen(
                uiState = state,
                onTitleChange = vm::onCredentialTitleChange,
                onDocumentTypeSelect = vm::onCredentialTypeSelect,
                onDocumentCodeChange = vm::onCredentialCodeChange,
                onIssuerChange = vm::onCredentialIssuerChange,
                onIssueDateChange = vm::onCredentialIssueDateChange,
                onExpiryDateChange = vm::onCredentialExpiryDateChange,
                onPrepareCameraUri = vm::onPrepareCameraUri,
                onCameraResult = vm::onCameraResult,
                onAddCredentialClick = {
                    vm.onAddCredentialAction(isOnCredentialScreen = true)
                },
                onRegisterClick = {
                    vm.submitRegister(isOnCredentialScreen = true)
                },
                onCancelClick = cancelCredentialsBackToRegister,
                onRegisterSuccess = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.REGISTER) { inclusive = true }
                    }
                },
                onConsumeRegisterSuccess = vm::consumeRegisterSuccess
            )
        }

        composable(AppRoutes.HOME) {
            val isAuthorized = sessionManager.getRole() == "CAREGIVER" &&
                    !sessionManager.getAccessToken().isNullOrBlank()

            if (!isAuthorized) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.HOME) { inclusive = true }
                    }
                }
            } else {
                CaregiverMainScreen(
                    onOpenProfile = {
                        // Điều hướng tới màn hồ sơ khi sẵn sàng
                    },
                    onLogout = {
                        sessionManager.clearSession()
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(AppRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}