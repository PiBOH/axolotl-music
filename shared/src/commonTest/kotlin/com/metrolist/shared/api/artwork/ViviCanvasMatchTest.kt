package com.metrolist.shared.api.artwork

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ViviCanvasMatchTest {
    private val items =
        listOf(
            MotionCanvasSources.ViviItem(
                song = "México en la Piel (Edición Diamante)",
                artist = "Luis Miguel",
                album = "México en la Piel",
                url = "https://example.test/canvas.mp4",
            ),
        )

    @Test
    fun normalisationFoldsCaseDiacriticsAndPunctuation() {
        assertEquals(
            "mexico en la piel edicion diamante",
            normalizeForMatch("México en la Piel (Edición Diamante)"),
        )
        assertEquals("cancion", normalizeForMatch("canción"))
    }

    @Test
    fun strictThreeWayMatchNeedsTitleArtistAndAlbum() {
        val matched =
            matchViviItem(
                items = items,
                title = "Mexico en la Piel (edicion diamante)",
                artist = "Luis Miguel",
                album = "Mexico en la Piel",
            )
        assertNotNull(matched)
        assertEquals("https://example.test/canvas.mp4", matched.url)

        assertNull(
            matchViviItem(
                items = items,
                title = "Mexico en la Piel (edicion diamante)",
                artist = "Luis Miguel",
                album = "A Different Album",
            ),
        )
        assertNull(
            matchViviItem(
                items = items,
                title = "Mexico en la Piel (edicion diamante)",
                artist = "Another Artist",
                album = "Mexico en la Piel",
            ),
        )
    }
}
