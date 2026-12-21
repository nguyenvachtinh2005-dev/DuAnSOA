package com.soa.homecare.customer.feature.activity

import com.soa.homecare.customer.feature.booking.ServiceBookingDraft

enum class ActivityFilter(val label: String) {
    ALL("Tất cả"),
    PENDING_PAYMENT("Chờ thanh toán"),
    CONFIRMED("Đã xác nhận"),
    IN_PROGRESS("Đang thực hiện"),
    COMPLETED("Hoàn tất")
}

data class ActivityBookingItem(
    val id: String,
    val serviceName: String,
    val optionTitle: String,
    val timeSlot: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val note: String,
    val estimatedCost: Long,
    val status: String
)

fun ServiceBookingDraft.toActivityItem(
    id: String = "ACT-${System.currentTimeMillis()}"
): ActivityBookingItem {
    return ActivityBookingItem(
        id = id,
        serviceName = serviceName,
        optionTitle = optionTitle,
        timeSlot = timeSlot,
        recipientName = recipientName,
        address = address,
        startDateTime = startDateTime,
        note = note,
        estimatedCost = estimatedCost,
        status = status.ifBlank { "Chờ thanh toán" }
    )
}

fun defaultActivityItems(): List<ActivityBookingItem> {
    return listOf(
        ActivityBookingItem(
            id = "ACT-20261215-01",
            serviceName = "Theo dõi sức khỏe",
            optionTitle = "Kiểm tra & theo dõi chỉ số cơ bản tại nhà",
            timeSlot = "Buổi sáng (08:00)",
            recipientName = "Trần Văn Minh",
            address = "142 Nguyễn Huệ, TP. Quy Nhơn",
            startDateTime = "2026-12-15 08:00",
            note = "Đo huyết áp và đường huyết buổi sáng",
            estimatedCost = 180_000L,
            status = "Chờ thanh toán"
        ),
        ActivityBookingItem(
            id = "ACT-20261212-02",
            serviceName = "Chăm sóc điều dưỡng",
            optionTitle = "Chăm sóc & thay băng theo chỉ định",
            timeSlot = "Buổi chiều (14:00)",
            recipientName = "Lê Thị Hoa",
            address = "58 Lê Lợi, TP. Quy Nhơn",
            startDateTime = "2026-12-12 14:00",
            note = "Mang theo bộ dụng cụ thay băng vô khuẩn",
            estimatedCost = 250_000L,
            status = "Đã xác nhận"
        ),
        ActivityBookingItem(
            id = "ACT-20261205-03",
            serviceName = "Vật lý trị liệu",
            optionTitle = "Phục hồi vận động tại nhà",
            timeSlot = "Buổi sáng (08:00)",
            recipientName = "Phạm Quốc Hưng",
            address = "210 Trần Hưng Đạo, TP. Quy Nhơn",
            startDateTime = "2026-12-05 08:00",
            note = "Tập phục hồi khớp gối sau chấn thương",
            estimatedCost = 300_000L,
            status = "Hoàn tất"
        )
    )
}