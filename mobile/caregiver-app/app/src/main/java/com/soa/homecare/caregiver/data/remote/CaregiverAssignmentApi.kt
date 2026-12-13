package com.soa.homecare.caregiver.data.remote

import com.google.gson.annotations.SerializedName
import com.soa.homecare.caregiver.core.model.ApiResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

data class CaregiverAssignment(
    val id: Long,
    @SerializedName("assignment_status") val assignmentStatus: String,
    @SerializedName("booking_status") val bookingStatus: String,
    @SerializedName("service_name") val serviceName: String?,
    @SerializedName("scheduled_start") val scheduledStart: String,
    @SerializedName("scheduled_end") val scheduledEnd: String,
    val note: String?
)

data class ShiftProgressRequest(
    val status: String,
    @SerializedName("care_content") val careContent: String? = null,
    @SerializedName("health_condition") val healthCondition: String? = null,
    @SerializedName("caregiver_note") val caregiverNote: String? = null
)

interface CaregiverAssignmentApi {
    @GET("api/assignments")
    suspend fun list(): ApiResponse<List<CaregiverAssignment>>

    @PATCH("api/assignments/{id}/accept")
    suspend fun accept(@Path("id") id: Long, @Body body: Map<String, String> = emptyMap()): ApiResponse<CaregiverAssignment>

    @PATCH("api/assignments/{id}/reject")
    suspend fun reject(@Path("id") id: Long, @Body body: Map<String, String> = emptyMap()): ApiResponse<CaregiverAssignment>

    @PATCH("api/assignments/{id}/progress")
    suspend fun updateProgress(
        @Path("id") id: Long,
        @Body request: ShiftProgressRequest
    ): ApiResponse<CaregiverAssignment>
}
