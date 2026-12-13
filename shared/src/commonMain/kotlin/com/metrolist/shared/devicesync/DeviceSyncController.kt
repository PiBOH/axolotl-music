/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Pairing state of the Axolotl Music device-sync relay. It owns the persisted
 * pieces (device id, pair id, peer name) and turns the client's events into one
 * state the settings page renders. The relay's own state is the truth about
 * whether the two devices are paired; this class only remembers what the relay
 * told it, so a stale pair id is corrected on the next `pair_joined`.
 */

package com.metrolist.shared.devicesync

import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class DeviceSyncController(
    private val client: DeviceSyncClient,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    data class State(
        val enabled: Boolean = false,
        val connection: DeviceSyncConnectionState = DeviceSyncConnectionState.DISCONNECTED,
        val pairCode: String? = null,
        val pairId: String = "",
        /** The peer's own device id: `pairId` identifies the pairing, not a device. */
        val peerDeviceId: String = "",
        val peerName: String = "",
        val peerOnline: Boolean = false,
        val lastSnapshot: DeviceSyncSnapshot? = null,
        val message: String? = null,
    ) {
        val paired: Boolean get() = pairId.isNotEmpty()
    }

    private val settings = Settings.shared
    private val _state = MutableStateFlow(
        State(
            enabled = settings.deviceSyncEnabled,
            pairId = settings.deviceSyncPairId,
            peerDeviceId = settings.deviceSyncPeerDeviceId,
            peerName = settings.deviceSyncPeerName,
        ),
    )
    val state: StateFlow<State> = _state.asStateFlow()

    /**
     * One emission per snapshot the peer sent, in arrival order. The settings
     * page only renders [State.lastSnapshot]; the player listens here, so a
     * snapshot is applied once even when the page was opened later.
     */
    private val _incomingSnapshots = MutableSharedFlow<DeviceSyncSnapshot>(extraBufferCapacity = 8)
    val incomingSnapshots: SharedFlow<DeviceSyncSnapshot> = _incomingSnapshots

    val deviceName: String get() = client.deviceName
    val relayUrl: String get() = client.serverUrl

    /** This device's clock offset from the relay, learned from its pings. */
    val serverOffsetMs: Long get() = client.serverOffsetMs

    fun serverNowMs(): Long = Clock.System.now().toEpochMilliseconds() + serverOffsetMs

    /** When this device last pushed to the peer; an older snapshot is stale. */
    var lastLocalPushAtMs: Long = 0L
        private set

    private var eventsJob: Job? = null

    init {
        if (settings.deviceSyncDeviceId.isEmpty()) {
            settings.deviceSyncDeviceId = client.deviceId
        }
        eventsJob =
            scope.launch {
                client.state.collect { connection ->
                    _state.update { it.copy(connection = connection) }
                }
            }
        scope.launch {
            client.events.collect { event ->
                when (event) {
                    DeviceSyncEvent.Connected -> _state.update { it.copy(message = null) }
                    is DeviceSyncEvent.PairCode ->
                        _state.update { it.copy(pairCode = event.code, message = null) }
                    is DeviceSyncEvent.Paired -> {
                        settings.deviceSyncPairId = event.pairId
                        settings.deviceSyncPeerDeviceId = event.peerDeviceId
                        settings.deviceSyncPeerName = event.peerDeviceName
                        _state.update {
                            it.copy(
                                pairCode = null,
                                pairId = event.pairId,
                                peerDeviceId = event.peerDeviceId,
                                peerName = event.peerDeviceName,
                                peerOnline = event.peerOnline,
                                message = null,
                            )
                        }
                    }
                    is DeviceSyncEvent.SnapshotReceived -> {
                        _state.update { it.copy(lastSnapshot = event.snapshot, message = null) }
                        _incomingSnapshots.tryEmit(event.snapshot)
                    }
                    is DeviceSyncEvent.Presence -> {
                        val ownId = settings.deviceSyncDeviceId
                        val peerId = settings.deviceSyncPeerDeviceId
                        // This phone's own presence is not the peer's, and a
                        // pairing on an older build has no peer id yet: accept
                        // any other device only when the peer is unknown.
                        val aboutPeer =
                            event.deviceId.isNotEmpty() &&
                                event.deviceId != ownId &&
                                (peerId.isEmpty() || event.deviceId == peerId)
                        if (aboutPeer) {
                            _state.update {
                                it.copy(peerOnline = event.online, peerName = it.peerName.ifBlank { event.deviceName })
                            }
                        }
                    }
                    DeviceSyncEvent.NoSnapshot ->
                        _state.update { it.copy(message = "the other device has nothing to send yet") }
                    is DeviceSyncEvent.Error -> _state.update { it.copy(message = event.message) }
                }
            }
        }
        if (_state.value.enabled) client.connect()
    }

    fun setEnabled(enabled: Boolean) {
        settings.deviceSyncEnabled = enabled
        _state.update { it.copy(enabled = enabled, message = null) }
        if (enabled) client.connect() else client.disconnect()
    }

    /** Ask the relay for a code to type on the other device. */
    fun requestPairingCode() {
        ensureConnected()
        client.requestPairingCode()
    }

    fun joinPair(code: String) {
        if (code.length < PAIR_CODE_LENGTH) {
            _state.update { it.copy(message = "the code is $PAIR_CODE_LENGTH digits") }
            return
        }
        ensureConnected()
        client.joinPair(code)
    }

    fun sendPlayback(playback: DeviceSyncPlayback?) {
        ensureConnected()
        lastLocalPushAtMs = Clock.System.now().toEpochMilliseconds()
        client.pushSnapshot(
            DeviceSyncSnapshot(
                deviceId = settings.deviceSyncDeviceId,
                deviceName = deviceName,
                updatedAt = Clock.System.now().toEpochMilliseconds(),
                playback = playback,
            ),
        )
    }

    fun pullSnapshot() {
        ensureConnected()
        client.pullSnapshot()
    }

    fun unpair() {
        settings.deviceSyncPairId = ""
        settings.deviceSyncPeerDeviceId = ""
        settings.deviceSyncPeerName = ""
        if (_state.value.enabled) {
            ensureConnected()
            client.unpair()
        }
        _state.update {
            it.copy(
                pairId = "",
                peerDeviceId = "",
                peerName = "",
                peerOnline = false,
                pairCode = null,
                lastSnapshot = null,
            )
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun ensureConnected() {
        if (!_state.value.enabled) setEnabled(true) else client.connect()
    }

    private companion object {
        const val PAIR_CODE_LENGTH = 6
    }
}
