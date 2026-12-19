package com.soa.homecare.caregiver

import android.content.Context
import android.content.ContextWrapper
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

class DashboardTest {
    @get:Rule val compose = createComposeRule()

    private fun awaitText(text: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun dashboardWithCaregiverGatewayResponses() {
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun getSharedPreferences(name: String?, mode: Int) =
                baseContext.getSharedPreferences("dashboard_test", Context.MODE_PRIVATE)
        }
        val session = SessionManager(TokenStorage(context)).apply { startSession("test-session") }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val data = when (request.url.encodedPath) {
                "/api/caregivers/profiles/me" -> """{"id":2,"verification_status":"APPROVED"}"""
                "/api/notifications" -> """[{"id":3,"title":"Có lịch mới","message":"Đã nhận","created_at":"2026-12-01"}]"""
                "/api/assignments" -> """[
                    {"id":1,"assignment_status":"ACCEPTED","booking_status":"IN_PROGRESS",
                    "service_name":"Ca A","scheduled_start":"09:00","scheduled_end":"11:00"},
                    {"id":2,"assignment_status":"ACCEPTED","booking_status":"CONFIRMED",
                    "service_name":"Ca B","scheduled_start":"12:00","scheduled_end":"14:00"}
                ]"""
                "/api/schedules" -> "[]"
                "/api/accounts/profile" -> """{"full_name":"Nguyễn An"}"""
                "/api/caregivers/profiles/2/documents" -> """[{"id":4,"document_name":"Bằng điều dưỡng",
                    "document_type":"Diploma","document_url":"https://example.org/doc",
                    "verification_status":"APPROVED","pending_change":{"action":"UPDATE"}}]"""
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
        compose.onNodeWithContentDescription("Thông báo").performClick()
        awaitText("Có lịch mới")
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Ca chăm sóc").performClick()
        awaitText("Ca A")
        compose.onNodeWithText("Ca B").assertDoesNotExist()
        compose.onNodeWithText("Lịch làm việc").performClick()
        awaitText("Ca B")
        compose.onNodeWithText("Đăng ký ca làm việc").performClick()
        awaitText("Thêm khung giờ")
        compose.onNodeWithText("Thêm khung giờ").performClick()
        awaitText("Lưu")
        compose.onNodeWithText("Thu nhập").performClick()
        awaitText("Thu nhập theo ngày, tuần và tháng")
        compose.onNodeWithText("Tài khoản").performClick()
        awaitText("Nguyễn An")
        awaitText("Hồ sơ chờ duyệt")
        compose.onNodeWithText("Sửa thông tin").assertDoesNotExist()
        compose.onNodeWithText("Thêm bằng cấp/chứng chỉ").performScrollTo().performClick()
        awaitText("Gửi duyệt")
    }
}
