package com.soa.homecare.customer.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight

enum class CustomerTab(val label: String) {
    HOME("Trang chủ"),
    PAYMENT("Thanh toán"),
    ACTIVITY("Hoạt động"),
    MESSAGES("Tin nhắn")
}

private data class FooterNavSpec(
    val tab: CustomerTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun CustomerFooter(
    currentTab: CustomerTab,
    onTabSelected: (CustomerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val navItems = listOf(
        FooterNavSpec(CustomerTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
        FooterNavSpec(CustomerTab.PAYMENT, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        FooterNavSpec(CustomerTab.ACTIVITY, Icons.Filled.Description, Icons.Outlined.Description),
        FooterNavSpec(CustomerTab.MESSAGES, Icons.Filled.ChatBubbleOutline, Icons.Outlined.ChatBubbleOutline)
    )

    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = colorScheme.surface,
        contentColor = colorScheme.primary
    ) {
        navItems.forEach { item ->
            val selected = currentTab == item.tab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.tab.label
                    )
                },
                label = {
                    Text(
                        text = item.tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colorScheme.primary,
                    selectedTextColor = colorScheme.primary,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                    indicatorColor = colorScheme.primaryContainer
                )
            )
        }
    }
}