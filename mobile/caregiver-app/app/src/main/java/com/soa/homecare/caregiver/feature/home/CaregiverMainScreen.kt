package com.soa.homecare.caregiver.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.core.model.CaregiverHomeOverview
import com.soa.homecare.caregiver.core.model.CaregiverProfileSummary
import com.soa.homecare.caregiver.core.model.CaregiverBookingSummary
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.core.ui.components.CaregiverLayout
import com.soa.homecare.caregiver.core.ui.components.CaregiverTab
import com.soa.homecare.caregiver.core.ui.components.EmptyStateView
import com.soa.homecare.caregiver.ui.theme.CaregiverBorder
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimary
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft
import com.soa.homecare.caregiver.ui.theme.CaregiverSkySoft
import com.soa.homecare.caregiver.ui.theme.CaregiverTextPrimary
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CaregiverEarnings(val todayVnd: Long, val thisWeekVnd: Long)

private val dashboardDateFormat = DateTimeFormatter.ofPattern(
    "EEEE, d 'tháng' M, yyyy",
    Locale.forLanguageTag("vi-VN")
)

@Composable
fun CaregiverMainScreen(
    profileRepository: CaregiverProfileRepository? = null,
    onOpenProfile: () -> Unit = {},
    earnings: CaregiverEarnings? = null,
    onLogout: () -> Unit = {}
) {
    var currentTab by rememberSaveable { mutableStateOf(CaregiverTab.HOME) }

    var retry by remember { mutableIntStateOf(0) }
    val dashboardState by produceState<UiState<CaregiverHomeOverview>>(UiState.Loading, profileRepository, retry) {
        value = UiState.Loading
        value = profileRepository?.load()?.fold(
            onSuccess = { profile ->
                UiState.Success(CaregiverHomeOverview(profile = profile?.let {
                    CaregiverProfileSummary(it.qualification.orEmpty(), it.experienceYears.toInt(),
                        it.licenseNumber.orEmpty(), it.verificationStatus.orEmpty(), it.rejectionReason)
                }))
            },
            onFailure = { UiState.Error(it.message ?: "Không thể tải hồ sơ.") }
        ) ?: UiState.Success(CaregiverHomeOverview())
    }

    CaregiverLayout(
        currentTab = currentTab,
        onTabSelected = { currentTab = it }
    ) {
        when (currentTab) {
            CaregiverTab.HOME -> CaregiverOverviewContent(
                dashboardState = dashboardState,
                onRetry = { retry++ },
                onOpenProfile = onOpenProfile
            )

            CaregiverTab.SHIFTS -> EmptyStateView(
                title = "Chưa thể xem ca chăm sóc",
                description = "Chưa có dữ liệu từ hệ thống."
            )

            CaregiverTab.SCHEDULE -> EmptyStateView(
                title = "Chưa thể xem lịch làm việc",
                description = "Chưa có dữ liệu từ hệ thống."
            )

            CaregiverTab.EARNINGS -> Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val format = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")) }
                for ((period, amount) in listOf("Hôm nay" to earnings?.todayVnd, "Tuần này" to earnings?.thisWeekVnd)) {
                    Card(Modifier.fillMaxWidth()) {
                        if (amount == null) {
                            EmptyStateView(title = period, description = "Chưa có dữ liệu thu nhập từ hệ thống.")
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(period, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${format.format(amount)} ₫",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CaregiverPrimary
                                )
                            }
                        }
                    }
                }
            }

            CaregiverTab.ACCOUNT -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("Hồ sơ của tôi") },
                        supportingContent = { Text("Xem hồ sơ chuyên môn") },
                        leadingContent = { Icon(Icons.Outlined.Person, contentDescription = null) }
                    )
                }
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Text("Đăng xuất", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun CaregiverOverviewContent(
    dashboardState: UiState<CaregiverHomeOverview>,
    onRetry: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val dashboard = (dashboardState as? UiState.Success)?.data
    val greeting = dashboard?.accountHolderName
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { "Xin chào, $it!" }
        ?: "Xin chào!"
    val profileState: UiState<CaregiverProfileSummary?> = when (dashboardState) {
        UiState.Idle -> UiState.Idle
        UiState.Loading -> UiState.Loading
        is UiState.Error -> UiState.Error(dashboardState.message)
        is UiState.Success -> UiState.Success(dashboardState.data.profile)
    }
    val featuredBooking: CaregiverBookingSummary? = dashboard?.featuredBooking

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CaregiverPrimarySoft, CaregiverSkySoft)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(listOf(CaregiverDark, CaregiverPrimary)),
                    shape = MaterialTheme.shapes.extraLarge
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = LocalDate.now().format(dashboardDateFormat),
                color = CaregiverPrimarySoft,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = greeting,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White,
                contentColor = CaregiverTextPrimary
            ),
            border = BorderStroke(1.dp, CaregiverBorder),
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
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = CaregiverPrimary)
                    Text("Xác minh hồ sơ", style = MaterialTheme.typography.titleMedium)
                }

                when (profileState) {
                    UiState.Idle, UiState.Loading -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CaregiverPrimary,
                            strokeWidth = 2.dp
                        )
                        Text("Đang tải trạng thái xác minh…", style = MaterialTheme.typography.bodyMedium)
                    }

                    is UiState.Error -> {
                        Text(profileState.message, style = MaterialTheme.typography.bodyMedium)
                        TextButton(
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColors(contentColor = CaregiverDark)
                        ) {
                            Text("Thử lại")
                        }
                    }

                    is UiState.Success -> {
                        val profile = profileState.data
                        if (profile == null) {
                            Text(
                                text = "Chưa có hồ sơ chuyên môn",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(
                                onClick = onOpenProfile,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CaregiverPrimary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Tạo hồ sơ")
                            }
                        } else {
                            Text(
                                text = statusLabel(profile.verificationStatus),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${profile.qualification} • ${profile.experienceYears} năm kinh nghiệm",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (profile.verificationStatus == "REJECTED" && !profile.rejectionReason.isNullOrBlank()) {
                                Text(profile.rejectionReason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        if (featuredBooking != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White,
                    contentColor = CaregiverTextPrimary
                ),
                border = BorderStroke(1.dp, CaregiverBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Assignment, contentDescription = null, tint = CaregiverPrimary)
                        Text(
                            text = if (featuredBooking.isCurrent) "Đơn đang làm" else "Đơn gần nhất",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = featuredBooking.serviceName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = featuredBooking.timeRangeLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = bookingStatusLabel(featuredBooking.status),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun statusLabel(status: String): String = when (status.uppercase()) {
    "APPROVED" -> "Đã xác minh"
    "PENDING" -> "Đang chờ duyệt"
    "REJECTED" -> "Bị từ chối"
    else -> status
}

private fun bookingStatusLabel(status: String): String = when (status.uppercase()) {
    "IN_PROGRESS" -> "Đang thực hiện"
    "CONFIRMED" -> "Đã xác nhận"
    "COMPLETED" -> "Đã hoàn thành"
    "CANCELLED" -> "Đã hủy"
    "PENDING" -> "Chờ xác nhận"
    else -> status
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CaregiverMainScreenPreview() {
    CaregiverDashboardTheme {
        CaregiverMainScreen()
    }
}
