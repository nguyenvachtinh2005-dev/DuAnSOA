package com.soa.homecare.customer.feature.profile.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.core.ui.components.ErrorBannerView
import com.soa.homecare.customer.core.ui.components.LoadingBox
import com.soa.homecare.customer.feature.booking.RecipientDirectoryStore
import com.soa.homecare.customer.feature.booking.fetchRecipientsSafe
import com.soa.homecare.customer.feature.profile.data.model.UserProfileDto
import kotlinx.coroutines.launch

private enum class ProfileSubView {
    OVERVIEW,
    EDIT,
    RELATIVES
}

private data class RelativeMeta(
    val phone: String = "",
    val relationship: String = ""
)

@Composable
fun ProfileOverviewScreen(
    viewModel: ProfileViewModel,
    currentTab: CustomerTab = CustomerTab.HOME,
    onTabSelected: (CustomerTab) -> Unit = {},
    onNavigateBack: () -> Unit,
    onNavigateHome: () -> Unit = onNavigateBack
) {
    val profileState by viewModel.profileState.collectAsState()
    val currentUserId = remember(profileState) {
        resolveUserIdFromProfile(profileState)
    }
    var subView by remember { mutableStateOf(ProfileSubView.OVERVIEW) }

    when (subView) {
        ProfileSubView.EDIT -> {
            EditProfileScreen(
                viewModel = viewModel,
                currentTab = currentTab,
                onTabSelected = onTabSelected,
                onProfileClick = { subView = ProfileSubView.OVERVIEW },
                onNavigateBack = {
                    subView = ProfileSubView.OVERVIEW
                    viewModel.loadProfile()
                }
            )
            return
        }

        ProfileSubView.RELATIVES -> {
            RelativesListSection(
                userId = currentUserId,
                currentTab = currentTab,
                onTabSelected = onTabSelected,
                onNavigateHome = onNavigateHome,
                onBackToOverview = { subView = ProfileSubView.OVERVIEW }
            )
            return
        }

        ProfileSubView.OVERVIEW -> Unit
    }

    CustomerLayout(
        currentTab = currentTab,
        onBrandClick = onNavigateHome,
        onProfileClick = { subView = ProfileSubView.OVERVIEW },
        onTabSelected = onTabSelected
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Thông tin cá nhân",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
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

            when (val state = profileState) {
                UiState.Idle, UiState.Loading -> LoadingBox()

                is UiState.Error -> {
                    ErrorBannerView(message = state.message)
                    Button(
                        onClick = { viewModel.loadProfile() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Thử lại")
                    }
                }

                is UiState.Success -> {
                    ProfileDetailsCard(profile = state.data)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { subView = ProfileSubView.EDIT },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Chỉnh sửa hồ sơ",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Chỉnh sửa hồ sơ")
            }

            OutlinedButton(
                onClick = { subView = ProfileSubView.RELATIVES },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = "Danh sách người thân",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Danh sách người thân")
            }

            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quay lại")
            }
        }
    }
}

@Composable
private fun ProfileDetailsCard(profile: UserProfileDto) {
    val displayPhone = (profile.phone ?: profile.phoneNumber).orEmpty().ifBlank { "Chưa cập nhật" }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.fullName.ifBlank { "Chưa cập nhật họ tên" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tài khoản khách hàng",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            ProfileInfoRow(label = "Số điện thoại", value = displayPhone)
            ProfileInfoRow(
                label = "Ngày sinh",
                value = profile.dateOfBirth.orEmpty().ifBlank { "Chưa cập nhật" }
            )
            ProfileInfoRow(
                label = "Giới tính",
                value = profile.gender.orEmpty().ifBlank { "Chưa cập nhật" }
            )
            if (!profile.avatarUrl.isNullOrBlank()) {
                ProfileInfoRow(
                    label = "Ảnh đại diện",
                    value = profile.avatarUrl.orEmpty()
                )
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun resolveUserIdFromProfile(state: UiState<UserProfileDto>): Long {
    val profile = (state as? UiState.Success)?.data ?: return 1L
    return runCatching {
        val field = profile.javaClass.declaredFields.firstOrNull {
            it.name in setOf("userId", "user_id", "id")
        } ?: return@runCatching 1L
        field.isAccessible = true
        when (val v = field.get(profile)) {
            is Number -> v.toLong().takeIf { it > 0L } ?: 1L
            is String -> v.toLongOrNull()?.takeIf { it > 0L } ?: 1L
            else -> 1L
        }
    }.getOrDefault(1L)
}

private fun readFieldValue(target: Any, names: Set<String>): String {
    return runCatching {
        val field = target.javaClass.declaredFields.firstOrNull { it.name in names } ?: return@runCatching ""
        field.isAccessible = true
        (field.get(target) as? String)?.trim().orEmpty()
    }.getOrDefault("")
}

@Composable
private fun RelativesListSection(
    userId: Long,
    currentTab: CustomerTab,
    onTabSelected: (CustomerTab) -> Unit,
    onNavigateHome: () -> Unit,
    onBackToOverview: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val recipients = RecipientDirectoryStore.recipients
    val relativeMetaMap = remember { mutableStateMapOf<String, RelativeMeta>() }

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("") }
    var medicalNotes by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        fetchRecipientsSafe(userId)
    }

    CustomerLayout(
        currentTab = currentTab,
        onBrandClick = onNavigateHome,
        onProfileClick = onBackToOverview,
        onTabSelected = onTabSelected
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Danh sách người thân",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Trang chủ",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onNavigateHome() }
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Thêm người được chăm sóc có sẵn",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; feedback = null },
                        label = { Text("Họ và tên *") },
                        singleLine = true,
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; feedback = null },
                        label = { Text("Số điện thoại") },
                        singleLine = true,
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = relationship,
                        onValueChange = { relationship = it; feedback = null },
                        label = { Text("Mối quan hệ (VD: Mẹ, Bố, Ông...)") },
                        singleLine = true,
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = medicalNotes,
                        onValueChange = { medicalNotes = it; feedback = null },
                        label = { Text("Ghi chú sức khỏe") },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val cleanName = fullName.trim()
                            if (cleanName.isEmpty()) {
                                isErrorFeedback = true
                                feedback = "Vui lòng nhập họ và tên người thân"
                                return@Button
                            }
                            val cleanPhone = phone.trim()
                            val cleanRelation = relationship.trim().ifEmpty { "Người thân" }
                            val cleanNotes = medicalNotes.trim()

                            scope.launch {
                                isSaving = true
                                feedback = null
                                isErrorFeedback = false

                                val result = RecipientDirectoryStore.createRecipientOnServer(
                                    userId = userId,
                                    fullName = cleanName,
                                    phone = cleanPhone,
                                    relationship = cleanRelation,
                                    medicalNotes = cleanNotes
                                )

                                isSaving = false
                                result
                                    .onSuccess { saved ->
                                        val key = saved.fullName.trim().lowercase()
                                        relativeMetaMap[key] = RelativeMeta(
                                            phone = saved.phone?.trim().orEmpty().ifEmpty { cleanPhone },
                                            relationship = saved.relationship?.trim().orEmpty().ifEmpty { cleanRelation }
                                        )
                                        fullName = ""
                                        phone = ""
                                        relationship = ""
                                        medicalNotes = ""
                                        isErrorFeedback = false
                                        feedback = "Đã lưu \"${saved.fullName}\" "
                                    }
                                    .onFailure { err ->
                                        isErrorFeedback = true
                                        feedback = "Lỗi lưu DB: ${err.message ?: "Không kết nối được máy chủ"}"
                                    }
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang lưu...")
                        } else {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lưu người thân")
                        }
                    }
                    if (feedback != null) {
                        Text(
                            text = feedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isErrorFeedback) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }

            if (recipients.isEmpty()) {
                Text(
                    text = "Chưa có người thân nào trong danh sách.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                recipients.forEach { item ->
                    val key = item.fullName.trim().lowercase()
                    val meta = relativeMetaMap[key]

                    val emergencyPhone = readFieldValue(
                        target = item,
                        names = setOf("emergencyContactPhone", "emergency_contact_phone")
                    )

                    val phoneDisplay = meta?.phone?.takeIf { it.isNotEmpty() }
                        ?: item.phone?.trim()?.takeIf { it.isNotEmpty() }
                        ?: emergencyPhone.takeIf { it.isNotEmpty() }
                        ?: "Chưa cập nhật"

                    val itemRelationship = readFieldValue(
                        target = item,
                        names = setOf("relationship", "relation", "kinship")
                    )

                    val relationDisplay = item.relationship?.trim()?.takeIf { it.isNotEmpty() }
                        ?: meta?.relationship?.takeIf { it.isNotEmpty() }
                        ?: itemRelationship.takeIf { it.isNotEmpty() }
                        ?: "Chưa cập nhật"

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.fullName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "SĐT: $phoneDisplay • MQH: $relationDisplay",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onBackToOverview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quay lại hồ sơ")
            }
        }
    }
}