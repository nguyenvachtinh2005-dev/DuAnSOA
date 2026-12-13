package com.soa.homecare.customer.feature.booking.data.remote

import com.soa.homecare.customer.core.model.ApiResponse
import com.soa.homecare.customer.feature.booking.data.model.*
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface BookingApiService {
    @GET("api/v1/services")
    suspend fun getActiveServices(): ApiResponse<List<CareServiceDto>>

    @POST("api/v1/bookings/estimate")
    suspend fun estimatePrice(@Body request: EstimatePriceRequest): ApiResponse<EstimatePriceResponse>

    @POST("api/v1/bookings")
    suspend fun createBooking(@Body request: CreateBookingRequest): ApiResponse<BookingResponse>
}