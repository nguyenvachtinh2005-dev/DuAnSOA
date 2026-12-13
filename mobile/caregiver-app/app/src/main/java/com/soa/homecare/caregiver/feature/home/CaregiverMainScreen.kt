package com.soa.homecare.caregiver.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.core.model.CaregiverProfile
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.core.ui.components.AppScreenScaffold
import com.soa.homecare.caregiver.core.ui.components.EmptyStateView
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import com.soa.homecare.caregiver.feature.auth.CaregiverInputBorder
import com.soa.homecare.caregiver.feature.auth.CaregiverMintBg
import com.soa.homecare.caregiver.feature.auth.CaregiverSkyBg
import com.soa.homecare.caregiver.feature.auth.CaregiverTeal
import com.soa.homecare.caregiver.feature.auth.CaregiverTealDark
import com.soa.homecare.caregiver.feature.auth.CaregiverTextDark
import com.soa.homecare.caregiver.feature.profile.verificationStatusLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dashboardDateFormat = DateTimeFormatter.ofPattern(
    "EEEE, d 'tháng' M, yyyy",
    Locale.forLanguageTag("vi-VN")
)

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", Icons.Outlined.Home),
    SHIFTS("Ca chăm sóc", Icons.Outlined.MedicalServices),
    SCHEDULE("Lịch làm việc", Icons.Outlined.CalendarMonth),
    ACCOUNT("Tài khoản", Icons.Outlined.Person)
}

@Composable
fun CaregiverMainScreen(
    profileRepository: CaregiverProfileRepository,
    onOpenProfile: () -> Unit,
    onOpenPersonalInfo: () -> Unit,
    onOpenAreas: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    val chromeAccent = if (isSystemInDarkTheme()) CaregiverMintBg else CaregiverTealDark
    BackHandler(enabled = selectedTab != MainTab.HOME) { selectedTab = MainTab.HOME }

    AppScreenScaffold(
        title = selectedTab.label,
        actions = {
            IconButton(onClick = { showNotifications = true }) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Thông báo", tint = chromeAccent)
            }
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, textAlign = TextAlign.Center) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CaregiverTealDark,
                            selectedTextColor = chromeAccent,
                            indicatorColor = CaregiverMintBg
                        )
                    )
                }
            }
        }
    ) {
        when (selectedTab) {
            MainTab.HOME -> CaregiverOverview(
                repository = profileRepository,
                onOpenShifts = { selectedTab = MainTab.SHIFTS },
                onOpenSchedule = { selectedTab = MainTab.SCHEDULE },
                onOpenProfile = onOpenProfile
            )
            MainTab.SHIFTS -> EmptyStateView(
                title = "Chưa thể xem ca chăm sóc",
                description = "Tính năng ca chăm sóc chưa kết nối với hệ thống."
            )
            MainTab.SCHEDULE -> EmptyStateView(
                title = "Chưa thể xem lịch làm việc",
                description = "Tính năng lịch làm việc chưa kết nối với hệ thống."
            )
            MainTab.ACCOUNT -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(onClick = onOpenPersonalInfo, modifier = Modifier.fillMaxWidth()) {
                    ListItem(headlineContent = { Text("Thông tin cá nhân") })
                }
                Card(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("Hồ sơ của tôi") },
                        supportingContent = { Text("Xem và chỉnh sửa hồ sơ chuyên môn") },
                        leadingContent = { Icon(Icons.Outlined.Person, contentDescription = null) }
                    )
                }
                Card(onClick = onOpenAreas, modifier = Modifier.fillMaxWidth()) {
                    ListItem(headlineContent = { Text("Khu vực hoạt động") })
                }
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Text("Đăng xuất", modifier = Modifier.padding(start = 8.dp))
                }
            }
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

@Composable
private fun CaregiverOverview(
    repository: CaregiverProfileRepository,
    onOpenShifts: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenProfile: () -> Unit
) {
    var retryCount by rememberSaveable { mutableStateOf(0) }
    val profileState by produceState<UiState<CaregiverProfile?>>(UiState.Loading, repository, retryCount) {
        value = UiState.Loading
        value = repository.load().fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error(it.message ?: "Không thể tải hồ sơ.") }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CaregiverMintBg, CaregiverSkyBg)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(listOf(CaregiverTealDark, CaregiverTeal)),
                    shape = MaterialTheme.shapes.extraLarge
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                LocalDate.now().format(dashboardDateFormat),
                color = CaregiverMintBg,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Xin chào!",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = CaregiverTextDark),
            border = BorderStroke(1.dp, CaregiverInputBorder),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = CaregiverTeal)
                    Text("Xác minh hồ sơ", style = MaterialTheme.typography.titleMedium)
                }
                when (val state = profileState) {
                    UiState.Idle, UiState.Loading -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CaregiverTeal,
                            strokeWidth = 2.dp
                        )
                        Text("Đang tải trạng thái xác minh…", style = MaterialTheme.typography.bodyMedium)
                    }
                    is UiState.Error -> {
                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                        TextButton(
                            onClick = { retryCount++ },
                            colors = ButtonDefaults.textButtonColors(contentColor = CaregiverTealDark)
                        ) { Text("Thử lại") }
                    }
                    is UiState.Success -> {
                        val profile = state.data
                        Text(
                            if (profile == null) "Bạn chưa tạo hồ sơ chuyên môn"
                            else verificationStatusLabel(profile.verificationStatus),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (profile?.verificationStatus == "REJECTED") {
                            profile.rejectionReason?.takeIf { it.isNotBlank() }?.let { Text(it) }
                        }
                        if (profile == null) {
                            Button(
                                onClick = onOpenProfile,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CaregiverTeal,
                                    contentColor = Color.White
                                )
                            ) { Text("Tạo hồ sơ") }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Lối tắt",
                color = CaregiverTextDark,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            DashboardShortcut(MainTab.SHIFTS.label, MainTab.SHIFTS.icon, onOpenShifts)
            DashboardShortcut(MainTab.SCHEDULE.label, MainTab.SCHEDULE.icon, onOpenSchedule)
            DashboardShortcut("Hồ sơ của tôi", MainTab.ACCOUNT.icon, onOpenProfile)
        }
    }
}

@Composable
private fun DashboardShortcut(label: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = CaregiverTextDark),
        border = BorderStroke(1.dp, CaregiverInputBorder),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CaregiverTeal)
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = CaregiverTeal
            )
        }
    }
}
