package com.soa.homecare.customer.feature.booking.data.repository

import com.soa.homecare.customer.feature.booking.data.model.*
import com.soa.homecare.customer.feature.booking.data.remote.BookingApiService

class BookingRepository(private val api: BookingApiService) {

    // Danh sách 7 dịch vụ chuẩn theo FR-02 trong Báo cáo dự án SOA
    private val defaultSoaServices = listOf(
        CareServiceDto(
            id = "SRV_01",
            name = "Chăm sóc người cao tuổi",
            description = "Hỗ trợ sinh hoạt, ăn uống, vệ sinh cá nhân, vận động và trò chuyện",
            pricePerHour = 80000.0
        ),
        CareServiceDto(
            id = "SRV_02",
            name = "Chăm sóc người bệnh tại nhà",
            description = "Hỗ trợ sinh hoạt, theo dõi tình trạng theo hướng dẫn chăm sóc và hỗ trợ nhu cầu hằng ngày",
            pricePerHour = 100000.0
        ),
        CareServiceDto(
            id = "SRV_03",
            name = "Chăm sóc người sau khi xuất viện",
            description = "Hỗ trợ ăn uống, nghỉ ngơi, di chuyển, sinh hoạt và nhắc lịch tái khám theo hướng dẫn",
            pricePerHour = 110000.0
        ),
        CareServiceDto(
            id = "SRV_04",
            name = "Chăm sóc mẹ và bé sau sinh",
            description = "Hỗ trợ sinh hoạt cho mẹ, chăm sóc bé và các công việc hằng ngày phù hợp chuyên môn",
            pricePerHour = 120000.0
        ),
        CareServiceDto(
            id = "SRV_05",
            name = "Chăm sóc người khuyết tật",
            description = "Hỗ trợ di chuyển, sinh hoạt cá nhân và các nhu cầu chăm sóc phù hợp",
            pricePerHour = 95000.0
        ),
        CareServiceDto(
            id = "SRV_06",
            name = "Hỗ trợ phục hồi chức năng tại nhà",
            description = "Thực hiện các hoạt động phục hồi chức năng theo chỉ định bởi nhân viên có chuyên môn",
            pricePerHour = 150000.0
        ),
        CareServiceDto(
            id = "SRV_07",
            name = "Chăm sóc và hỗ trợ sinh hoạt hằng ngày",
            description = "Hỗ trợ tắm rửa, thay quần áo, chuẩn bị bữa ăn, dọn dẹp cơ bản và nhu cầu sinh hoạt",
            pricePerHour = 70000.0
        )
    )

    suspend fun getActiveServices(): Result<List<CareServiceDto>> = try {
        val response = api.getActiveServices()
        val list = response.data
        if (!list.isNullOrEmpty()) {
            Result.success(list)
        } else {
            Result.success(defaultSoaServices)
        }
    } catch (e: Exception) {
        // Fallback về 7 dịch vụ chuẩn từ báo cáo SOA nếu chưa bật Backend
        Result.success(defaultSoaServices)
    }

    suspend fun estimatePrice(request: EstimatePriceRequest): Result<EstimatePriceResponse> = try {
        val response = api.estimatePrice(request)
        if (response.data != null) {
            Result.success(response.data)
        } else {
            Result.success(calculateLocalEstimate(request))
        }
    } catch (e: Exception) {
        Result.success(calculateLocalEstimate(request))
    }

    private fun calculateLocalEstimate(request: EstimatePriceRequest): EstimatePriceResponse {
        val service = defaultSoaServices.find { it.id == request.serviceId }
        val unitPrice = service?.pricePerHour ?: 80000.0
        val basePrice = unitPrice * request.durationHours
        val surcharge = 15000.0 // Phụ phí di chuyển khu vực mặc định (FR-04/FR-05)
        return EstimatePriceResponse(
            basePrice = basePrice,
            travelSurcharge = surcharge,
            totalEstimatedPrice = basePrice + surcharge
        )
    }

    suspend fun createBooking(request: CreateBookingRequest): Result<BookingResponse> = try {
        val response = api.createBooking(request)
        if (response.data != null) {
            Result.success(response.data)
        } else {
            Result.failure(Exception(response.message ?: "Không thể tạo yêu cầu đặt lịch"))
        }
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Lỗi kết nối máy chủ khi tạo đặt lịch"))
    }
}