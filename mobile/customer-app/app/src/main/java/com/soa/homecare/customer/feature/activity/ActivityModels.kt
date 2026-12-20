package com.soa.homecare.customer.feature.activity

import android.util.Log
import com.google.gson.annotations.SerializedName
import com.soa.homecare.customer.core.network.ApiConfig
import com.soa.homecare.customer.feature.booking.ServiceBookingDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.Locale

enum class BookingLifecycleStage(
    val apiCode: String,
    val label: String,
    val stepIndex: Int,
    val isPaidHistory: Boolean
) {
    BEFORE_BOOKING(
        apiCode = "BEFORE_BOOKING",
        label = "Trước khi đặt",
        stepIndex = 1,
        isPaidHistory = false
    ),
    WAITING_MATCH(
        apiCode = "SEARCHING_CAREGIVER",
        label = "Chờ ghép người",
        stepIndex = 2,
        isPaidHistory = false
    ),
    MATCHED(
        apiCode = "MATCHED",
        label = "Ghép thành công",
        stepIndex = 3,
        isPaidHistory = false
    ),
    CONFIRMED(
        apiCode = "CONFIRMED",
        label = "Đã xác nhận đơn",
        stepIndex = 4,
        isPaidHistory = true
    ),
    COMPLETED(
        apiCode = "COMPLETED",
        label = "Đã hoàn thành dịch vụ",
        stepIndex = 5,
        isPaidHistory = true
    );

    companion object {
        fun fromRaw(raw: String?, paymentStatus: String? = null): BookingLifecycleStage {
            val normalized = raw.orEmpty().trim().uppercase(Locale.ROOT)
            val paidNormalized = paymentStatus.orEmpty().trim().uppercase(Locale.ROOT)

            return when {
                normalized in setOf("COMPLETED", "DONE", "FINISHED", "HOÀN TẤT", "ĐÃ HOÀN THÀNH DỊCH VỤ") ->
                    COMPLETED
                normalized in setOf("CONFIRMED", "IN_PROGRESS", "PAID", "ĐÃ XÁC NHẬN", "ĐÃ XÁC NHẬN ĐƠN", "ĐANG THỰC HIỆN") ->
                    CONFIRMED
                normalized in setOf("MATCHED", "ASSIGNED", "GHÉP THÀNH CÔNG") ->
                    MATCHED
                normalized in setOf("SEARCHING_CAREGIVER", "WAITING_MATCH", "PENDING_MATCH", "PENDING", "ĐANG TÌM NGƯỜI CHĂM SÓC", "CHỜ GHÉP NGƯỜI") ->
                    WAITING_MATCH
                normalized in setOf("PENDING_PAYMENT", "DRAFT", "BEFORE_BOOKING", "CHỜ THANH TOÁN", "TRƯỚC KHI ĐẶT") ->
                    if (paidNormalized in setOf("PAID", "COMPLETED", "SUCCESS")) CONFIRMED else BEFORE_BOOKING
                paidNormalized in setOf("PAID", "COMPLETED", "SUCCESS") ->
                    CONFIRMED
                else -> BEFORE_BOOKING
            }
        }
    }
}

enum class ActivityFilter(val label: String, val stage: BookingLifecycleStage?) {
    ALL("Tất cả", null),
    BEFORE_BOOKING("Trước khi đặt", BookingLifecycleStage.BEFORE_BOOKING),
    WAITING_MATCH("Chờ ghép người", BookingLifecycleStage.WAITING_MATCH),
    MATCHED("Ghép thành công", BookingLifecycleStage.MATCHED),
    CONFIRMED("Đã xác nhận đơn", BookingLifecycleStage.CONFIRMED),
    COMPLETED("Hoàn thành", BookingLifecycleStage.COMPLETED)
}

sealed interface ActivityUiState {
    data object Loading : ActivityUiState
    data class Success(
        val items: List<ActivityBookingItem>,
        val selectedFilter: ActivityFilter = ActivityFilter.ALL,
        val isSyncingRemote: Boolean = false,
        val syncNotice: String? = null
    ) : ActivityUiState
    data class Error(
        val message: String,
        val cachedItems: List<ActivityBookingItem> = emptyList()
    ) : ActivityUiState
}

data class ActivityBookingItem(
    val id: String,
    val serviceName: String,
    val optionTitle: String,
    val timeSlot: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val note: String,
    val estimatedCost: Long,
    val status: String,
    val stage: BookingLifecycleStage = BookingLifecycleStage.fromRaw(status),
    val paymentMethod: String = "CASH",
    val paymentStatus: String = "UNPAID",
    val caregiverName: String? = null
) {
    val isPaidForHistory: Boolean
        get() = paymentStatus.uppercase(Locale.ROOT) in setOf("PAID", "COMPLETED", "SUCCESS") ||
                stage == BookingLifecycleStage.COMPLETED
}

data class BookingRecordDto(
    @SerializedName(value = "id", alternate = ["booking_id", "bookingId"])
    val id: String = "",
    @SerializedName(value = "service_name", alternate = ["serviceName"])
    val serviceName: String = "Dịch vụ chăm sóc",
    @SerializedName(value = "option_title", alternate = ["optionTitle"])
    val optionTitle: String = "",
    @SerializedName(value = "time_slot", alternate = ["timeSlot"])
    val timeSlot: String = "",
    @SerializedName(value = "recipient_name", alternate = ["recipientName"])
    val recipientName: String = "",
    @SerializedName(value = "address")
    val address: String = "",
    @SerializedName(value = "start_date_time", alternate = ["startDateTime"])
    val startDateTime: String = "",
    @SerializedName(value = "note")
    val note: String? = null,
    @SerializedName(value = "estimated_cost", alternate = ["estimatedCost", "amount"])
    val estimatedCost: Long = 0L,
    @SerializedName(value = "status", alternate = ["dispatch_status", "lifecycle_stage"])
    val status: String = "BEFORE_BOOKING",
    @SerializedName(value = "payment_method", alternate = ["paymentMethod"])
    val paymentMethod: String = "CASH",
    @SerializedName(value = "payment_status", alternate = ["paymentStatus"])
    val paymentStatus: String = "UNPAID",
    @SerializedName(value = "caregiver_name", alternate = ["caregiverName"])
    val caregiverName: String? = null
)

data class BookingListEnvelope(
    @SerializedName("data") val data: List<BookingRecordDto>? = null,
    @SerializedName("items") val items: List<BookingRecordDto>? = null
)

data class ConfirmPaymentRequest(
    @SerializedName("booking_id") val bookingId: Long,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("customer_id") val customerId: Long = 1L
)

data class ConfirmPaymentResponse(
    @SerializedName("booking_id") val bookingId: String = "",
    @SerializedName("payment_method") val paymentMethod: String = "CASH",
    @SerializedName("payment_status") val paymentStatus: String = "PAID",
    @SerializedName("booking_status") val bookingStatus: String = "CONFIRMED",
    @SerializedName("message") val message: String = ""
)

interface ActivityBookingsApiService {
    @GET("api/bookings")
    suspend fun getBookings(
        @Header("x-user-id") userId: Long = 1L,
        @Query("scope") scope: String = "activity"
    ): List<BookingRecordDto>

    @GET("api/bookings")
    suspend fun getBookingsEnvelope(
        @Header("x-user-id") userId: Long = 1L,
        @Query("scope") scope: String = "activity"
    ): BookingListEnvelope

    @GET("api/payments/history")
    suspend fun getPaymentHistory(
        @Header("x-user-id") userId: Long = 1L
    ): List<BookingRecordDto>

    @GET("api/payments/history")
    suspend fun getPaymentHistoryEnvelope(
        @Header("x-user-id") userId: Long = 1L
    ): BookingListEnvelope

    @POST("api/payments/confirm")
    suspend fun confirmPayment(
        @Header("x-user-id") userId: Long = 1L,
        @Body body: ConfirmPaymentRequest
    ): ConfirmPaymentResponse
}

private fun createActivityApi(): ActivityBookingsApiService =
    Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ActivityBookingsApiService::class.java)

fun BookingRecordDto.toActivityItem(): ActivityBookingItem {
    val resolvedStage = BookingLifecycleStage.fromRaw(status, paymentStatus)
    return ActivityBookingItem(
        id = id.ifBlank { "ACT-${System.currentTimeMillis()}" },
        serviceName = serviceName.ifBlank { "Dịch vụ chăm sóc" },
        optionTitle = optionTitle,
        timeSlot = timeSlot,
        recipientName = recipientName,
        address = address,
        startDateTime = startDateTime,
        note = note.orEmpty(),
        estimatedCost = estimatedCost,
        status = resolvedStage.label,
        stage = resolvedStage,
        paymentMethod = paymentMethod.ifBlank { "CASH" },
        paymentStatus = paymentStatus.ifBlank { "UNPAID" },
        caregiverName = caregiverName
    )
}

fun ServiceBookingDraft.toActivityItem(
    id: String = "ACT-${System.currentTimeMillis()}"
): ActivityBookingItem {
    val isAlreadyPaid = status.contains("xác nhận", ignoreCase = true) ||
            status.contains("hoàn thành", ignoreCase = true)
    val stage = BookingLifecycleStage.fromRaw(
        raw = dispatchStatus.ifBlank { status },
        paymentStatus = if (isAlreadyPaid) "PAID" else "UNPAID"
    )
    return ActivityBookingItem(
        id = id,
        serviceName = serviceName,
        optionTitle = optionTitle,
        timeSlot = timeSlot,
        recipientName = recipientName,
        address = address,
        startDateTime = startDateTime,
        note = note,
        estimatedCost = estimatedCost,
        status = stage.label,
        stage = stage,
        paymentMethod = paymentMethod.ifBlank { "CASH" },
        paymentStatus = if (isAlreadyPaid) "PAID" else "UNPAID",
        caregiverName = caregiverName
    )
}

fun List<ActivityBookingItem>.paidBookingHistory(): List<ActivityBookingItem> =
    filter { it.isPaidForHistory }

suspend fun fetchActivityBookingsFromXampp(
    userId: Long = 1L,
    fallbackItems: List<ActivityBookingItem> = emptyList()
): Result<List<ActivityBookingItem>> = withContext(Dispatchers.IO) {
    runCatching {
        val api = createActivityApi()
        val remoteList = runCatching { api.getBookings(userId = userId) }
            .getOrElse { directErr ->
                Log.w("ActivityApi", "getBookings list failed, trying envelope", directErr)
                val env = api.getBookingsEnvelope(userId = userId)
                env.data ?: env.items ?: throw directErr
            }

        val mapped = remoteList.map { it.toActivityItem() }
        if (mapped.isNotEmpty()) mapped else fallbackItems
    }
}

suspend fun fetchPaidBookingHistoryFromXampp(
    userId: Long = 1L,
    fallbackItems: List<ActivityBookingItem> = emptyList()
): Result<List<ActivityBookingItem>> = withContext(Dispatchers.IO) {
    runCatching {
        val api = createActivityApi()
        val remoteList = runCatching { api.getPaymentHistory(userId = userId) }
            .getOrElse { directErr ->
                Log.w("ActivityApi", "getPaymentHistory list failed, trying envelope", directErr)
                val env = api.getPaymentHistoryEnvelope(userId = userId)
                env.data ?: env.items ?: throw directErr
            }

        val mapped = remoteList.map { it.toActivityItem() }.filter { it.isPaidForHistory }
        if (mapped.isNotEmpty()) mapped else fallbackItems.paidBookingHistory()
    }
}

suspend fun confirmBookingPaymentOnXampp(
    bookingId: Long,
    paymentMethodLabel: String,
    userId: Long = 1L
): Result<ConfirmPaymentResponse> = withContext(Dispatchers.IO) {
    runCatching {
        val normalizedMethod = when {
            paymentMethodLabel.contains("chuyển", ignoreCase = true) ||
                    paymentMethodLabel.contains("bank", ignoreCase = true) -> "BANK_TRANSFER"
            paymentMethodLabel.contains("ví", ignoreCase = true) ||
                    paymentMethodLabel.contains("wallet", ignoreCase = true) ||
                    paymentMethodLabel.contains("momo", ignoreCase = true) -> "E_WALLET"
            else -> "CASH"
        }
        createActivityApi().confirmPayment(
            userId = userId,
            body = ConfirmPaymentRequest(
                bookingId = bookingId,
                paymentMethod = normalizedMethod,
                customerId = userId
            )
        )
    }
}

suspend fun resolveBookingIdFromXampp(
    startDateTime: String,
    estimatedCost: Long,
    recipientName: String,
    userId: Long = 1L
): Long? = withContext(Dispatchers.IO) {
    val list = fetchActivityBookingsFromXampp(userId = userId).getOrNull().orEmpty()
    val targetTime = startDateTime.trim()
    val targetRecipient = recipientName.trim()

    val exactMatch = list.firstOrNull { item ->
        item.estimatedCost == estimatedCost &&
                (targetTime.isEmpty() || item.startDateTime.trim() == targetTime) &&
                (targetRecipient.isEmpty() || item.recipientName.trim().equals(targetRecipient, ignoreCase = true))
    } ?: list.firstOrNull { item ->
        item.estimatedCost == estimatedCost &&
                !item.isPaidForHistory
    }

    exactMatch?.id?.toLongOrNull()
}

fun defaultActivityItems(): List<ActivityBookingItem> {
    return listOf(
        ActivityBookingItem(
            id = "ACT-20261215-01",
            serviceName = "Theo dõi sức khỏe",
            optionTitle = "Kiểm tra & theo dõi chỉ số cơ bản tại nhà",
            timeSlot = "Buổi sáng (08:00)",
            recipientName = "Trần Văn Minh",
            address = "142 Nguyễn Huệ, TP. Quy Nhơn",
            startDateTime = "2026-12-15 08:00",
            note = "Đo huyết áp và đường huyết buổi sáng",
            estimatedCost = 180_000L,
            status = BookingLifecycleStage.WAITING_MATCH.label,
            stage = BookingLifecycleStage.WAITING_MATCH,
            paymentMethod = "CASH",
            paymentStatus = "UNPAID"
        ),
        ActivityBookingItem(
            id = "ACT-20261212-02",
            serviceName = "Chăm sóc điều dưỡng",
            optionTitle = "Chăm sóc & thay băng theo chỉ định",
            timeSlot = "Buổi chiều (14:00)",
            recipientName = "Lê Thị Hoa",
            address = "58 Lê Lợi, TP. Quy Nhơn",
            startDateTime = "2026-12-12 14:00",
            note = "Mang theo bộ dụng cụ thay băng vô khuẩn",
            estimatedCost = 250_000L,
            status = BookingLifecycleStage.CONFIRMED.label,
            stage = BookingLifecycleStage.CONFIRMED,
            paymentMethod = "BANK_TRANSFER",
            paymentStatus = "PAID",
            caregiverName = "Nguyễn Thị Lan"
        ),
        ActivityBookingItem(
            id = "ACT-20261205-03",
            serviceName = "Vật lý trị liệu",
            optionTitle = "Phục hồi vận động tại nhà",
            timeSlot = "Buổi sáng (08:00)",
            recipientName = "Phạm Quốc Hưng",
            address = "210 Trần Hưng Đạo, TP. Quy Nhơn",
            startDateTime = "2026-12-05 08:00",
            note = "Tập phục hồi khớp gối sau chấn thương",
            estimatedCost = 300_000L,
            status = BookingLifecycleStage.COMPLETED.label,
            stage = BookingLifecycleStage.COMPLETED,
            paymentMethod = "MOMO",
            paymentStatus = "PAID",
            caregiverName = "Trần Minh Khoa"
        )
    )
}