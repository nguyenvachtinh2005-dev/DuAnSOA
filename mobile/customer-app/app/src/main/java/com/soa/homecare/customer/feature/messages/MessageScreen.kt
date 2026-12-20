package com.soa.homecare.customer.feature.messages

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.network.ApiConfig
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class MessageCategory(val label: String) {
    ALL("Tất cả"),
    DISPATCH("Điều phối"),
    PAYMENT("Thanh toán"),
    SUPPORT("Hỗ trợ")
}

data class ServiceNoticeMessage(
    val id: String,
    val bookingId: String?,
    val category: MessageCategory,
    val sender: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val isMine: Boolean = false,
    val deliveryStatus: String = "ĐÃ NHẬN"
)

private fun accountServiceBaseUrl(): String {
    val base = ApiConfig.BASE_URL.trim()
    return when {
        base.contains(":3002") -> base.trimEnd('/')
        base.contains(":3001") -> base.replace(":3001", ":3002").trimEnd('/')
        base.startsWith("http://10.0.2.2") -> "http://10.0.2.2:3002"
        else -> "http://10.0.2.2:3002"
    }
}

private fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
    if (!has(key) || isNull(key)) return fallback
    val value = opt(key)?.toString()?.trim().orEmpty()
    return if (value.equals("null", ignoreCase = true)) fallback else value
}

private suspend fun fetchNoticesFromAccountService(userId: Long): Result<List<ServiceNoticeMessage>> =
    withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("${accountServiceBaseUrl()}/api/bookings")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("x-user-id", userId.toString())
            }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                error("HTTP $code")
            }

            val parsed = JSONTokener(raw.ifBlank { "[]" }).nextValue()
            val arr = when (parsed) {
                is JSONArray -> parsed
                is JSONObject -> parsed.optJSONArray("bookings")
                    ?: parsed.optJSONArray("data")
                    ?: JSONArray()
                else -> JSONArray()
            }

            val result = mutableListOf<ServiceNoticeMessage>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val bookingId = obj.optCleanString("id").ifBlank {
                    obj.optCleanString("booking_id")
                }
                val serviceName = obj.optCleanString("service_name", "Dịch vụ chăm sóc")
                val status = obj.optCleanString("status", "PENDING")
                val paymentStatus = obj.optCleanString("payment_status", "PENDING")
                val paymentMethod = obj.optCleanString("payment_method")
                val startTime = obj.optCleanString("start_date_time").ifBlank {
                    obj.optCleanString("start_datetime")
                }
                val caregiver = obj.optCleanString("caregiver_name").ifBlank { "Đang chờ điều phối" }
                val recipient = obj.optCleanString("recipient_name")

                result += ServiceNoticeMessage(
                    id = "dispatch-${bookingId.ifBlank { i.toString() }}",
                    bookingId = bookingId.ifBlank { null },
                    category = MessageCategory.DISPATCH,
                    sender = "Điều phối ca #${bookingId.ifBlank { (i + 1).toString() }}",
                    title = "$serviceName • $status",
                    body = buildString {
                        if (recipient.isNotBlank()) append("Người được chăm sóc: $recipient • ")
                        append("Người chăm sóc: $caregiver")
                        if (startTime.isNotBlank()) append(" • $startTime")
                    },
                    timeLabel = startTime.ifBlank { "Hệ thống" },
                    deliveryStatus = "IN-APP"
                )

                if (paymentStatus.equals("PAID", true) || paymentStatus.equals("SUCCESS", true)) {
                    result += ServiceNoticeMessage(
                        id = "payment-${bookingId.ifBlank { i.toString() }}",
                        bookingId = bookingId.ifBlank { null },
                        category = MessageCategory.PAYMENT,
                        sender = "Thanh toán #${bookingId.ifBlank { (i + 1).toString() }}",
                        title = if (paymentMethod.isBlank()) "Đã xác nhận thanh toán" else "Đã thanh toán ($paymentMethod)",
                        body = "Đơn #${bookingId.ifBlank { (i + 1).toString() }} đã ghi nhận trạng thái $paymentStatus.",
                        timeLabel = "Đã đối soát",
                        deliveryStatus = paymentStatus.uppercase()
                    )
                }
            }
            result
        }
    }

private suspend fun fetchServerSupportNotes(userId: Long): Result<List<ServiceNoticeMessage>> =
    withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("${accountServiceBaseUrl()}/api/notifications/support?user_id=$userId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("x-user-id", userId.toString())
            }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                error("HTTP $code")
            }

            val root = JSONObject(raw.ifBlank { "{}" })
            val arr = root.optJSONArray("notes") ?: JSONArray()
            val list = mutableListOf<ServiceNoticeMessage>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val noteId = obj.optCleanString("client_note_id").ifBlank {
                    "srv-${obj.optCleanString("id", i.toString())}"
                }
                val bookingId = obj.optCleanString("booking_id").ifBlank { null }
                list += ServiceNoticeMessage(
                    id = noteId,
                    bookingId = bookingId,
                    category = MessageCategory.SUPPORT,
                    sender = bookingId?.let { "Bạn • Đơn #$it" } ?: "Bạn • Hỗ trợ chung",
                    title = obj.optCleanString("title", "Yêu cầu hỗ trợ / ghi chú ca"),
                    body = obj.optCleanString("body"),
                    timeLabel = obj.optCleanString("created_at", "Đã lưu DB"),
                    isMine = true,
                    deliveryStatus = "ĐÃ GỬI DB"
                )
            }
            list
        }
    }

private suspend fun postSupportNoteToServer(
    userId: Long,
    note: ServiceNoticeMessage
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("${accountServiceBaseUrl()}/api/notifications/support")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("x-user-id", userId.toString())
        }
        val payload = JSONObject().apply {
            put("user_id", userId)
            put("booking_id", note.bookingId ?: JSONObject.NULL)
            put("client_note_id", note.id)
            put("title", note.title)
            put("body", note.body)
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }
        val code = conn.responseCode
        conn.disconnect()
        if (code !in 200..299) {
            error("HTTP $code")
        }
    }
}

private fun loadSavedNotes(context: Context, userId: Long): List<ServiceNoticeMessage> {
    val prefs = context.getSharedPreferences("homecare_messages_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("notes_user_$userId", "[]") ?: "[]"
    val arr = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    val list = mutableListOf<ServiceNoticeMessage>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val bookingId = obj.optCleanString("bookingId").ifBlank { null }
        list += ServiceNoticeMessage(
            id = obj.optCleanString("id", "note-$i"),
            bookingId = bookingId,
            category = MessageCategory.SUPPORT,
            sender = obj.optCleanString("sender", bookingId?.let { "Bạn • Đơn #$it" } ?: "Bạn • Hỗ trợ chung"),
            title = obj.optCleanString("title", "Yêu cầu hỗ trợ / ghi chú ca"),
            body = obj.optCleanString("body"),
            timeLabel = obj.optCleanString("timeLabel", "Đã lưu"),
            isMine = true,
            deliveryStatus = obj.optCleanString("deliveryStatus", "CHỜ GỬI")
        )
    }
    return list
}

private fun saveNotes(context: Context, userId: Long, notes: List<ServiceNoticeMessage>) {
    val arr = JSONArray()
    notes.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("bookingId", item.bookingId ?: "")
                put("sender", item.sender)
                put("title", item.title)
                put("body", item.body)
                put("timeLabel", item.timeLabel)
                put("deliveryStatus", item.deliveryStatus)
            }
        )
    }
    context.getSharedPreferences("homecare_messages_prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("notes_user_$userId", arr.toString())
        .apply()
}

@Composable
fun MessageScreen(
    onTabSelected: (CustomerTab) -> Unit,
    onProfileClick: () -> Unit,
    onNavigateHome: () -> Unit,
    userId: Long = 1L,
    initialBookingId: String? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(MessageCategory.ALL) }
    var selectedBookingId by remember(initialBookingId) { mutableStateOf(initialBookingId) }
    var isSyncing by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }

    val systemMessages = remember { mutableStateListOf<ServiceNoticeMessage>() }
    val userMessages = remember { mutableStateListOf<ServiceNoticeMessage>() }

    fun mergeUserMessages(serverNotes: List<ServiceNoticeMessage>, localNotes: List<ServiceNoticeMessage>) {
        val byId = LinkedHashMap<String, ServiceNoticeMessage>()
        serverNotes.forEach { byId[it.id] = it }
        localNotes.forEach { local ->
            val existing = byId[local.id]
            if (existing == null || local.deliveryStatus == "CHỜ GỬI") {
                byId[local.id] = local
            }
        }
        val merged = byId.values.toList()
        userMessages.clear()
        userMessages.addAll(merged)
        saveNotes(context, userId, merged)
    }

    fun syncNotices(retryPending: Boolean = true) {
        coroutineScope.launch {
            isSyncing = true
            syncNotice = null

            val remoteResult = fetchNoticesFromAccountService(userId)
            systemMessages.clear()
            remoteResult
                .onSuccess { notices ->
                    if (notices.isEmpty()) {
                        systemMessages += ServiceNoticeMessage(
                            id = "empty-$userId",
                            bookingId = null,
                            category = MessageCategory.SUPPORT,
                            sender = "Hệ thống Home Care",
                            title = "Hộp thư thông báo dịch vụ",
                            body = "Chưa có sự kiện điều phối hoặc thanh toán mới cho tài khoản này.",
                            timeLabel = "Hôm nay",
                            deliveryStatus = "SẴN SÀNG"
                        )
                    } else {
                        systemMessages += notices
                    }
                }
                .onFailure { err ->
                    systemMessages += ServiceNoticeMessage(
                        id = "fallback-$userId",
                        bookingId = null,
                        category = MessageCategory.SUPPORT,
                        sender = "Hệ thống Home Care",
                        title = "Chế độ hộp thư cục bộ",
                        body = "Các cập nhật điều phối ca và xác nhận thanh toán sẽ hiển thị khi đồng bộ thành công.",
                        timeLabel = "Hôm nay",
                        deliveryStatus = "CỤC BỘ"
                    )
                    syncNotice = "Chưa đồng bộ được từ máy chủ (${err.localizedMessage ?: err.message ?: "lỗi kết nối"})."
                }

            val localSnapshot = userMessages.toList()
            if (retryPending) {
                localSnapshot.filter { it.deliveryStatus == "CHỜ GỬI" }.forEach { pending ->
                    postSupportNoteToServer(userId, pending).onSuccess {
                        val idx = userMessages.indexOfFirst { it.id == pending.id }
                        if (idx >= 0) {
                            userMessages[idx] = pending.copy(deliveryStatus = "ĐÃ GỬI DB")
                        }
                    }
                }
            }

            fetchServerSupportNotes(userId).onSuccess { serverNotes ->
                mergeUserMessages(serverNotes, userMessages.toList())
            }

            isSyncing = false
        }
    }

    LaunchedEffect(userId) {
        userMessages.clear()
        userMessages.addAll(loadSavedNotes(context, userId))
        syncNotices(retryPending = true)
    }

    val availableBookingIds = remember(systemMessages.size, systemMessages.map { it.bookingId }) {
        systemMessages.mapNotNull { it.bookingId }.distinct()
    }

    val visibleMessages = (userMessages + systemMessages).filter { msg ->
        val matchCategory = selectedCategory == MessageCategory.ALL || msg.category == selectedCategory
        val matchBooking = selectedBookingId.isNullOrBlank() || msg.bookingId == selectedBookingId
        matchCategory && matchBooking
    }

    CustomerLayout(
        currentTab = CustomerTab.MESSAGES,
        onBrandClick = onNavigateHome,
        onProfileClick = onProfileClick,
        onTabSelected = onTabSelected
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedBookingId?.let { "Trao đổi đơn #$it" } ?: "Tin nhắn & Hỗ trợ chung",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { syncNotices(retryPending = true) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Đồng bộ thông báo"
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Quay lại trang chủ",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onNavigateHome() }
                    )
                }
            }

            if (isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MessageCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (!syncNotice.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = syncNotice.orEmpty(),
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleMessages, key = { it.id }) { msg ->
                    val isSelectedCard = !msg.bookingId.isNullOrBlank() && msg.bookingId == selectedBookingId
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (msg.isMine) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelectedCard) 2.dp else 1.dp,
                            color = if (isSelectedCard) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = msg.bookingId
                                selectedBookingId = if (target == null || target == selectedBookingId) {
                                    null
                                } else {
                                    target
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = msg.sender,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = msg.deliveryStatus,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = msg.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = msg.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedBookingId == null,
                            onClick = { selectedBookingId = null },
                            label = { Text("Hỗ trợ riêng", style = MaterialTheme.typography.labelSmall) }
                        )
                        availableBookingIds.forEach { bId ->
                            FilterChip(
                                selected = selectedBookingId == bId,
                                onClick = {
                                    selectedBookingId = if (selectedBookingId == bId) null else bId
                                },
                                label = { Text("Đơn #$bId", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            placeholder = {
                                Text(
                                    selectedBookingId?.let { "Gửi hỗ trợ cho đơn #$it..." }
                                        ?: "Gửi hỗ trợ riêng (không gắn đơn)..."
                                )
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(
                            enabled = !isSending,
                            onClick = {
                                val trimmed = draftText.trim()
                                if (trimmed.isNotEmpty()) {
                                    val targetBooking = selectedBookingId
                                    val draftNote = ServiceNoticeMessage(
                                        id = "user-${System.currentTimeMillis()}",
                                        bookingId = targetBooking,
                                        category = MessageCategory.SUPPORT,
                                        sender = targetBooking?.let { "Bạn • Đơn #$it" } ?: "Bạn • Hỗ trợ chung",
                                        title = targetBooking?.let { "Yêu cầu hỗ trợ đơn #$it" } ?: "Yêu cầu hỗ trợ riêng",
                                        body = trimmed,
                                        timeLabel = "Vừa gửi",
                                        isMine = true,
                                        deliveryStatus = "CHỜ GỬI"
                                    )
                                    userMessages.add(0, draftNote)
                                    saveNotes(context, userId, userMessages.toList())
                                    draftText = ""

                                    coroutineScope.launch {
                                        isSending = true
                                        val result = postSupportNoteToServer(userId, draftNote)
                                        val idx = userMessages.indexOfFirst { it.id == draftNote.id }
                                        result
                                            .onSuccess {
                                                if (idx >= 0) {
                                                    userMessages[idx] = draftNote.copy(deliveryStatus = "ĐÃ GỬI DB")
                                                }
                                                syncNotice = null
                                            }
                                            .onFailure { err ->
                                                if (idx >= 0) {
                                                    userMessages[idx] = draftNote.copy(deliveryStatus = "CHỜ GỬI")
                                                }
                                                syncNotice = "Đã lưu tạm CHỜ GỬI (${err.localizedMessage ?: err.message ?: "lỗi mạng"}). Bấm làm mới để gửi lại."
                                            }
                                        saveNotes(context, userId, userMessages.toList())
                                        isSending = false
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Gửi ghi chú",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}