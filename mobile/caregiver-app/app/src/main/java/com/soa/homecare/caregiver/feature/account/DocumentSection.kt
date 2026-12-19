package com.soa.homecare.caregiver.feature.account

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.gson.annotations.SerializedName
import com.soa.homecare.caregiver.core.model.ApiResponse
import com.soa.homecare.caregiver.core.network.gatewayCall
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

internal data class DocumentForm(
    @SerializedName("document_name") val name: String = "",
    @SerializedName("document_type") val type: String = "",
    @SerializedName("document_url") val url: String = ""
) {
    val valid get() = name.trim().length in 1..255 && type.trim().length in 1..100 &&
        url.trim().length in 1..500 && url.trim().startsWith("https://") && url.trim().length > 8
}

internal data class Document(
    val id: Long,
    @SerializedName("document_name") val name: String,
    @SerializedName("document_type") val type: String,
    @SerializedName("document_url") val url: String,
    @SerializedName("verification_status") val status: String,
    @SerializedName("pending_change") val change: Change?,
    @SerializedName("change_rejection_reason") val changeReason: String?,
    @SerializedName("rejection_reason") val reason: String?
) {
    data class Change(val action: String)
    val pending get() = status == "PENDING" || change != null
}

internal interface DocumentApi {
    @GET("api/caregivers/profiles/{id}/documents")
    suspend fun list(@Path("id") id: Long): ApiResponse<List<Document>>

    @POST("api/caregivers/profiles/{id}/documents")
    suspend fun add(@Path("id") id: Long, @Body form: DocumentForm): ApiResponse<Document>

    @POST("api/caregivers/documents/{id}/change")
    suspend fun edit(@Path("id") id: Long, @Body form: DocumentForm): ApiResponse<Document>

    @POST("api/caregivers/documents/{id}/request-delete")
    suspend fun remove(@Path("id") id: Long): ApiResponse<Document>
}

@Composable
internal fun DocumentSection(repository: CaregiverProfileRepository, retrofit: Retrofit) {
    val api = remember(retrofit) { retrofit.create(DocumentApi::class.java) }
    val scope = rememberCoroutineScope()
    var profileId by remember { mutableStateOf<Long?>(null) }
    var documents by remember { mutableStateOf<List<Document>>(emptyList()) }
    var form by remember { mutableStateOf<DocumentForm?>(null) }
    var selected by remember { mutableStateOf<Document?>(null) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(repository, reload) {
        busy = true
        error = null
        repository.load().fold(
            onSuccess = { profile ->
                profileId = profile?.id
                if (profile != null) gatewayCall { api.list(profile.id) }.fold(
                    onSuccess = { documents = it.orEmpty() },
                    onFailure = { error = it.message }
                )
            },
            onFailure = { error = it.message }
        )
        busy = false
    }

    fun close() {
        form = null
        selected = null
        error = null
    }

    fun submit() {
        val owner = profileId ?: return
        val doc = selected
        val draft = form
        if (busy || (draft == null && doc == null)) return
        busy = true
        scope.launch {
            gatewayCall {
                when {
                    draft == null -> api.remove(requireNotNull(doc).id)
                    doc == null -> api.add(owner, draft)
                    else -> api.edit(doc.id, draft)
                }
            }.fold(
                onSuccess = { saved ->
                    close()
                    if (saved != null) documents = listOf(saved) + documents.filterNot { it.id == saved.id }
                    reload++
                },
                onFailure = { error = it.message }
            )
            busy = false
        }
    }

    Text("Bằng cấp/chứng chỉ", style = MaterialTheme.typography.titleMedium)
    if (documents.any { it.pending }) Text("Hồ sơ chờ duyệt", color = MaterialTheme.colorScheme.primary)
    if (busy) LoadingBox()
    else if (error != null && form == null && selected == null) {
        ErrorBannerView(error.orEmpty(), onRetry = { reload++ })
    } else if (profileId == null) Text("Hãy tạo hồ sơ chuyên môn trước khi thêm giấy tờ.")
    else {
        documents.forEach { doc ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(doc.name, style = MaterialTheme.typography.titleMedium)
                    Text(doc.type)
                    Text(doc.url)
                    Text(when {
                        doc.change?.action == "DELETE" -> "Chờ duyệt xóa"
                        doc.change != null -> "Chờ duyệt sửa"
                        doc.status == "APPROVED" -> "Đã duyệt"
                        doc.status == "REJECTED" -> "Từ chối: ${doc.reason.orEmpty()}"
                        else -> "Chờ duyệt"
                    })
                    doc.changeReason?.let { Text("Thay đổi bị từ chối: $it") }
                    if (!doc.pending) Row {
                        TextButton(onClick = {
                            selected = doc
                            form = DocumentForm(doc.name, doc.type, doc.url)
                        }) { Text("Sửa") }
                        TextButton(onClick = { selected = doc }) { Text("Xóa") }
                    }
                }
            }
        }
        OutlinedButton(onClick = { form = DocumentForm() }, modifier = Modifier.fillMaxWidth()) {
            Text("Thêm bằng cấp/chứng chỉ")
        }
    }

    val draft = form
    if (draft != null || selected != null) AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(if (draft == null) "Yêu cầu xóa ${selected?.name}?" else "Bằng cấp/chứng chỉ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft != null) {
                    OutlinedTextField(draft.name, { form = draft.copy(name = it) }, enabled = !busy,
                        singleLine = true, label = { Text("Tên giấy tờ") })
                    OutlinedTextField(draft.type, { form = draft.copy(type = it) }, enabled = !busy,
                        singleLine = true, label = { Text("Loại giấy tờ") })
                    OutlinedTextField(draft.url, { form = draft.copy(url = it) }, enabled = !busy,
                        singleLine = true, label = { Text("Đường dẫn HTTPS") })
                }
                Text("Thay đổi chỉ có hiệu lực sau khi Admin duyệt.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = ::submit, enabled = !busy && draft?.valid != false) { Text("Gửi duyệt") }
        },
        dismissButton = { TextButton(onClick = ::close, enabled = !busy) { Text("Hủy") } }
    )
}
