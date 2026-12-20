package com.metrolist.desktop.sync

import com.metrolist.shared.settings.Settings
import com.piboh.axolotl.sync.PlaybackSnapshot
import com.piboh.axolotl.sync.SyncConnectionState
import com.piboh.axolotl.sync.TrackRef
import com.russhwolf.settings.MapSettings
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class DesktopDeviceSyncTest {
    @BeforeTest
    fun setUp() {
        Settings.replaceSharedForTest(Settings(MapSettings()))
    }

    @AfterTest
    fun tearDown() {
        Settings.replaceSharedForTest(null)
    }

    @Test
    fun identityFileKeepsForeignKeysAndGeneratesIdOnce() {
        val file = File(Files.createTempDirectory("axolotl-sync-id").toFile(), "device-sync.json")
        file.writeText("""{"deviceName":"Desk","pairId":"pair-1","other":"keep"}""")
        val store = SyncIdentityFile(file)
        val first = store.load()
        assertTrue(first.deviceId.isNotBlank())
        assertEquals("Desk", first.deviceName)
        assertEquals("pair-1", first.pairId)
        assertTrue(first.sharingEnabled)

        val updated = store.update { it.copy(pairId = "pair-2", sharingEnabled = false) }
        assertEquals("pair-2", updated.pairId)
        val text = file.readText()
        assertTrue(text.contains("\"other\""))
        assertTrue(text.contains("keep"))
        assertEquals(first.deviceId, store.load().deviceId)
        assertEquals(false, store.load().sharingEnabled)
    }

    @Test
    fun lanPairAndPlaybackSync() =
        runBlocking {
            val dir = Files.createTempDirectory("axolotl-sync-lan").toFile()
            val a = DesktopSyncManager(SyncIdentityFile(File(dir, "a.json")), databaseProvider = { null })
            val b = DesktopSyncManager(SyncIdentityFile(File(dir, "b.json")), databaseProvider = { null })
            try {
                a.start()
                b.start()

                a.beginPairing("lan", "")
                val code = withTimeout(15_000) { a.pairingCode.filterNotNull().first() }
                assertEquals(6, code.length)
                val lanUrl = a.lanAddress.value
                assertTrue(lanUrl.startsWith("ws://"), "LAN address should be a websocket URL, got $lanUrl")

                b.beginPairing("relay", lanUrl)
                withTimeout(15_000) {
                    b.connectionState.filter { it == SyncConnectionState.CONNECTED }.first()
                }
                b.joinPair(code)
                withTimeout(15_000) { a.pairId.filter { it.isNotEmpty() }.first() }
                withTimeout(15_000) { b.pairId.filter { it.isNotEmpty() }.first() }
                assertEquals(a.pairId.value, b.pairId.value)

                val received = CompletableDeferred<PlaybackSnapshot>()
                val collector =
                    launch(Dispatchers.Default) {
                        received.complete(b.incomingPlayback.first())
                    }
                withTimeout(20_000) {
                    while (!received.isCompleted) {
                        a.updatePlayback(
                            PlaybackSnapshot(
                                trackId = "track-1",
                                trackTitle = "Track One",
                                positionMs = 4_000L,
                                positionAtMs = System.currentTimeMillis(),
                                isPlaying = true,
                                queue = listOf(TrackRef("track-1", "Track One")),
                                queueIndex = 0,
                            ),
                        )
                        delay(300)
                    }
                }
                collector.cancel()
                val snapshot = received.await()
                assertEquals("track-1", snapshot.trackId)
                assertEquals("Track One", snapshot.trackTitle)
                assertTrue(snapshot.positionMs >= 4_000L)
                assertTrue(snapshot.positionAtMs > 0L)
                assertTrue(b.effectivePosition(snapshot) >= snapshot.positionMs)
            } finally {
                a.shutdown()
                b.shutdown()
            }
        }
}
