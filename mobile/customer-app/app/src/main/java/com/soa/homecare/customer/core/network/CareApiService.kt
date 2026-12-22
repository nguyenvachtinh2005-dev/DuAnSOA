package com.soa.homecare.customer.core.network

import com.soa.homecare.customer.core.model.ApiResponse
import com.soa.homecare.customer.core.model.CareServiceDto
import com.soa.homecare.customer.core.model.CategoryDto
import retrofit2.http.GET
import retrofit2.http.Path

interface CareApiService {
    @GET("api/care/categories")
    suspend fun getCategories(): ApiResponse<List<CategoryDto>>

    @GET("api/care/services")
    suspend fun getServices(): ApiResponse<List<CareServiceDto>>

    @GET("api/care/categories/{categoryId}/services")
    suspend fun getServicesByCategory(
        @Path("categoryId") categoryId: Long
    ): ApiResponse<List<CareServiceDto>>
}