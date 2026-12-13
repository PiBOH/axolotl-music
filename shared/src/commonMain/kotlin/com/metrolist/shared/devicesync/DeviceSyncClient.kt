/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * WebSocket client for the Axolotl Music device-sync relay: pairing codes,
 * presence and the snapshot mailbox. It speaks the protocol in
 * `DeviceSyncProtocol.kt` and nothing else; persisting the device id, the pair id
 * and the applied state is the caller's job (`DeviceSyncController`).
 */

package com.metrolist.shared.devicesync

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.min
import kotlin.time.Clock

enum class DeviceSyncConnectionState { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

sealed class DeviceSyncEvent {
    data object Connected : DeviceSyncEvent()

    /** The relay handed this device a code the other device has to type. */
    data class PairCode(val code: String) : DeviceSyncEvent()

    data class Paired(
        val pairId: String,
        val peerDeviceId: String,
        val peerDeviceName: String,
        val peerOnline: Boolean,
    ) : DeviceSyncEvent()

    data class SnapshotReceived(val fromDeviceId: String, val snapshot: DeviceSyncSnapshot) : DeviceSyncEvent()

    /** The paired peer opened or closed its socket. */
    data class Presence(val deviceId: String, val deviceName: String, val online: Boolean) : DeviceSyncEvent()

    /** Paired, but the peer has not pushed anything yet. */
    data object NoSnapshot : DeviceSyncEvent()

    data class Error(val message: String) : DeviceSyncEvent()
}

class DeviceSyncClient(
    private val httpClient: HttpClient,
    val serverUrl: String,
    val deviceId: String,
    val deviceName: String,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val outbox = Channel<String>(Channel.UNLIMITED)

    private val _state = MutableStateFlow(DeviceSyncConnectionState.DISCONNECTED)
    val state: StateFlow<DeviceSyncConnectionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<DeviceSyncEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<DeviceSyncEvent> = _events.asSharedFlow()

    private var loop: Job? = null
    private var session: DefaultClientWebSocketSession? = null
    private var manualClose = false

    /** This device's clock offset from the relay's, smoothed over PONG samples. */
    @Volatile
    private var serverOffsetMsEstimate = 0L

    val serverOffsetMs: Long get() = serverOffsetMsEstimate

    fun connect() {
        if (loop?.isActive == true) return
        manualClose = false
        loop =
            scope.launch {
                var attempt = 0
                while (isActive && !manualClose) {
                    _state.value = DeviceSyncConnectionState.CONNECTING
                    try {
                        httpClient.webSocket(urlString = serverUrl) {
                            session = this
                            _state.value = DeviceSyncConnectionState.CONNECTED
                            attempt = 0
                            _events.tryEmit(DeviceSyncEvent.Connected)
                            val sender = launch { for (text in outbox) send(Frame.Text(text)) }
                            val pinger =
                                launch {
                                    while (isActive) {
                                        sendText(pingEnvelope())
                                        delay(PING_INTERVAL_MS)
                                    }
                                }
                            try {
                                for (frame in incoming) {
                                    if (frame is Frame.Text) handle(frame.readText())
                                }
                            } finally {
                                pinger.cancel()
                                sender.cancel()
                                session = null
                            }
                        }
                    } catch (t: Throwable) {
                        _state.value = DeviceSyncConnectionState.ERROR
                        _events.tryEmit(DeviceSyncEvent.Error(t.message ?: "the relay is unreachable"))
                    }
                    if (manualClose) break
                    // The relay sleeps on the free plan, so a failed first
                    // handshake is normal and retrying is the expected path.
                    attempt++
                    delay(min(2_000L * attempt, 30_000L))
                }
                _state.value = DeviceSyncConnectionState.DISCONNECTED
            }
    }

    fun disconnect() {
        manualClose = true
        loop?.cancel()
        loop = null
        session = null
        _state.value = DeviceSyncConnectionState.DISCONNECTED
    }

    fun shutdown() {
        disconnect()
        scope.cancel()
    }

    /** Ask the relay for a pairing code: this device is the request side. */
    fun requestPairingCode() {
        send(
            DeviceSyncEnvelope(
                type = DeviceSyncMessageTypes.PAIR_REQUEST,
                deviceId = deviceId,
                deviceName = deviceName,
            ),
        )
    }

    /** Join the code the other device is showing. */
    fun joinPair(code: String) {
        send(
            DeviceSyncEnvelope(
                type = DeviceSyncMessageTypes.PAIR_JOIN,
                deviceId = deviceId,
                deviceName = deviceName,
                code = code.filter(Char::isDigit),
            ),
        )
    }

    fun pushSnapshot(snapshot: DeviceSyncSnapshot) {
        send(
            DeviceSyncEnvelope(
                type = DeviceSyncMessageTypes.SYNC_PUSH,
                deviceId = deviceId,
                snapshot = snapshot,
            ),
        )
    }

    fun pullSnapshot() {
        send(DeviceSyncEnvelope(type = DeviceSyncMessageTypes.SYNC_PULL, deviceId = deviceId))
    }

    fun unpair() {
        send(DeviceSyncEnvelope(type = DeviceSyncMessageTypes.UNPAIR, deviceId = deviceId))
    }

    private fun send(envelope: DeviceSyncEnvelope) {
        outbox.trySend(json.encodeToString(DeviceSyncEnvelope.serializer(), envelope))
        if (loop?.isActive != true || _state.value == DeviceSyncConnectionState.DISCONNECTED) connect()
    }

    private suspend fun DefaultClientWebSocketSession.sendText(text: String) {
        runCatching { send(Frame.Text(text)) }
    }

    private fun pingEnvelope() =
        json.encodeToString(
            DeviceSyncEnvelope.serializer(),
            DeviceSyncEnvelope(
                type = DeviceSyncMessageTypes.PING,
                deviceId = deviceId,
                timestampMs = nowMillis(),
            ),
        )

    private fun handle(text: String) {
        val envelope =
            try {
                json.decodeFromString(DeviceSyncEnvelope.serializer(), text)
            } catch (_: Exception) {
                return
            }
        when (envelope.type) {
            DeviceSyncMessageTypes.PAIR_CODE ->
                envelope.code?.let { _events.tryEmit(DeviceSyncEvent.PairCode(it)) }

            DeviceSyncMessageTypes.PAIR_JOINED ->
                _events.tryEmit(
                    DeviceSyncEvent.Paired(
                        pairId = envelope.pairId.orEmpty(),
                        peerDeviceId = envelope.peerDeviceId.orEmpty(),
                        peerDeviceName = envelope.peerDeviceName.orEmpty(),
                        peerOnline = envelope.online ?: true,
                    ),
                )

            DeviceSyncMessageTypes.PAIR_ERROR ->
                _events.tryEmit(DeviceSyncEvent.Error(envelope.message ?: "pairing failed"))

            DeviceSyncMessageTypes.PONG -> {
                val sentAt = envelope.echoTimestampMs
                val serverAt = envelope.timestampMs
                if (sentAt != null && serverAt != null) {
                    val rtt = nowMillis() - sentAt
                    if (rtt >= 0) serverOffsetMsEstimate = serverAt - (sentAt + rtt / 2)
                }
            }

            DeviceSyncMessageTypes.SYNC ->
                envelope.snapshot?.let {
                    _events.tryEmit(DeviceSyncEvent.SnapshotReceived(envelope.fromDeviceId.orEmpty(), it))
                }

            DeviceSyncMessageTypes.NO_SNAPSHOT -> _events.tryEmit(DeviceSyncEvent.NoSnapshot)

            DeviceSyncMessageTypes.PRESENCE ->
                _events.tryEmit(
                    DeviceSyncEvent.Presence(
                        deviceId = envelope.deviceId.orEmpty(),
                        deviceName = envelope.deviceName.orEmpty(),
                        online = envelope.online == true,
                    ),
                )

            else -> Unit
        }
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val PING_INTERVAL_MS = 25_000L
    }
}
