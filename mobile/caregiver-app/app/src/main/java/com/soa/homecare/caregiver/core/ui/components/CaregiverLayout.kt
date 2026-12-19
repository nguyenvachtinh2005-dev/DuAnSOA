package com.soa.homecare.caregiver.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft

@Composable
fun CaregiverLayout(
    onNotificationClick: () -> Unit,
    currentTab: CaregiverTab = CaregiverTab.HOME,
    onTabSelected: (CaregiverTab) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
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
                    onNotificationClick = onNotificationClick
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
    }
}
