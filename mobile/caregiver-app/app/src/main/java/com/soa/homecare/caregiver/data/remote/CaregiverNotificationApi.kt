package com.soa.homecare.caregiver.data.remote

import com.google.gson.annotations.SerializedName
import com.soa.homecare.caregiver.core.model.ApiResponse
import retrofit2.http.GET
import retrofit2.http.Query

data class CaregiverNotification(
    val id: Long,
    val title: String,
    val message: String,
    @SerializedName("created_at") val createdAt: String
)

interface CaregiverNotificationApi {
    @GET("api/notifications")
    suspend fun list(
        @Query("limit") limit: Int,
        @Query("before") before: Long? = null
    ): ApiResponse<List<CaregiverNotification>>
}
