package com.soa.homecare.customer.feature.profile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.core.ui.components.ErrorBannerView
import com.soa.homecare.customer.core.ui.components.LoadingBox

@Composable
fun EditProfileScreen(
    viewModel: ProfileViewModel,
    currentTab: CustomerTab = CustomerTab.HOME,
    onTabSelected: (CustomerTab) -> Unit = {},
    onProfileClick: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf("") }
    var isFormFilled by remember { mutableStateOf(false) }

    LaunchedEffect(profileState) {
        if (profileState is UiState.Success && !isFormFilled) {
            val user = (profileState as UiState.Success).data
            fullName = user.fullName
            phone = (user.phone ?: user.phoneNumber).orEmpty()
            dateOfBirth = user.dateOfBirth.orEmpty()
            gender = user.gender.orEmpty()
            avatarUrl = user.avatarUrl.orEmpty()
            isFormFilled = true
        }
    }

    CustomerLayout(
        currentTab = currentTab,
        onBrandClick = onNavigateBack,
        onProfileClick = onProfileClick,
        onTabSelected = onTabSelected
    ) {
        when (val state = profileState) {
            is UiState.Loading -> LoadingBox()
            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chỉnh sửa thông tin cá nhân",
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
                                .clickable { onNavigateBack() }
                        )
                    }
                    ErrorBannerView(message = state.message)
                    Button(
                        onClick = { viewModel.loadProfile() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Thử lại")
                    }
                }
            }
            is UiState.Success -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chỉnh sửa thông tin cá nhân",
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
                                .clickable { onNavigateBack() }
                        )
                    }

                    if (updateState is UiState.Error) {
                        ErrorBannerView(message = (updateState as UiState.Error).message)
                    }

                    if (updateState is UiState.Success) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (updateState as UiState.Success).data,
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Họ và tên *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Số điện thoại *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = dateOfBirth,
                        onValueChange = { dateOfBirth = it },
                        label = { Text("Ngày sinh (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = gender,
                        onValueChange = { gender = it },
                        label = { Text("Giới tính (MALE / FEMALE / OTHER)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = avatarUrl,
                        onValueChange = { avatarUrl = it },
                        label = { Text("Link ảnh đại diện (tùy chọn)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            viewModel.updateProfile(
                                fullName = fullName,
                                phone = phone,
                                dateOfBirth = dateOfBirth,
                                gender = gender,
                                avatarUrl = avatarUrl
                            )
                        },
                        enabled = updateState !is UiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (updateState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Lưu thông tin")
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}