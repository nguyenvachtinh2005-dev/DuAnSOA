package com.soa.homecare.customer.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.model.CategoryDto
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.core.ui.components.ErrorBannerView
import com.soa.homecare.customer.core.ui.components.LoadingBox
import com.soa.homecare.customer.ui.theme.AppDimens
import com.soa.homecare.customer.ui.theme.HomeCareDotInactive

@Composable
fun CustomerDashboardScreen(
    uiState: UiState<List<CategoryDto>> = UiState.Loading,
    selectedTab: CustomerTab = CustomerTab.HOME,
    onRetry: () -> Unit = {},
    onCategoryClick: (CategoryDto) -> Unit = {},
    onTabSelected: (CustomerTab) -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    CustomerLayout(
        currentTab = selectedTab,
        onBrandClick = { onTabSelected(CustomerTab.HOME) },
        onProfileClick = onProfileClick,
        onTabSelected = onTabSelected
    ) {
        when (uiState) {
            is UiState.Idle,
            is UiState.Loading -> {
                LoadingBox(message = "Đang tải danh mục dịch vụ...")
            }

            is UiState.Error -> {
                ErrorBannerView(
                    message = uiState.message,
                    onRetry = onRetry
                )
            }

            is UiState.Success -> {
                DashboardContent(
                    categories = uiState.data,
                    onCategoryClick = onCategoryClick
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    categories: List<CategoryDto>,
    onCategoryClick: (CategoryDto) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val firstPageItems = categories.take(10)
    val rows = firstPageItems.chunked(5)
    val featuredItems = categories.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(AppDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardRadius),
            color = colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = AppDimens.CardPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowItems.forEach { item ->
                            CategoryTile(
                                category = item,
                                onClick = { onCategoryClick(item) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(5 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (rowIndex < rows.lastIndex) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary)
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(HomeCareDotInactive)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickInfoCard(
                label = "Danh mục",
                value = "${categories.size} dịch vụ",
                modifier = Modifier.weight(1f)
            )
            QuickInfoCard(
                label = "Hỗ trợ",
                value = "Tại nhà 24/7",
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDimens.CardRadius),
            color = colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Danh mục dịch vụ",
                        style = typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Home Care",
                            style = typography.labelSmall,
                            color = colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                featuredItems.forEach { item ->
                    val subtitle = item.description.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(AppDimens.SubCardRadius))
                            .border(
                                1.dp,
                                colorScheme.outlineVariant,
                                RoundedCornerShape(AppDimens.SubCardRadius)
                            )
                            .background(colorScheme.surfaceVariant)
                            .clickable { onCategoryClick(item) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(item.name),
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.name,
                                    style = typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorScheme.primary)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Xem",
                                style = typography.labelMedium,
                                color = colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: CategoryDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(AppDimens.TileIconBoxSize)
                .clip(RoundedCornerShape(AppDimens.TileIconRadius))
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(category.name),
                contentDescription = category.name,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            color = colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickInfoCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(AppDimens.TileIconRadius),
        color = colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppDimens.CardPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )
        }
    }
}

private fun categoryIcon(name: String): ImageVector = when {
    name.contains("y tế", ignoreCase = true) ||
            name.contains("bệnh", ignoreCase = true) -> Icons.Filled.MedicalServices
    name.contains("già", ignoreCase = true) ||
            name.contains("cao tuổi", ignoreCase = true) -> Icons.Filled.VolunteerActivism
    name.contains("sức khỏe", ignoreCase = true) -> Icons.Filled.HealthAndSafety
    else -> Icons.Filled.Home
}

@Preview(
    name = "Dashboard - Success",
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun CustomerDashboardScreenPreview() {
    CustomerDashboardScreen(
        uiState = UiState.Success(
            listOf(
                CategoryDto(
                    id = 1L,
                    name = "Chăm sóc người cao tuổi",
                    description = "Hỗ trợ sinh hoạt và theo dõi tại nhà",
                    isActive = true
                )
            )
        ),
        selectedTab = CustomerTab.HOME
    )
}