package com.soa.homecare.customer.feature.booking.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.feature.booking.data.model.*
import com.soa.homecare.customer.feature.booking.data.repository.BookingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class BookingViewModel(private val repository: BookingRepository) : ViewModel() {

    private val _servicesState = MutableStateFlow<UiState<List<CareServiceDto>>>(UiState.Idle)
    val servicesState: StateFlow<UiState<List<CareServiceDto>>> = _servicesState.asStateFlow()

    private val _estimateState = MutableStateFlow<UiState<EstimatePriceResponse>>(UiState.Idle)
    val estimateState: StateFlow<UiState<EstimatePriceResponse>> = _estimateState.asStateFlow()

    private val _createBookingState = MutableStateFlow<UiState<BookingResponse>>(UiState.Idle)
    val createBookingState: StateFlow<UiState<BookingResponse>> = _createBookingState.asStateFlow()

    init {
        loadServices()
    }

    fun loadServices() {
        viewModelScope.launch {
            _servicesState.value = UiState.Loading
            repository.getActiveServices()
                .onSuccess { _servicesState.value = UiState.Success(it) }
                .onFailure { _servicesState.value = UiState.Error(it.message ?: "Lỗi tải dịch vụ") }
        }
    }

    fun calculateEstimate(serviceId: String, address: String, durationHours: Int) {
        if (serviceId.isBlank() || address.isBlank()) {
            _estimateState.value = UiState.Error("Vui lòng chọn dịch vụ và nhập địa chỉ trước khi tính phí")
            return
        }
        viewModelScope.launch {
            _estimateState.value = UiState.Loading
            repository.estimatePrice(EstimatePriceRequest(serviceId, address.trim(), durationHours))
                .onSuccess { _estimateState.value = UiState.Success(it) }
                .onFailure { _estimateState.value = UiState.Error(it.message ?: "Địa chỉ ngoài khu vực phục vụ") }
        }
    }

    fun createBooking(
        serviceId: String,
        isRecurring: Boolean,
        patientName: String,
        patientPhone: String,
        address: String,
        startDateTime: LocalDateTime,
        durationHours: Int,
        specialNotes: String
    ) {
        if (serviceId.isBlank() || patientName.isBlank() || patientPhone.isBlank() || address.isBlank()) {
            _createBookingState.value = UiState.Error("Vui lòng nhập đầy đủ thông tin bắt buộc (*)")
            return
        }

        val minutesDiff = Duration.between(LocalDateTime.now(), startDateTime).toMinutes()
        if (minutesDiff < 180) {
            _createBookingState.value = UiState.Error("Thời gian bắt đầu phải cách hiện tại tối thiểu 3 giờ")
            return
        }

        viewModelScope.launch {
            _createBookingState.value = UiState.Loading
            val request = CreateBookingRequest(
                serviceId = serviceId,
                bookingType = if (isRecurring) "RECURRING" else "ONCE",
                patientName = patientName.trim(),
                patientPhone = patientPhone.trim(),
                address = address.trim(),
                startTimeIso = startDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                durationHours = durationHours,
                specialNotes = specialNotes.trim().ifBlank { null }
            )
            repository.createBooking(request)
                .onSuccess { _createBookingState.value = UiState.Success(it) }
                .onFailure { _createBookingState.value = UiState.Error(it.message ?: "Đặt lịch thất bại") }
        }
    }
}