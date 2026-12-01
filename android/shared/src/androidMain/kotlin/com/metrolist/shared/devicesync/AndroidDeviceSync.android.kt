/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.devicesync

import com.metrolist.shared.deviceconnect.getDeviceModelString
import com.metrolist.shared.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import kotlin.random.Random

/**
 * The one device-sync client of the process. The relay connection belongs to the
 * app, not to a screen: the settings page only renders what it reports, and the
 * pairing survives leaving the page because the socket is not tied to it.
 */
object AndroidDeviceSync {
    private val httpClient: HttpClient by lazy {
        HttpClient(OkHttp) {
            install(WebSockets)
            // The relay sleeps on its free plan; the first handshake can take
            // most of a minute while the service wakes up.
            engine {
                config {
                    pingInterval(30, java.util.concurrent.TimeUnit.SECONDS)
                    connectTimeout(75, java.util.concurrent.TimeUnit.SECONDS)
                }
            }
        }
    }

    val controller: DeviceSyncController by lazy {
        val storedId = Settings.shared.deviceSyncDeviceId
        val deviceId = storedId.ifBlank { newDeviceId().also { Settings.shared.deviceSyncDeviceId = it } }
        DeviceSyncController(
            DeviceSyncClient(
                httpClient = httpClient,
                serverUrl = DEFAULT_DEVICE_SYNC_RELAY,
                deviceId = deviceId,
                deviceName = getDeviceModelString(),
            ),
        )
    }

    private fun newDeviceId(): String {
        val bytes = ByteArray(16).also { Random.nextBytes(it) }
        return bytes.joinToString("") { byte -> ((byte.toInt() and 0xFF) + 0x100).toString(16).substring(1) }
    }
}
