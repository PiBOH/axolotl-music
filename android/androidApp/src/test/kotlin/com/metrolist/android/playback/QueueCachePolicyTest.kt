package com.metrolist.android.playback

import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueCachePolicyTest {
    private fun song(
        id: String,
        local: Boolean = false,
        unavailable: Boolean = false,
    ) = SongItem(
        id = id,
        title = id,
        artists = listOf(ArtistTiny(null, "Artist")),
        thumbnail = null,
        album = null,
        isLocal = local,
        isUnavailable = unavailable,
    )

    @Test
    fun targetsStartAfterCurrentSkipLocalAndUnavailableAndDedupeAndLimit() {
        val queue =
            listOf(
                song("current"),
                song("local", local = true),
                song("next1"),
                song("next2"),
                song("missing", unavailable = true),
                song("next2"),
                song("next3"),
                song("next4"),
                song("next5"),
                song("next6"),
            )
        assertEquals(
            listOf("next1", "next2", "next3", "next4", "next5"),
            queueCacheTargets(queue, currentIndex = 0).map { it.id },
        )
    }

    @Test
    fun pipelineRunsStagesInOrderAndSkipsDisabledStages() =
        runBlocking {
            val targets = listOf(song("a"), song("b"))
            val events = mutableListOf<String>()
            runQueueCachePipeline(
                targets = targets,
                settings = QueueCacheSettings(audioEnabled = true, videoEnabled = true, artworkEnabled = true, canvasEnabled = true),
                cacheAudio = { events += "audio:${it.id}" },
                cacheVideo = { events += "video:${it.id}" },
                cacheArtwork = { events += "artwork:${it.id}" },
                cacheCanvas = { events += "canvas:${it.id}" },
            )
            assertEquals(
                listOf(
                    "audio:a",
                    "audio:b",
                    "video:a",
                    "video:b",
                    "artwork:a",
                    "artwork:b",
                    "canvas:a",
                    "canvas:b",
                ),
                events,
            )
            events.clear()
            runQueueCachePipeline(
                targets = targets,
                settings = QueueCacheSettings(audioEnabled = true, canvasEnabled = true),
                cacheAudio = { events += "audio:${it.id}" },
                cacheVideo = { events += "video:${it.id}" },
                cacheArtwork = { events += "artwork:${it.id}" },
                cacheCanvas = { events += "canvas:${it.id}" },
            )
            assertEquals(listOf("audio:a", "audio:b", "canvas:a", "canvas:b"), events)
        }
}
