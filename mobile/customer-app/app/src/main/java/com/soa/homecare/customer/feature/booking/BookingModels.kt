package com.soa.homecare.customer.feature.booking

import java.text.NumberFormat
import java.util.Locale

data class ServiceBookingDraft(
    val serviceName: String,
    val optionTitle: String,
    val timeSlot: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val note: String,
    val estimatedCost: Long,
    val status: String = "Chờ thanh toán"
)

data class ServiceOptionItem(
    val title: String,
    val detail: String,
    val basePrice: Long
)

fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    return "${formatter.format(amount)}đ"
}