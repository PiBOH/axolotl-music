/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Wire protocol of the Axolotl Music device-sync relay. The message strings and
 * the field names are the relay's, not this module's: they are the same ones the
 * desktop edition sends (`sync/src/main/kotlin/com/piboh/axolotl/sync/`), so a
 * phone and a desktop pair with each other through `sync-server/`.
 */

package com.metrolist.shared.devicesync

import kotlinx.serialization.Serializable

/** The relay this app talks to unless the server is overridden. */
const val DEFAULT_DEVICE_SYNC_RELAY = "wss://axolotl-device-sync.onrender.com"

object DeviceSyncMessageTypes {
    // Client -> Server
    const val PAIR_REQUEST = "pair_request"
    const val PAIR_JOIN = "pair_join"
    const val SYNC_PUSH = "sync_push"
    const val SYNC_PULL = "sync_pull"
    const val UNPAIR = "unpair"
    const val PING = "ping"

    // Server -> Client
    const val PAIR_CODE = "pair_code"
    const val PAIR_JOINED = "pair_joined"
    const val PAIR_ERROR = "pair_error"
    const val SYNC = "sync"
    const val NO_SNAPSHOT = "no_snapshot"
    const val PONG = "pong"
    const val PRESENCE = "presence"
}

/**
 * The single envelope every message uses; [type] decides how the rest of the
 * fields are read. Unknown fields are ignored on both ends.
 */
@Serializable
data class DeviceSyncEnvelope(
    val type: String,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val code: String? = null,
    val pairId: String? = null,
    val peerDeviceId: String? = null,
    val peerDeviceName: String? = null,
    val fromDeviceId: String? = null,
    val snapshot: DeviceSyncSnapshot? = null,
    val message: String? = null,
    val timestampMs: Long? = null,
    val echoTimestampMs: Long? = null,
    val online: Boolean? = null,
)

/**
 * The unit of synchronization. The phone sends the playback it is playing and
 * reads whatever the desktop pushed; the library fields stay empty here because
 * the phone's library is its own database and is not shared over the relay.
 */
@Serializable
data class DeviceSyncSnapshot(
    val deviceId: String = "",
    val deviceName: String = "",
    val updatedAt: Long = 0L,
    val settings: Map<String, String> = emptyMap(),
    val playback: DeviceSyncPlayback? = null,
)

/** Playback / resume state, in the same shape the desktop reads and writes. */
@Serializable
data class DeviceSyncPlayback(
    val trackId: String? = null,
    val trackTitle: String? = null,
    val positionMs: Long = 0L,
    val positionAtMs: Long = 0L,
    val userSeek: Boolean = false,
    val isResolving: Boolean = false,
    val isPlaying: Boolean = false,
    val volume: Float? = null,
    val repeatMode: String? = null,
    val isShuffle: Boolean? = null,
    val queue: List<DeviceSyncTrack> = emptyList(),
    val queueIndex: Int = -1,
    val queueTitle: String? = null,
    val queueUpdatedAt: Long = 0L,
)

@Serializable
data class DeviceSyncTrack(
    val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val thumbnail: String? = null,
    val durationMs: Long = 0L,
)
