package com.soa.homecare.customer.feature.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Elderly
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.ui.graphics.vector.ImageVector

data class ServiceCategory(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val icon: ImageVector = Icons.Outlined.FavoriteBorder
)

val defaultServiceCategories = listOf(
    ServiceCategory("elderly-care", "Chăm sóc người cao tuổi", "Đồng hành và hỗ trợ sinh hoạt", Icons.Outlined.Elderly),
    ServiceCategory("home-nursing", "Điều dưỡng tại nhà", "Hỗ trợ y tế định kỳ & theo ca", Icons.Outlined.MedicalServices),
    ServiceCategory("physiotherapy", "Vật lý trị liệu", "Phục hồi chức năng tại nhà", Icons.Outlined.SelfImprovement),
    ServiceCategory("post-surgery", "Chăm sóc sau mổ", "Theo dõi và chăm sóc hậu phẫu", Icons.Outlined.HealthAndSafety),
    ServiceCategory("mother-baby", "Mẹ và bé", "Chăm sóc sau sinh và trẻ nhỏ", Icons.Outlined.ChildCare),
    ServiceCategory("companion", "Đồng hành & hỗ trợ", "Đưa đón và hỗ trợ hằng ngày", Icons.Outlined.SupportAgent),
    ServiceCategory("health-check", "Theo dõi sức khỏe", "Đo chỉ số và báo cáo định kỳ", Icons.Outlined.FavoriteBorder),
    ServiceCategory("medication", "Hỗ trợ dùng thuốc", "Nhắc lịch và tuân thủ điều trị", Icons.Outlined.Medication),
    ServiceCategory("nutrition", "Dinh dưỡng & bữa ăn", "Thực đơn phù hợp thể trạng", Icons.Outlined.Restaurant),
    ServiceCategory("emergency-support", "Hỗ trợ khẩn cấp", "Kết nối nhanh khi cần gấp", Icons.Outlined.Emergency)
)