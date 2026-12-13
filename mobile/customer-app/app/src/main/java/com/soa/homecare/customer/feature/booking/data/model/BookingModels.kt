package com.soa.homecare.customer.feature.booking.data.model

data class CareServiceDto(
    val id: String,
    val name: String,
    val description: String,
    val pricePerHour: Double
)

data class EstimatePriceRequest(
    val serviceId: String,
    val address: String,
    val durationHours: Int
)

data class EstimatePriceResponse(
    val basePrice: Double,
    val travelSurcharge: Double,
    val totalEstimatedPrice: Double
)

data class CreateBookingRequest(
    val serviceId: String,
    val bookingType: String,      // "ONCE" hoặc "RECURRING"
    val patientName: String,
    val patientPhone: String,
    val address: String,
    val startTimeIso: String,     // Định dạng ISO: "2026-12-15T08:00:00"
    val durationHours: Int,       // 3, 6, 9
    val specialNotes: String?
)

data class BookingResponse(
    val bookingId: String,
    val status: String,           // "PENDING_DISPATCH"
    val totalEstimatedPrice: Double
)