package com.lunarentertainment.lunartuya.data.googlehome

import com.lunarentertainment.lunartuya.BuildConfig
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidLunarBridgeClient @Inject constructor() : LunarBridgeClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var baseUrl: String = normalizeHttpBaseUrl(BuildConfig.LUNAR_BRIDGE_URL)

    @Volatile
    private var bearerToken: String = BuildConfig.LUNAR_BRIDGE_TOKEN.trim()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var shouldStayConnected: Boolean = false

    private var reconnectJob: Job? = null

    private val _bridgeState = MutableStateFlow(
        BridgeConnectionState(bridgeUrl = baseUrl)
    )
    override val bridgeState: StateFlow<BridgeConnectionState> = _bridgeState.asStateFlow()

    private val _incomingCommands = MutableSharedFlow<BridgeCommand>(
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val incomingCommands: Flow<BridgeCommand> = _incomingCommands.asSharedFlow()

    init {
        if (baseUrl.isNotBlank()) {
            connect()
        }
    }

    override fun configure(bridgeUrl: String, bearerToken: String) {
        this.baseUrl = normalizeHttpBaseUrl(bridgeUrl)
        this.bearerToken = bearerToken.trim()
        _bridgeState.update {
            it.copy(bridgeUrl = this.baseUrl, errorMessage = null)
        }
        disconnect()
        if (this.baseUrl.isNotBlank()) {
            connect()
        }
    }

    private fun normalizeHttpBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        return when {
            trimmed.startsWith("https://", ignoreCase = true) ->
                "https://" + trimmed.substring(8)
            trimmed.startsWith("http://", ignoreCase = true) ->
                "http://" + trimmed.substring(7)
            trimmed.startsWith("wss://", ignoreCase = true) ->
                "https://" + trimmed.substring(6)
            trimmed.startsWith("ws://", ignoreCase = true) ->
                "http://" + trimmed.substring(5)
            else -> "http://$trimmed"
        }
    }

    override fun connect() {
        val currentUrl = baseUrl
        if (currentUrl.isBlank()) {
            _bridgeState.update {
                it.copy(isConnected = false, errorMessage = "Bridge URL is not set")
            }
            return
        }
        shouldStayConnected = true
        openWebSocket(currentUrl)
    }

    override fun disconnect() {
        shouldStayConnected = false
        reconnectJob?.cancel()
        reconnectJob = null
        val existing = webSocket
        webSocket = null
        existing?.close(1000, "Client disconnected")
        _bridgeState.update { it.copy(isConnected = false) }
    }

    override suspend fun pushCatalog(
        shortcuts: List<PreShortcut>,
        gradients: List<GradientLoop>,
        activeLoop: ActiveGradientLoopState?
    ): Result<Unit> {
        val payload = BridgeProtocol.encodeCatalogSyncPayload(shortcuts, gradients, activeLoop)
        val result = postJson("/api/catalog/sync", payload)
        if (result.isSuccess) {
            _bridgeState.update {
                it.copy(
                    lastSyncLabel = "Synced ${shortcuts.size} scenes & ${gradients.size} virtual lights",
                    errorMessage = null
                )
            }
        }
        return result
    }

    override suspend fun reportState(
        activeLoop: ActiveGradientLoopState?,
        gradients: List<GradientLoop>
    ): Result<Unit> {
        if (baseUrl.isBlank()) return Result.success(Unit)
        val payload = BridgeProtocol.encodeStateReportPayload(activeLoop, gradients)
        return postJson("/api/state/report", payload)
    }

    private fun openWebSocket(httpBaseUrl: String) {
        val previous = webSocket
        val wsBase = when {
            httpBaseUrl.startsWith("https://") -> "wss://" + httpBaseUrl.removePrefix("https://")
            httpBaseUrl.startsWith("http://") -> "ws://" + httpBaseUrl.removePrefix("http://")
            httpBaseUrl.startsWith("ws://") || httpBaseUrl.startsWith("wss://") -> httpBaseUrl
            else -> "https://$httpBaseUrl".replaceFirst("https://", "wss://")
        }
        val encodedToken = URLEncoder.encode(bearerToken, "UTF-8")
        val wsUrl = "$wsBase/ws/bridge?token=$encodedToken"

        val request = Request.Builder()
            .url(wsUrl)
            .apply {
                if (bearerToken.isNotBlank()) {
                    addHeader("Authorization", "Bearer $bearerToken")
                }
            }
            .build()

        val socket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (this@AndroidLunarBridgeClient.webSocket !== webSocket) return
                _bridgeState.update {
                    it.copy(isConnected = true, errorMessage = null)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (this@AndroidLunarBridgeClient.webSocket !== webSocket) return
                val cmd = BridgeProtocol.parseBridgeCommand(text) ?: return
                _bridgeState.update {
                    it.copy(lastCommandLabel = "Google Home → ${cmd::class.simpleName}")
                }
                _incomingCommands.tryEmit(cmd)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                if (this@AndroidLunarBridgeClient.webSocket !== webSocket) return
                _bridgeState.update { it.copy(isConnected = false) }
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (this@AndroidLunarBridgeClient.webSocket !== webSocket) return
                _bridgeState.update { it.copy(isConnected = false) }
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (this@AndroidLunarBridgeClient.webSocket !== webSocket) return
                _bridgeState.update {
                    it.copy(isConnected = false, errorMessage = t.message ?: "Bridge connection failed")
                }
                scheduleReconnect()
            }
        })
        webSocket = socket
        previous?.cancel()
    }

    private fun scheduleReconnect() {
        if (!shouldStayConnected || baseUrl.isBlank()) return
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            delay(5_000)
            if (shouldStayConnected && baseUrl.isNotBlank()) {
                openWebSocket(baseUrl)
            }
        }
    }

    private suspend fun postJson(path: String, jsonBody: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val currentUrl = baseUrl
            if (currentUrl.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Configure your fulfillment bridge URL first")
                )
            }
            runCatching {
                val body = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url("$currentUrl$path")
                    .post(body)
                    .apply {
                        if (bearerToken.isNotBlank()) {
                            addHeader("Authorization", "Bearer $bearerToken")
                        }
                    }
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Bridge HTTP ${response.code}: ${response.message}")
                    }
                }
            }.onFailure { err ->
                _bridgeState.update { it.copy(errorMessage = err.message) }
            }
        }
}
