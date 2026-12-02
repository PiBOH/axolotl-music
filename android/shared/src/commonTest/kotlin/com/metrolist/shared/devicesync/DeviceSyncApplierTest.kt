/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.devicesync

import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceSyncApplierTest {
    private class FakeSink(playing: Boolean = false) : DeviceSyncSink {
        private var songs: List<SongItem> = emptyList()
        private var index = -1
        private var playing = playing
        private var position = 0L
        var loading = false
        var playCalls = 0
        val seeks = mutableListOf<Long>()
        val playFlags = mutableListOf<Boolean>()

        override val queueIds: List<String> get() = songs.map { it.id }
        override val currentTrackId: String? get() = songs.getOrNull(index)?.id
        override val isPlaying: Boolean get() = playing
        override val isLoading: Boolean get() = loading

        override fun currentPositionMs(): Long = position

        override suspend fun playQueue(
            items: List<SongItem>,
            index: Int,
            title: String?,
        ): Boolean {
            songs = items
            this.index = index
            playCalls++
            return true
        }

        override fun seekTo(positionMs: Long) {
            seeks += positionMs
            position = positionMs
        }

        override fun setPlaying(playing: Boolean) {
            playFlags += playing
            this.playing = playing
        }
    }

    private fun track(id: String) = DeviceSyncTrack(id = id, title = id.uppercase())

    private fun snapshot(
        updatedAt: Long,
        playback: DeviceSyncPlayback,
    ) = DeviceSyncSnapshot(deviceId = "desktop", deviceName = "Desktop", updatedAt = updatedAt, playback = playback)

    @Test
    fun aReceivedSnapshotSetsTheQueueTheIndexAndTheExactSeek() = runTest {
        val sink = FakeSink()
        val applied =
            DeviceSyncApplier(sink, settleMs = 0L).apply(
                snapshot(
                    updatedAt = 5_000L,
                    playback =
                        DeviceSyncPlayback(
                            trackId = "b",
                            trackTitle = "B",
                            positionMs = 42_123L,
                            userSeek = true,
                            isPlaying = false,
                            queue = listOf(track("a"), track("b")),
                            queueIndex = 1,
                        ),
                ),
                serverNowMs = { 999_999L },
                lastLocalPushAtMs = 0L,
            )
        assertTrue(applied)
        assertEquals(listOf("a", "b"), sink.queueIds, "the peer's queue replaces the phone's")
        assertEquals("b", sink.currentTrackId, "the peer's index is the current track")
        assertEquals(listOf(42_123L), sink.seeks, "userSeek lands exactly, not rounded or clamped")
        assertTrue(sink.playFlags.isEmpty(), "a paused peer leaves the phone paused")
    }

    @Test
    fun anOlderSnapshotIsIgnored() = runTest {
        val sink = FakeSink()
        val applier = DeviceSyncApplier(sink, settleMs = 0L)
        applier.apply(
            snapshot(5_000L, DeviceSyncPlayback(trackId = "a", queue = listOf(track("a")), queueIndex = 0)),
            serverNowMs = { 0L },
            lastLocalPushAtMs = 0L,
        )
        val applied =
            applier.apply(
                snapshot(
                    1_000L,
                    DeviceSyncPlayback(trackId = "c", positionMs = 1L, userSeek = true, queue = listOf(track("c")), queueIndex = 0),
                ),
                serverNowMs = { 0L },
                lastLocalPushAtMs = 0L,
            )
        assertFalse(applied, "last-write-wins on updatedAt")
        assertEquals(listOf("a"), sink.queueIds)
        assertEquals(1, sink.playCalls)
        assertTrue(sink.seeks.isEmpty())
    }

    @Test
    fun nothingStartsPlayingWhileThePeerIsResolving() = runTest {
        val sink = FakeSink(playing = false)
        DeviceSyncApplier(sink, settleMs = 0L).apply(
            snapshot(5_000L, DeviceSyncPlayback(trackId = "a", isPlaying = true, isResolving = true)),
            serverNowMs = { 0L },
            lastLocalPushAtMs = 0L,
        )
        assertTrue(sink.playFlags.isEmpty(), "isResolving: the audio is not ready, so nothing starts")
    }

    @Test
    fun anEchoOfThisDevicesOwnPushIsIgnored() = runTest {
        val sink = FakeSink()
        val applied =
            DeviceSyncApplier(sink, settleMs = 0L).apply(
                snapshot(5_000L, DeviceSyncPlayback(trackId = "a", queue = listOf(track("a")), queueIndex = 0)),
                serverNowMs = { 0L },
                lastLocalPushAtMs = 5_000L,
            )
        assertFalse(applied)
        assertEquals(0, sink.playCalls)
    }
}
