package com.soa.homecare.customer.feature.booking

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import com.soa.homecare.customer.core.network.ApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.lang.reflect.Type
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

data class ServiceBookingDraft(
    val serviceName: String,
    val optionTitle: String,
    val timeSlot: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val note: String,
    val estimatedCost: Long,
    val status: String = "Chờ thanh toán",
    val paymentMethod: String = PaymentMethod.CASH.apiValue,
    val isNewRecipient: Boolean = false,
    val caregiverId: String? = null,
    val caregiverName: String? = null,
    val caregiverPhone: String? = null,
    val caregiverSpecialty: String? = null,
    val isNewCaregiver: Boolean = false,
    val dispatchStatus: String = "SEARCHING_CAREGIVER"
)

data class ServiceOptionItem(
    val title: String,
    val detail: String,
    val basePrice: Long
)

enum class PaymentMethod(val apiValue: String, val label: String) {
    CASH("CASH", "Tiền mặt"),
    BANK_TRANSFER("BANK_TRANSFER", "Chuyển khoản ngân hàng"),
    MOMO("MOMO", "MoMo"),
    VNPAY("VNPAY", "VNPay")
}

internal class FlexBooleanDeserializer : JsonDeserializer<Boolean> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): Boolean {
        if (json == null || json.isJsonNull) return false
        if (json.isJsonPrimitive) {
            val prim = json.asJsonPrimitive
            if (prim.isBoolean) return prim.asBoolean
            if (prim.isNumber) return prim.asInt != 0
            if (prim.isString) {
                return when (prim.asString.trim().lowercase(Locale.ROOT)) {
                    "1", "true", "yes" -> true
                    else -> false
                }
            }
        }
        return false
    }
}

data class RecipientItem(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("relationship") val relationship: String? = null,
    @SerializedName("medical_notes") val medicalNotes: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("is_custom")
    @JsonAdapter(FlexBooleanDeserializer::class)
    val isCustom: Boolean = false
)

data class CreateRecipientRequest(
    @SerializedName("customer_id") val customerId: Long,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("relationship") val relationship: String? = null,
    @SerializedName("emergency_contact_phone") val emergencyContactPhone: String? = null,
    @SerializedName("medical_notes") val medicalNotes: String? = null
)

data class ProfileMeEnvelope(
    @SerializedName("data") val data: ProfileMeData? = null
)

data class ProfileMeData(
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class CaregiverOption(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("specialty") val specialty: String? = null,
    @SerializedName("is_custom")
    @JsonAdapter(FlexBooleanDeserializer::class)
    val isCustom: Boolean = false
)

data class NewCaregiverInput(
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("specialty") val specialty: String? = null
)

data class DispatchBookingRequest(
    @SerializedName("service_name") val serviceName: String,
    @SerializedName("option_title") val optionTitle: String,
    @SerializedName("time_slot") val timeSlot: String,
    @SerializedName("recipient_name") val recipientName: String,
    @SerializedName("is_new_recipient") val isNewRecipient: Boolean,
    @SerializedName("address") val address: String,
    @SerializedName("start_date_time") val startDateTime: String,
    @SerializedName("note") val note: String?,
    @SerializedName("estimated_cost") val estimatedCost: Long,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("caregiver_id") val caregiverId: String?,
    @SerializedName("new_caregiver") val newCaregiver: NewCaregiverInput? = null,
    @SerializedName("action") val action: String = "FIND_CAREGIVER"
)

data class DispatchBookingResponse(
    @SerializedName("booking_id") val bookingId: String? = null,
    @SerializedName("status") val status: String = "SEARCHING_CAREGIVER",
    @SerializedName("assigned_caregiver") val assignedCaregiver: CaregiverOption? = null,
    @SerializedName("message") val message: String? = null
)

interface BookingDispatchApiService {
    @GET("api/profile/me/{userId}")
    suspend fun getProfileMe(
        @Path("userId") userId: Long = 1L
    ): ProfileMeEnvelope

    @GET("api/care-recipients")
    suspend fun getCareRecipients(
        @Header("x-user-id") userId: Long = 1L
    ): List<RecipientItem>

    @POST("api/care-recipients")
    suspend fun createCareRecipient(
        @Header("x-user-id") userId: Long = 1L,
        @Body request: CreateRecipientRequest
    ): RecipientItem

    @GET("api/caregivers")
    suspend fun getCaregivers(
        @Header("x-user-id") userId: Long = 1L
    ): List<CaregiverOption>

    @POST("api/bookings/dispatch-caregiver")
    suspend fun dispatchBooking(
        @Header("x-user-id") userId: Long = 1L,
        @Body request: DispatchBookingRequest
    ): DispatchBookingResponse
}

object DefaultRecipients {
    val items: List<RecipientItem> = listOf(
        RecipientItem("rec-profile-1", "Trần Trương Thạch", "0900000001", "Người thân", isCustom = false),
        RecipientItem("rec-1", "Nguyễn Thị Mai", "0905111222", "Bà ngoại", isCustom = false),
        RecipientItem("rec-2", "Trần Văn Hùng", "0905333444", "Ông nội", isCustom = false)
    )
}

object DefaultCaregivers {
    val items: List<CaregiverOption> = listOf(
        CaregiverOption("cg-1", "Nguyễn Thị Lan", "0901112233", "Điều dưỡng tại nhà"),
        CaregiverOption("cg-2", "Trần Minh Khoa", "0902223344", "Vật lý trị liệu"),
        CaregiverOption("cg-3", "Lê Thu Hà", "0903334455", "Chăm sóc người cao tuổi")
    )
}

object RecipientDirectoryStore {
    val recipients = mutableStateListOf<RecipientItem>()

    fun replaceFromServer(remoteList: List<RecipientItem>) {
        val customOnes = recipients.filter { it.isCustom }
        recipients.clear()
        recipients.addAll(remoteList.distinctBy { it.id })
        customOnes.forEach { custom ->
            if (recipients.none { it.id == custom.id }) {
                recipients.add(custom)
            }
        }
    }

    fun upsertRecipient(item: RecipientItem): RecipientItem {
        val cleanName = item.fullName.trim()
        if (cleanName.isBlank()) return item
        val idx = recipients.indexOfFirst { it.fullName.equals(cleanName, ignoreCase = true) }
        val normalized = item.copy(fullName = cleanName)
        return if (idx >= 0) {
            val merged = recipients[idx].copy(
                phone = normalized.phone ?: recipients[idx].phone,
                relationship = normalized.relationship ?: recipients[idx].relationship,
                medicalNotes = normalized.medicalNotes ?: recipients[idx].medicalNotes,
                address = normalized.address ?: recipients[idx].address,
                isCustom = recipients[idx].isCustom || normalized.isCustom
            )
            recipients[idx] = merged
            merged
        } else {
            recipients.add(0, normalized)
            normalized
        }
    }

    fun mergeFromServer(items: List<RecipientItem>) {
        items.forEach { upsertRecipient(it) }
    }

    fun commitFromDraft(draft: ServiceBookingDraft): RecipientItem? {
        val name = draft.recipientName.trim()
        if (name.isBlank()) return null
        return upsertRecipient(
            RecipientItem(
                id = "rec-${UUID.randomUUID().toString().take(8)}",
                fullName = name,
                address = draft.address.trim().ifBlank { null },
                isCustom = draft.isNewRecipient
            )
        )
    }

    suspend fun createRecipientOnServer(
        userId: Long = 1L,
        fullName: String,
        phone: String = "",
        relationship: String = "Người thân",
        medicalNotes: String = ""
    ): Result<RecipientItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = fullName.trim()
            require(cleanName.isNotBlank()) { "Họ và tên người thân không được để trống" }

            val api = createBookingDispatchApi()
            val saved = api.createCareRecipient(
                userId = userId,
                request = CreateRecipientRequest(
                    customerId = userId,
                    fullName = cleanName,
                    relationship = relationship.trim().ifBlank { "Người thân" },
                    emergencyContactPhone = phone.trim().ifBlank { null },
                    medicalNotes = medicalNotes.trim().ifBlank { null }
                )
            )

            fetchRecipientsSafe(userId)

            withContext(Dispatchers.Main) {
                upsertRecipient(saved.copy(isCustom = false))
            }
        }
    }
}

object CaregiverDirectoryStore {
    val caregivers = mutableStateListOf<CaregiverOption>()

    fun replaceFromServer(remoteList: List<CaregiverOption>) {
        val customOnes = caregivers.filter { it.isCustom }
        caregivers.clear()
        caregivers.addAll(remoteList.distinctBy { it.id })
        customOnes.forEach { custom ->
            if (caregivers.none { it.id == custom.id }) {
                caregivers.add(custom)
            }
        }
    }

    fun mergeFromServer(remoteList: List<CaregiverOption>) {
        replaceFromServer(remoteList)
    }

    fun upsertCaregiver(option: CaregiverOption): CaregiverOption {
        val existingIndex = caregivers.indexOfFirst {
            it.id == option.id || (
                    it.fullName.equals(option.fullName, ignoreCase = true) &&
                            !option.phone.isNullOrBlank() &&
                            it.phone == option.phone
                    )
        }
        return if (existingIndex >= 0) {
            val merged = caregivers[existingIndex].copy(
                fullName = option.fullName.ifBlank { caregivers[existingIndex].fullName },
                phone = option.phone ?: caregivers[existingIndex].phone,
                specialty = option.specialty ?: caregivers[existingIndex].specialty,
                isCustom = caregivers[existingIndex].isCustom || option.isCustom
            )
            caregivers[existingIndex] = merged
            merged
        } else {
            caregivers.add(0, option)
            option
        }
    }
}

private fun createBookingDispatchApi(): BookingDispatchApiService =
    Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(BookingDispatchApiService::class.java)

suspend fun fetchRecipientsSafe(userId: Long = 1L): List<RecipientItem> =
    withContext(Dispatchers.IO) {
        val api = createBookingDispatchApi()

        val remoteRecipients = runCatching { api.getCareRecipients(userId) }
            .getOrElse { e ->
                Log.e("BookingApi", "fetchRecipientsSafe failed", e)
                emptyList()
            }

        val profileData = runCatching { api.getProfileMe(userId).data }
            .getOrNull()

        withContext(Dispatchers.Main) {
            if (remoteRecipients.isNotEmpty()) {
                RecipientDirectoryStore.replaceFromServer(remoteRecipients)
            } else if (RecipientDirectoryStore.recipients.isEmpty()) {
                RecipientDirectoryStore.replaceFromServer(DefaultRecipients.items)
            }

            profileData?.fullName?.trim()?.takeIf(String::isNotBlank)?.let { fullName ->
                RecipientDirectoryStore.upsertRecipient(
                    RecipientItem(
                        id = "profile-$userId",
                        fullName = fullName,
                        phone = profileData.phone,
                        isCustom = false
                    )
                )
            }
            RecipientDirectoryStore.recipients.toList()
        }
    }

suspend fun fetchCaregiversSafe(userId: Long = 1L): List<CaregiverOption> =
    withContext(Dispatchers.IO) {
        val remote = runCatching {
            createBookingDispatchApi().getCaregivers(userId = userId)
        }.getOrElse { e ->
            Log.e("BookingApi", "fetchCaregiversSafe failed", e)
            emptyList()
        }

        withContext(Dispatchers.Main) {
            when {
                remote.isNotEmpty() -> CaregiverDirectoryStore.replaceFromServer(remote)
                CaregiverDirectoryStore.caregivers.isEmpty() ->
                    CaregiverDirectoryStore.replaceFromServer(DefaultCaregivers.items)
            }
            CaregiverDirectoryStore.caregivers.toList()
        }
    }

suspend fun submitBookingAndFindCaregiver(
    draft: ServiceBookingDraft,
    paymentMethod: PaymentMethod,
    selectedCaregiver: CaregiverOption?,
    userId: Long = 1L
): Result<ServiceBookingDraft> = withContext(Dispatchers.IO) {
    runCatching {
        val api = createBookingDispatchApi()

        val request = DispatchBookingRequest(
            serviceName = draft.serviceName,
            optionTitle = draft.optionTitle,
            timeSlot = draft.timeSlot,
            recipientName = draft.recipientName,
            isNewRecipient = draft.isNewRecipient,
            address = draft.address,
            startDateTime = draft.startDateTime,
            note = draft.note,
            estimatedCost = draft.estimatedCost,
            paymentMethod = paymentMethod.apiValue,
            caregiverId = selectedCaregiver?.id,
            newCaregiver = null
        )

        val response = runCatching {
            api.dispatchBooking(userId = userId, request = request)
        }.getOrElse { e ->
            Log.e("BookingApi", "dispatchBooking failed", e)
            null
        }

        val resolvedCaregiver: CaregiverOption? = response?.assignedCaregiver ?: selectedCaregiver

        draft.copy(
            status = response?.status ?: "Đang tìm người chăm sóc",
            paymentMethod = paymentMethod.apiValue,
            caregiverId = resolvedCaregiver?.id,
            caregiverName = resolvedCaregiver?.fullName,
            caregiverPhone = resolvedCaregiver?.phone,
            caregiverSpecialty = resolvedCaregiver?.specialty,
            isNewCaregiver = false,
            dispatchStatus = response?.status ?: "SEARCHING_CAREGIVER"
        )
    }
}

@Suppress("UNUSED_PARAMETER")
suspend fun submitBookingAndFindCaregiver(
    draft: ServiceBookingDraft,
    paymentMethod: PaymentMethod,
    selectedCaregiver: CaregiverOption?,
    useNewCaregiver: Boolean,
    newName: String,
    newPhone: String,
    newSpecialty: String,
    userId: Long = 1L
): Result<ServiceBookingDraft> = submitBookingAndFindCaregiver(
    draft = draft,
    paymentMethod = paymentMethod,
    selectedCaregiver = selectedCaregiver,
    userId = userId
)

fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    return "${formatter.format(amount)}đ"
}