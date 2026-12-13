package com.soa.homecare.caregiver.data.remote

import com.google.gson.annotations.SerializedName
import com.soa.homecare.caregiver.core.model.ApiResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class WorkSchedule(
    val id: Long,
    @SerializedName("work_date") val date: String,
    @SerializedName("start_time") val start: String,
    @SerializedName("end_time") val end: String,
    @SerializedName("schedule_status") val status: String,
    val note: String?
)

data class ScheduleRequest(
    @SerializedName("work_date") val date: String,
    @SerializedName("start_time") val start: String,
    @SerializedName("end_time") val end: String,
    @SerializedName("schedule_status") val status: String,
    val note: String?
)

interface CaregiverScheduleApi {
    @GET("api/schedules")
    suspend fun list(): ApiResponse<List<WorkSchedule>>

    @POST("api/schedules")
    suspend fun create(@Body request: ScheduleRequest): ApiResponse<WorkSchedule>

    @PUT("api/schedules/{id}")
    suspend fun update(@Path("id") id: Long, @Body request: ScheduleRequest): ApiResponse<WorkSchedule>
}
