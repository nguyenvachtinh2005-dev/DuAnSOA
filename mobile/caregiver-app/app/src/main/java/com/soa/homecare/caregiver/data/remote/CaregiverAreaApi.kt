package com.soa.homecare.caregiver.data.remote

import com.soa.homecare.caregiver.core.model.ApiResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

data class CaregiverArea(val id: Long, val province: String, val district: String?)
data class AreaRequest(val province: String, val district: String?)
data class AreaDeletion(val deleted: Boolean, val id: Long)

interface CaregiverAreaApi {
    @GET("api/caregivers/profiles/{profileId}/areas")
    suspend fun list(@Path("profileId") profileId: Long): ApiResponse<List<CaregiverArea>>

    @POST("api/caregivers/profiles/{profileId}/areas")
    suspend fun add(@Path("profileId") profileId: Long, @Body area: AreaRequest): ApiResponse<CaregiverArea>

    @PATCH("api/caregivers/areas/{id}")
    suspend fun update(@Path("id") id: Long, @Body area: AreaRequest): ApiResponse<CaregiverArea>

    @DELETE("api/caregivers/areas/{id}")
    suspend fun delete(@Path("id") id: Long): ApiResponse<AreaDeletion>
}
