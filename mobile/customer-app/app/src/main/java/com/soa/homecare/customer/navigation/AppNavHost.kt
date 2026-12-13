package com.soa.homecare.customer.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.dashboard.CustomerDashboardScreen
import com.soa.homecare.customer.feature.dashboard.defaultServiceCategories

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoutes.HOME
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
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
                    // Điều hướng hồ sơ cá nhân khi có route tương ứng
                }
            )
        }
    }
}