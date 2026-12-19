package com.soa.homecare.caregiver.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft

enum class CaregiverTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", Icons.Outlined.Home),
    SHIFTS("Ca chăm sóc", Icons.Outlined.MedicalServices),
    SCHEDULE("Lịch làm việc", Icons.Outlined.CalendarMonth),
    EARNINGS("Thu nhập", Icons.Outlined.Payments),
    ACCOUNT("Tài khoản", Icons.Outlined.Person)
}

@Composable
fun CaregiverFooter(
    currentTab: CaregiverTab,
    onTabSelected: (CaregiverTab) -> Unit,
    chromeAccent: Color,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier.fillMaxWidth()) {
        CaregiverTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onTabSelected(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = {
                    Text(
                        text = tab.label,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CaregiverDark,
                    selectedTextColor = chromeAccent,
                    indicatorColor = CaregiverPrimarySoft
                )
            )
        }
    }
}