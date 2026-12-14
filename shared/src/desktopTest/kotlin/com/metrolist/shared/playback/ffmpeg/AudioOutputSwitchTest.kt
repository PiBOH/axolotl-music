package com.metrolist.shared.playback.ffmpeg

import com.metrolist.shared.equalizer.EqualizerConfiguration
import java.lang.reflect.Proxy
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.Mixer
import javax.sound.sampled.SourceDataLine
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Opening the line again is what a live device change does: the second call
 * must reach the newly named mixer, and a name that no longer exists must fall
 * back to the system default instead of failing.
 */
class AudioOutputSwitchTest {
    private fun mixer(name: String): Mixer.Info = object : Mixer.Info(name, "$name output", "test", "1.0") {}

    private fun silentLine(): SourceDataLine =
        Proxy.newProxyInstance(
            SourceDataLine::class.java.classLoader,
            arrayOf(SourceDataLine::class.java),
        ) { _, method, _ ->
            when {
                method.name == "isOpen" -> false
                method.returnType == java.lang.Boolean.TYPE -> true
                method.returnType == java.lang.Integer.TYPE -> 0
                method.returnType == java.lang.Long.TYPE -> 0L
                method.returnType == java.lang.Float.TYPE -> 0f
                else -> null
            }
        } as SourceDataLine

    @Test
    fun reopensOnTheNewMixerAndFallsBackWhenItIsGone() {
        val format = AudioFormat(44_100f, 16, 2, true, false)
        val mixers = listOf(mixer("Matrix"), mixer("Headset"))
        val opened = mutableListOf<String?>()

        fun open(preferred: String) =
            openAudioLine(
                format,
                8192,
                "Windows",
                null,
                { mixers },
                { chosen, _ ->
                    opened += chosen?.name
                    silentLine()
                },
                {},
                preferred,
            )

        open("Headset")
        open("Matrix")
        open("Unplugged")

        assertEquals(listOf("Headset", "Matrix", null), opened)
    }

    @Test
    fun rendererReopensItsLine() {
        val lines = mutableListOf<SourceDataLine>()
        val renderer =
            AudioRenderer(
                44_100,
                2,
                { _, _ -> silentLine().also(lines::add) },
                { EqualizerConfiguration(null, 0.0) },
                { false to false },
            )

        assertEquals(1, lines.size)
        assertEquals(true, renderer.switchAudioOutput())
        assertEquals(2, lines.size)
    }
}
