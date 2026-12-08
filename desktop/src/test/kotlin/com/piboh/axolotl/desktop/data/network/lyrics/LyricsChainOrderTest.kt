package com.piboh.axolotl.desktop.data.network.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals

/** The chain [LyricsProvidersClient.fetch] walks, as an assertion instead of a print. */
class LyricsChainOrderTest {

    @Test
    fun theUpstreamSourceLeadsWhateverOrderTheProfileSaved() {
        val saved = listOf("YouLyPlus", "Kugou", "LrcLib", "SimpMusic")

        assertEquals(
            listOf("LrcLib", "YouLyPlus", "Kugou", "SimpMusic"),
            LyricsProvidersClient.resolveOrder(saved)
        )
    }

    @Test
    fun theRestKeepsTheOrderTheProfileSaved() {
        val saved = listOf("SimpMusic", "Kugou", "LrcLib", "YouLyPlus")

        assertEquals(
            listOf("LrcLib", "SimpMusic", "Kugou", "YouLyPlus"),
            LyricsProvidersClient.resolveOrder(saved)
        )
    }

    @Test
    fun aDefaultProfileStartsWithTheUpstreamSource() {
        val order = LyricsProvidersClient.resolveOrder(LyricsProvidersClient.DEFAULT_ENABLED)

        assertEquals("LrcLib", order.first())
        assertEquals(LyricsProvidersClient.DEFAULT_ORDER, order)
    }

    @Test
    fun aProviderTheProfileTurnedOffIsNotWalked() {
        val saved = listOf("LrcLib", "YouLyPlus")

        assertEquals(
            listOf("LrcLib", "YouLyPlus"),
            LyricsProvidersClient.resolveOrder(saved)
        )
    }

    @Test
    fun withoutTheUpstreamSourceTheChainIsTheSavedOne() {
        val saved = listOf("YouLyPlus", "Kugou")

        assertEquals(
            listOf("YouLyPlus", "Kugou"),
            LyricsProvidersClient.resolveOrder(saved)
        )
    }
}
