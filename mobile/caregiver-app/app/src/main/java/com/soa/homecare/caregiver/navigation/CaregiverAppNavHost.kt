package com.soa.homecare.caregiver.navigation

import com.soa.homecare.caregiver.feature.account.DocumentSection
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.data.remote.PersonalInfoApi
import com.soa.homecare.caregiver.data.remote.CaregiverAreaApi
import com.soa.homecare.caregiver.data.remote.CaregiverScheduleApi
import com.soa.homecare.caregiver.data.remote.CaregiverAssignmentApi
import com.soa.homecare.caregiver.data.remote.CaregiverNotificationApi
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import com.soa.homecare.caregiver.feature.auth.CaregiverLoginScreen
import com.soa.homecare.caregiver.feature.auth.CaregiverLoginViewModel
import com.soa.homecare.caregiver.feature.auth.CaregiverRegisterScreen
import com.soa.homecare.caregiver.feature.auth.CaregiverRegisterViewModel
import com.soa.homecare.caregiver.feature.home.CaregiverMainScreen
import com.soa.homecare.caregiver.feature.account.PersonalInfoScreen
import com.soa.homecare.caregiver.feature.account.PersonalInfoViewModel
import com.soa.homecare.caregiver.feature.profile.CaregiverProfileScreen
import com.soa.homecare.caregiver.feature.profile.CaregiverAreasScreen
import com.soa.homecare.caregiver.feature.profile.CaregiverAreasViewModel
import com.soa.homecare.caregiver.feature.profile.CaregiverProfileViewModel
import com.soa.homecare.caregiver.feature.schedule.CaregiverScheduleScreen
import com.soa.homecare.caregiver.feature.schedule.CaregiverScheduleViewModel
import com.soa.homecare.caregiver.feature.shifts.CaregiverShiftsScreen
import com.soa.homecare.caregiver.feature.shifts.CaregiverShiftsViewModel
import com.soa.homecare.caregiver.feature.notifications.CaregiverNotificationsScreen
import com.soa.homecare.caregiver.feature.notifications.CaregiverNotificationsViewModel
import retrofit2.Retrofit

@Composable
fun CaregiverAppNavHost(
    repository: CaregiverAuthRepository,
    profileRepository: CaregiverProfileRepository,
    retrofit: Retrofit,
    sessionManager: SessionManager,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val startDestination = remember(sessionManager) {
        if (sessionManager.isAuthenticated.value) CaregiverRoutes.HOME else CaregiverRoutes.LOGIN
    }

    val factory = remember(repository, profileRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(CaregiverLoginViewModel::class.java) ->
                        CaregiverLoginViewModel(repository) as T
                    modelClass.isAssignableFrom(CaregiverRegisterViewModel::class.java) ->
                        CaregiverRegisterViewModel(repository) as T
                    modelClass.isAssignableFrom(CaregiverProfileViewModel::class.java) ->
                        CaregiverProfileViewModel(profileRepository) as T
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
        composable(CaregiverRoutes.LOGIN) {
            val vm: CaregiverLoginViewModel = viewModel(factory = factory)
            val state by vm.uiState.collectAsState()
            val context = LocalContext.current
            val localNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"
            val requestLocalNetwork = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) vm.submitLogin() else vm.onLocalNetworkPermissionDenied()
            }

            CaregiverLoginScreen(
                uiState = state,
                onIdentifierChange = vm::onIdentifierChange,
                onPasswordChange = vm::onPasswordChange,
                onTogglePasswordVisibility = vm::togglePasswordVisibility,
                onLoginClick = {
                    if (state.identifier.isNotBlank() && state.password.isNotEmpty() &&
                        Build.VERSION.SDK_INT >= 37 &&
                        ContextCompat.checkSelfPermission(context, localNetworkPermission) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        requestLocalNetwork.launch(localNetworkPermission)
                    } else {
                        vm.submitLogin()
                    }
                },
                onRegisterClick = { navController.navigate(CaregiverRoutes.REGISTER) },
                onLoginSuccess = {
                    navController.navigate(CaregiverRoutes.HOME) {
                        popUpTo(CaregiverRoutes.LOGIN) { inclusive = true }
                    }
                },
                onConsumeLoginSuccess = vm::consumeLoginSuccess
            )
        }

        composable(CaregiverRoutes.REGISTER) {
            val vm: CaregiverRegisterViewModel = viewModel(factory = factory)
            val state by vm.uiState.collectAsState()
            val context = LocalContext.current
            val permission = "android.permission.ACCESS_LOCAL_NETWORK"
            val requestLocalNetwork = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) vm.submitRegister() else vm.onLocalNetworkPermissionDenied()
            }

            CaregiverRegisterScreen(
                uiState = state,
                onEmailChange = vm::onEmailChange,
                onPasswordChange = vm::onPasswordChange,
                onConfirmPasswordChange = vm::onConfirmPasswordChange,
                onTogglePasswordVisibility = vm::togglePasswordVisibility,
                onToggleConfirmPasswordVisibility = vm::toggleConfirmPasswordVisibility,
                onRegisterClick = {
                    if (!vm.validate()) return@CaregiverRegisterScreen
                    if (Build.VERSION.SDK_INT >= 37 &&
                        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestLocalNetwork.launch(permission)
                    } else {
                        vm.submitRegister()
                    }
                },
                onLoginClick = { navController.popBackStack() }
            )
        }

        composable(CaregiverRoutes.HOME) {
            val isAuthenticated by sessionManager.isAuthenticated.collectAsState()
            if (!isAuthenticated) {
                LaunchedEffect(Unit) {
                    navController.navigate(CaregiverRoutes.LOGIN) {
                        popUpTo(CaregiverRoutes.HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                return@composable
            }

            CaregiverMainScreen(
                profileRepository = profileRepository,
                onOpenNotifications = {
                    navController.navigate(CaregiverRoutes.NOTIFICATIONS) { launchSingleTop = true }
                },
                shiftsContent = {
                    val vm: CaregiverShiftsViewModel = viewModel {
                        CaregiverShiftsViewModel(retrofit.create(CaregiverAssignmentApi::class.java))
                    }
                    val state by vm.state.collectAsState()
                    CaregiverShiftsScreen(state, vm, activeOnly = true)
                },
                bookingsContent = {
                    val vm: CaregiverShiftsViewModel = viewModel {
                        CaregiverShiftsViewModel(retrofit.create(CaregiverAssignmentApi::class.java))
                    }
                    val state by vm.state.collectAsState()
                    CaregiverShiftsScreen(state, vm, activeOnly = false)
                },
                scheduleContent = {
                    val vm: CaregiverScheduleViewModel = viewModel {
                        CaregiverScheduleViewModel(retrofit.create(CaregiverScheduleApi::class.java))
                    }
                    val state by vm.state.collectAsState()
                    CaregiverScheduleScreen(state, vm)
                },
                accountContent = {
                    val vm: PersonalInfoViewModel = viewModel {
                        PersonalInfoViewModel(retrofit.create(PersonalInfoApi::class.java))
                    }
                    val state by vm.state.collectAsState()
                    PersonalInfoScreen(state, vm)
                    DocumentSection(profileRepository, retrofit)
                },
                onOpenAreas = {
                    navController.navigate(CaregiverRoutes.AREAS) { launchSingleTop = true }
                },
                onOpenProfile = {
                    navController.navigate(CaregiverRoutes.PROFILE) { launchSingleTop = true }
                },
                onLogout = {
                    sessionManager.clearSession()
                    navController.navigate(CaregiverRoutes.LOGIN) {
                        popUpTo(CaregiverRoutes.HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(CaregiverRoutes.NOTIFICATIONS) {
            ProtectedDestination(sessionManager, navController) {
                val vm: CaregiverNotificationsViewModel = viewModel {
                    CaregiverNotificationsViewModel(retrofit.create(CaregiverNotificationApi::class.java))
                }
                val state by vm.state.collectAsState()
                CaregiverNotificationsScreen(state, vm) { navController.popBackStack() }
            }
        }

        composable(CaregiverRoutes.AREAS) {
            ProtectedDestination(sessionManager, navController) {
                val vm: CaregiverAreasViewModel = viewModel {
                    CaregiverAreasViewModel(retrofit.create(CaregiverAreaApi::class.java), profileRepository)
                }
                val state by vm.state.collectAsState()
                val currentEntry by navController.currentBackStackEntryAsState()
                LaunchedEffect(currentEntry) {
                    if (currentEntry?.destination?.route == CaregiverRoutes.AREAS) vm.refreshIfMissingProfile()
                }
                CaregiverAreasScreen(
                    state,
                    vm,
                    onProfile = { navController.navigate(CaregiverRoutes.PROFILE) },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(CaregiverRoutes.PROFILE) {
            val isAuthenticated by sessionManager.isAuthenticated.collectAsState()
            if (!isAuthenticated) {
                LaunchedEffect(Unit) {
                    navController.navigate(CaregiverRoutes.LOGIN) {
                        popUpTo(CaregiverRoutes.HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                return@composable
            }

            val vm: CaregiverProfileViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsState()
            CaregiverProfileScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onRetry = vm::retryLoad,
                onEdit = vm::edit,
                onFormChange = vm::changeForm,
                onCancelEdit = vm::cancelEdit,
                onSave = vm::save
            )
        }
    }
}

@Composable
private fun ProtectedDestination(
    sessionManager: SessionManager,
    navController: NavHostController,
    content: @Composable () -> Unit
) {
    val isAuthenticated by sessionManager.isAuthenticated.collectAsState()
    if (isAuthenticated) {
        content()
    } else {
        LaunchedEffect(Unit) {
            navController.navigate(CaregiverRoutes.LOGIN) {
                popUpTo(CaregiverRoutes.HOME) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
}
