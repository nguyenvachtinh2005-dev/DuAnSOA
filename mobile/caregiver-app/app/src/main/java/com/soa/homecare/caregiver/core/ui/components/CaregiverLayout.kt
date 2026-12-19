package com.soa.homecare.caregiver.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft

@Composable
fun CaregiverLayout(
    currentTab: CaregiverTab = CaregiverTab.HOME,
    onTabSelected: (CaregiverTab) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    val chromeAccent: Color = if (isSystemInDarkTheme()) CaregiverPrimarySoft else CaregiverDark

    BackHandler(enabled = currentTab != CaregiverTab.HOME) {
        onTabSelected(CaregiverTab.HOME)
    }

    CaregiverDashboardTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CaregiverHeader(
                    title = currentTab.label,
                    chromeAccent = chromeAccent,
                    onNotificationClick = { showNotifications = true }
                )
            },
            bottomBar = {
                CaregiverFooter(
                    currentTab = currentTab,
                    onTabSelected = onTabSelected,
                    chromeAccent = chromeAccent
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

        if (showNotifications) {
            AlertDialog(
                onDismissRequest = { showNotifications = false },
                icon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                title = { Text("Thông báo") },
                text = { Text("Tính năng thông báo chưa kết nối với hệ thống.") },
                confirmButton = {
                    TextButton(onClick = { showNotifications = false }) { Text("Đóng") }
                }
            )
        }
    }
}