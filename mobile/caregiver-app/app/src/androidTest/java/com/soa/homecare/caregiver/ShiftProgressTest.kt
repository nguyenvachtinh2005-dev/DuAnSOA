package com.soa.homecare.caregiver

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import java.io.File
import okio.Buffer
import org.json.JSONObject
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.core.session.TokenStorage
import com.soa.homecare.caregiver.data.remote.CaregiverLoginApi
import com.soa.homecare.caregiver.data.remote.CaregiverProfileApi
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import com.soa.homecare.caregiver.data.repository.GatewayCaregiverAuthRepository
import com.soa.homecare.caregiver.navigation.CaregiverAppNavHost
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ShiftProgressTest {
    @get:Rule val compose = createComposeRule()

    private fun awaitText(text: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
            ?.let { File(it) } ?: instrumentation.targetContext.cacheDir
        directory.mkdirs()
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun openDashboard() {
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun getSharedPreferences(name: String?, mode: Int) =
                baseContext.getSharedPreferences("dashboard_test", Context.MODE_PRIVATE)
        }
        val session = SessionManager(TokenStorage(context)).apply { startSession("test-session") }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val data = when (request.url.encodedPath) {
                "/api/caregivers/profiles/me" -> """{"id":2,"verification_status":"APPROVED"}"""
                "/api/assignments" -> """[
                    {"id":1,"assignment_status":"ACCEPTED","booking_status":"IN_PROGRESS",
                    "service_name":"Ca A","scheduled_start":"09:00","scheduled_end":"11:00"},
                    {"id":2,"assignment_status":"ACCEPTED","booking_status":"CONFIRMED",
                    "service_name":"Ca B","scheduled_start":"12:00","scheduled_end":"14:00"}
                ]"""
                "/api/assignments/2/progress" -> {
                    val body = Buffer()
                    request.body?.writeTo(body)
                    if (request.method != "PATCH" || JSONObject(body.readUtf8()).optString("status") != "IN_PROGRESS") {
                        throw java.io.IOException("Expected PATCH to start Ca B")
                    }
                    """{"id":2,"assignment_status":"ACCEPTED","booking_status":"IN_PROGRESS",
                        "service_name":"Ca B","scheduled_start":"12:00","scheduled_end":"14:00"}"""
                }
                else -> throw java.io.IOException("Unexpected path ${request.url}")
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"success":true,"data":$data}""".toResponseBody("application/json".toMediaType())).build()
        }.build()
        val retrofit = Retrofit.Builder().baseUrl("https://example.org/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
        val auth = GatewayCaregiverAuthRepository(retrofit.create(CaregiverLoginApi::class.java), session)
        val profiles = CaregiverProfileRepository(retrofit.create(CaregiverProfileApi::class.java))
        compose.setContent { CaregiverAppNavHost(auth, profiles, retrofit, session) }
    }

    @Test fun onlyInProgressShiftsAppearUntilAcceptedShiftIsStarted() {
        openDashboard()
        compose.onNodeWithText("Ca chăm sóc").performClick()
        awaitText("Ca A")
        compose.onNodeWithText("Bắt đầu ca").assertDoesNotExist()
        compose.onNodeWithText("Ca B").assertDoesNotExist()
        screenshot("ca-cham-soc")
        compose.onNodeWithText("Lịch làm việc").performClick()
        awaitText("Ca B")
        compose.onNodeWithText("Bắt đầu ca").performScrollTo().assertIsEnabled().performClick()
        awaitText("Đã bắt đầu ca.")
        compose.onNodeWithText("Ca chăm sóc").performClick()
        awaitText("Ca B")
        compose.onAllNodesWithText("Đang thực hiện").assertCountEquals(2)
    }
}
