package com.soa.homecare.caregiver

import com.soa.homecare.caregiver.data.remote.CaregiverScheduleApi
import com.soa.homecare.caregiver.data.remote.ScheduleRequest
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ScheduleTest {
    @Test fun registerAvailabilityForCurrentSession() {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
            check(request.method == "POST" && request.url.encodedPath == "/api/schedules")
            check("caregiver_id" !in body && "AVAILABLE" in body && "work_date" in body)
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(201).message("Created")
                .body("""{"success":true,"data":$body}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("https://example.org/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build().create(CaregiverScheduleApi::class.java)
        val slot = ScheduleRequest("2027-01-01", "09:00", "12:00", "AVAILABLE", null)
        assertEquals(slot.date, runBlocking { api.create(slot) }.data?.date)
    }
}
