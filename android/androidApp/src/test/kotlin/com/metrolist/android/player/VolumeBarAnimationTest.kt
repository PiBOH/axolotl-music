package com.metrolist.android.player

import androidx.compose.runtime.MonotonicFrameClock
import com.music.bitchord.ui.player.PlayerVolume
import com.music.bitchord.ui.player.SystemVolume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The volume bar must glide to a new level, not jump to it.
 *
 * The phone's media volume stays at 0 throughout this project's tests, so the
 * bar is driven here instead: a fake stream moves the level and the bar is read
 * frame by frame. A bar that snapped would already read the target on the first
 * frame.
 */
class VolumeBarAnimationTest {
    @Test
    fun theBarGlidesToTheNewLevel() = runTest {
        val clock = ManualFrameClock()
        val scope = CoroutineScope(backgroundScope.coroutineContext + clock)
        val system = FakeSystemVolume(0f)
        val volume = PlayerVolume(system, scope)

        // The player's own effect: every level the system reports is glided to.
        scope.launch { volume.glideTo(1f) }
        testScheduler.runCurrent()

        testScheduler.advanceTimeBy(120)
        val midway = volume.level.value
        assertTrue("the bar jumped to $midway after 120 ms", midway > 0.001f && midway < 0.99f)

        testScheduler.advanceTimeBy(300)
        assertEquals(1f, volume.level.value, 0.001f)
    }

    @Test
    fun theFingerIsNeverFought() = runTest {
        val clock = ManualFrameClock()
        val scope = CoroutineScope(backgroundScope.coroutineContext + clock)
        val system = FakeSystemVolume(0f)
        val volume = PlayerVolume(system, scope)

        volume.drag(0.5f)
        testScheduler.runCurrent()
        assertEquals(0.5f, volume.level.value, 0.001f)

        // The follow effect calls this on every step; a finger on the bar wins.
        scope.launch { volume.glideTo(0.9f) }
        testScheduler.advanceTimeBy(300)
        assertEquals(0.5f, volume.level.value, 0.001f)

        // Lifting the finger settles on the step the phone actually took.
        system.set(0.9f)
        volume.release()
        testScheduler.advanceTimeBy(300)
        assertEquals(0.9f, volume.level.value, 0.001f)
    }
}

/** A media stream that only moves when a test moves it. */
private class FakeSystemVolume(initial: Float) : SystemVolume {
    private val _level = MutableStateFlow(initial)
    override val level: StateFlow<Float> = _level.asStateFlow()

    override fun set(level: Float) {
        _level.value = level
    }

    override fun refresh() = Unit
}

/** One frame every 16 ms of virtual time, so an animation can be stepped. */
private class ManualFrameClock : MonotonicFrameClock {
    private var frameTimeNanos = 0L

    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
        delay(FRAME_MS)
        frameTimeNanos += FRAME_MS * 1_000_000L
        return onFrame(frameTimeNanos)
    }

    private companion object {
        const val FRAME_MS = 16L
    }
}
