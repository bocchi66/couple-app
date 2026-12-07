package com.er.forever.core.network

import com.er.forever.core.datastore.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import javax.inject.Inject
import javax.inject.Singleton

data class RealtimeEvent(
    val topic: String,
    val data: String
)

@Serializable
private data class PbConnectPayload(
    val clientId: String = ""
)

@Serializable
private data class PbSubscribeRequest(
    val clientId: String,
    val subscriptions: List<String>
)

@Singleton
class PocketBaseSseClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val sessionManager: SessionManager,
    private val json: Json
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var eventSource: EventSource? = null

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    fun connect(subscriptions: List<String>) {
        disconnect()
        val url = "${sessionManager.currentBaseUrl}api/realtime"
        val request = Request.Builder().url(url).build()
        val factory = EventSources.createFactory(okHttpClient)

        eventSource = factory.newEventSource(request, object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                val topic = type ?: "message"
                if (topic == "PB_CONNECT") {
                    val payload = runCatching {
                        json.decodeFromString<PbConnectPayload>(data)
                    }.getOrNull()
                    if (payload != null && payload.clientId.isNotBlank()) {
                        sendSubscription(payload.clientId, subscriptions)
                    }
                    return
                }
                _events.tryEmit(RealtimeEvent(topic = topic, data = data))
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                // 断线后交由上层生命周期或下次重连处理
            }
        })
    }

    private fun sendSubscription(clientId: String, subscriptions: List<String>) {
        if (subscriptions.isEmpty()) return
        scope.launch {
            val bodyJson = json.encodeToString(
                PbSubscribeRequest.serializer(),
                PbSubscribeRequest(clientId = clientId, subscriptions = subscriptions)
            )
            val request = Request.Builder()
                .url("${sessionManager.currentBaseUrl}api/realtime")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            runCatching {
                okHttpClient.newCall(request).execute().close()
            }
        }
    }

    fun disconnect() {
        eventSource?.cancel()
        eventSource = null
    }
}
