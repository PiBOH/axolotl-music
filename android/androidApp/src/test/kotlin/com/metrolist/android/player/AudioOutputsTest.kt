package com.metrolist.android.player

import com.metrolist.android.ui.player.distinctAudioOutputs
import com.music.bitchord.ui.player.AudioOutputDevice
import com.music.bitchord.ui.player.AudioOutputKind
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * One row per physical output, and no real device hidden behind another.
 *
 * The phone stays at volume 0 in every test here; this one does not touch the
 * stream at all, it reads the list the output sheet will draw.
 */
class AudioOutputsTest {
    @Test
    fun oneRowPerPairOfBuds() {
        // A Bluetooth headset reaches the app twice: the A2DP sink and the SCO
        // link are the same pair, with the same product name.
        val devices =
            listOf(
                device(1, "WF-C510", AudioOutputKind.BLUETOOTH),
                device(2, "WF-C510", AudioOutputKind.BLUETOOTH),
            )

        assertEquals(listOf(1), distinctAudioOutputs(devices).map { it.id })
    }

    @Test
    fun differentDevicesStaySeparate() {
        val devices =
            listOf(
                device(1, "", AudioOutputKind.PHONE),
                device(2, "WF-C510", AudioOutputKind.BLUETOOTH),
                device(3, "WH-1000XM5", AudioOutputKind.BLUETOOTH),
            )

        assertEquals(listOf(1, 2, 3), distinctAudioOutputs(devices).map { it.id })
    }

    private fun device(
        id: Int,
        name: String,
        kind: AudioOutputKind,
    ) = AudioOutputDevice(id = id, name = name, kind = kind)
}
