package com.soa.homecare.customer.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soa.homecare.customer.core.network.ApiConfig
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.activity.ActivityBookingItem
import com.soa.homecare.customer.feature.activity.ActivityScreen
import com.soa.homecare.customer.feature.activity.defaultActivityItems
import com.soa.homecare.customer.feature.activity.toActivityItem
import com.soa.homecare.customer.feature.booking.RecipientDirectoryStore
import com.soa.homecare.customer.feature.booking.ServiceBookingDraft
import com.soa.homecare.customer.feature.booking.ServiceBookingScreen
import com.soa.homecare.customer.feature.dashboard.CustomerDashboardScreen
import com.soa.homecare.customer.feature.dashboard.ServiceCategory
import com.soa.homecare.customer.feature.dashboard.defaultServiceCategories
import com.soa.homecare.customer.feature.messages.MessageScreen
import com.soa.homecare.customer.feature.payment.PaymentScreen
import com.soa.homecare.customer.feature.profile.data.remote.ProfileApiService
import com.soa.homecare.customer.feature.profile.data.repository.ProfileRepository
import com.soa.homecare.customer.feature.profile.ui.ProfileOverviewScreen
import com.soa.homecare.customer.feature.profile.ui.ProfileViewModel
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private const val ACTIVITY_ROUTE = "activity"
private const val MESSAGES_ROUTE = "messages"
private const val SUPPORT_BOOKING_ARG = "bookingId"
private const val MESSAGES_WITH_BOOKING_ROUTE = "$MESSAGES_ROUTE?$SUPPORT_BOOKING_ARG={$SUPPORT_BOOKING_ARG}"

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoutes.HOME
) {
    var pendingBooking by remember { mutableStateOf<ServiceBookingDraft?>(null) }
    var selectedSupportBookingId by remember { mutableStateOf<String?>(null) }
    val activityItems = remember {
        mutableStateListOf<ActivityBookingItem>().apply {
            addAll(defaultActivityItems())
        }
    }

    val navigateToMessages: (String?) -> Unit = { bookingId ->
        val normalizedId = bookingId?.trim()?.takeIf { it.isNotEmpty() }
        selectedSupportBookingId = normalizedId
        val targetRoute = if (normalizedId != null) {
            "$MESSAGES_ROUTE?$SUPPORT_BOOKING_ARG=${Uri.encode(normalizedId)}"
        } else {
            MESSAGES_ROUTE
        }
        navController.navigate(targetRoute) {
            launchSingleTop = true
        }
    }

    val handleTabSelected: (CustomerTab) -> Unit = { tab ->
        when (tab) {
            CustomerTab.HOME -> {
                selectedSupportBookingId = null
                navController.navigate(AppRoutes.HOME) {
                    popUpTo(AppRoutes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
            CustomerTab.PAYMENT -> {
                selectedSupportBookingId = null
                navController.navigate(AppRoutes.PAYMENT) {
                    launchSingleTop = true
                }
            }
            CustomerTab.ACTIVITY -> {
                selectedSupportBookingId = null
                navController.navigate(ACTIVITY_ROUTE) {
                    launchSingleTop = true
                }
            }
            CustomerTab.MESSAGES -> {
                navigateToMessages(null)
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(AppRoutes.HOME) {
            CustomerDashboardScreen(
                uiState = UiState.Success(defaultServiceCategories),
                selectedTab = CustomerTab.HOME,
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
                    val defaultCategory = defaultServiceCategories.firstOrNull()
                    if (defaultCategory != null) {
                        navController.navigate(AppRoutes.serviceDetailRoute(Uri.encode(defaultCategory.name)))
                    } else {
                        navController.navigate(AppRoutes.HOME)
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenBookingMessages = { bookingId ->
                    navigateToMessages(bookingId)
                }
            )
        }

        composable(
            route = MESSAGES_WITH_BOOKING_ROUTE,
            arguments = listOf(
                navArgument(SUPPORT_BOOKING_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val routeBookingId = backStackEntry.arguments
                ?.getString(SUPPORT_BOOKING_ARG)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: selectedSupportBookingId

            MessageScreen(
                onTabSelected = handleTabSelected,
                onProfileClick = {
                    navController.navigate(AppRoutes.PROFILE)
                },
                onNavigateHome = {
                    selectedSupportBookingId = null
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                userId = 1L,
                initialBookingId = routeBookingId
            )
        }

        composable(AppRoutes.PROFILE) {
            val profileViewModel = remember {
                val retrofit = Retrofit.Builder()
                    .baseUrl(ApiConfig.BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                val apiService = retrofit.create(ProfileApiService::class.java)
                val repository = ProfileRepository(apiService)
                ProfileViewModel(repository)
            }

            ProfileOverviewScreen(
                viewModel = profileViewModel,
                currentTab = CustomerTab.HOME,
                onTabSelected = handleTabSelected,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateHome = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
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
            val selectedCategory = defaultServiceCategories.find { it.name == categoryName }
                ?: ServiceCategory(
                    id = categoryName.ifBlank { "service" },
                    name = categoryName.ifBlank { "Dịch vụ" },
                    subtitle = "",
                    icon = defaultServiceCategories.first().icon
                )

            ServiceBookingScreen(
                category = selectedCategory,
                onBookedSuccess = { draft ->
                    val normalizedDraft = draft.copy(isNewCaregiver = false)
                    pendingBooking = normalizedDraft
                    if (normalizedDraft.isNewRecipient) {
                        RecipientDirectoryStore.commitFromDraft(normalizedDraft)
                    }
                    activityItems.add(0, normalizedDraft.toActivityItem())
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
                    val previous = pendingBooking
                    if (updated != null) {
                        val mergedDraft = previous?.let { prev ->
                            updated.copy(
                                recipientName = updated.recipientName.ifBlank { prev.recipientName },
                                isNewRecipient = updated.isNewRecipient || prev.isNewRecipient,
                                caregiverId = updated.caregiverId ?: prev.caregiverId,
                                caregiverName = updated.caregiverName ?: prev.caregiverName,
                                caregiverPhone = updated.caregiverPhone ?: prev.caregiverPhone,
                                caregiverSpecialty = updated.caregiverSpecialty ?: prev.caregiverSpecialty,
                                isNewCaregiver = false,
                                paymentMethod = updated.paymentMethod.ifBlank { prev.paymentMethod }
                            )
                        } ?: updated.copy(isNewCaregiver = false)

                        pendingBooking = mergedDraft

                        if (mergedDraft.isNewRecipient) {
                            RecipientDirectoryStore.commitFromDraft(mergedDraft)
                        }

                        val matchIndex = activityItems.indexOfFirst {
                            it.serviceName == mergedDraft.serviceName &&
                                    it.startDateTime == mergedDraft.startDateTime &&
                                    it.recipientName == mergedDraft.recipientName
                        }
                        if (matchIndex >= 0) {
                            activityItems[matchIndex] = activityItems[matchIndex].copy(
                                status = mergedDraft.status.ifBlank { "Đã xác nhận" },
                                estimatedCost = mergedDraft.estimatedCost
                            )
                        }
                    } else {
                        pendingBooking = null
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