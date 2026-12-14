package com.soa.homecare.customer.navigation

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.dashboard.CustomerDashboardScreen
import com.soa.homecare.customer.feature.dashboard.ServiceBookingDraft
import com.soa.homecare.customer.feature.dashboard.ServiceCategory
import com.soa.homecare.customer.feature.dashboard.ServiceDetailScreen
import com.soa.homecare.customer.feature.dashboard.defaultServiceCategories
import com.soa.homecare.customer.feature.dashboard.formatVnd
import com.soa.homecare.customer.feature.profile.data.remote.ProfileApiService
import com.soa.homecare.customer.feature.profile.data.repository.ProfileRepository
import com.soa.homecare.customer.feature.profile.ui.EditProfileScreen
import com.soa.homecare.customer.feature.profile.ui.ProfileViewModel
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoutes.HOME
) {
    var pendingBooking by remember { mutableStateOf<ServiceBookingDraft?>(null) }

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
            else -> {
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

        composable(AppRoutes.PROFILE) {
            val profileViewModel = remember {
                val retrofit = Retrofit.Builder()
                    .baseUrl("http://10.0.2.2:3000/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                val apiService = retrofit.create(ProfileApiService::class.java)
                val repository = ProfileRepository(apiService)
                ProfileViewModel(repository)
            }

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
            val selectedCategory = defaultServiceCategories.find { it.name == categoryName }
                ?: ServiceCategory(
                    id = categoryName.ifBlank { "service" },
                    name = categoryName.ifBlank { "Dịch vụ" },
                    subtitle = "",
                    icon = defaultServiceCategories.first().icon
                )

            ServiceDetailScreen(
                category = selectedCategory,
                onBookedSuccess = { draft ->
                    pendingBooking = draft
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
            PaymentTabScreen(
                booking = pendingBooking,
                onPaymentCompleted = { updated ->
                    pendingBooking = updated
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

@Composable
private fun PaymentTabScreen(
    booking: ServiceBookingDraft?,
    onPaymentCompleted: (ServiceBookingDraft) -> Unit,
    onTabSelected: (CustomerTab) -> Unit,
    onProfileClick: () -> Unit,
    onNavigateHome: () -> Unit
) {
    val methods = listOf("Tiền mặt", "Chuyển khoản", "Ví điện tử")
    var selectedMethod by remember { mutableStateOf(methods.first()) }
    var paymentStatusText by remember { mutableStateOf<String?>(null) }

    CustomerLayout(
        currentTab = CustomerTab.PAYMENT,
        onBrandClick = onNavigateHome,
        onProfileClick = onProfileClick,
        onTabSelected = onTabSelected
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Thanh toán dịch vụ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Quay lại trang chủ",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onNavigateHome() }
                )
            }

            if (booking == null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chưa có lịch đặt nào chờ thanh toán. Hãy chọn dịch vụ và bấm Đặt lịch trước.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onNavigateHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Về trang chủ")
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Dịch vụ: ${booking.serviceName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Gói dịch vụ: ${booking.optionTitle}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Khung giờ: ${booking.timeSlot}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Người được chăm sóc: ${booking.recipientName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Địa chỉ: ${booking.address}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Ngày & giờ bắt đầu: ${booking.startDateTime}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (booking.note.isNotBlank()) {
                            Text(
                                text = "Ghi chú: ${booking.note}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "Trạng thái: ${booking.status}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tổng tiền cần thanh toán: ${formatVnd(booking.estimatedCost)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = "Phương thức thanh toán",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    methods.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (paymentStatusText != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = paymentStatusText.orEmpty(),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Button(
                    onClick = {
                        onPaymentCompleted(booking.copy(status = "Đã thanh toán ($selectedMethod)"))
                        paymentStatusText = "Thanh toán thành công ${formatVnd(booking.estimatedCost)} qua $selectedMethod."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Thanh toán")
                }
            }
        }
    }
}