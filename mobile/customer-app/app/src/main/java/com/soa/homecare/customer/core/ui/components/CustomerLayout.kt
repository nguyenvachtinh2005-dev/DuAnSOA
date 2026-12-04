package com.soa.homecare.customer.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.soa.homecare.customer.ui.theme.CustomerappTheme

@Composable
fun CustomerLayout(
    currentTab: CustomerTab = CustomerTab.HOME,
    brandName: String = "Home Care",
    onBrandClick: () -> Unit = {},
    onBadgeClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTabSelected: (CustomerTab) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    CustomerappTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CustomerHeader(
                    brandName = brandName,
                    onBrandClick = onBrandClick,
                    onBadgeClick = onBadgeClick,
                    onProfileClick = onProfileClick
                )
            },
            bottomBar = {
                CustomerFooter(
                    currentTab = currentTab,
                    onTabSelected = onTabSelected
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                content(innerPadding)
            }
        }
    }
}