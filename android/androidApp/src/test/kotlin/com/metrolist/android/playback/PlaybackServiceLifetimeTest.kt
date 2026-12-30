package com.metrolist.android.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackServiceLifetimeTest {
    @Test
    fun activePlaybackSurvivesTaskClearWhenSavedStopOnTaskClearIsTrue() =
        runTest {
            val taskRemoved = MutableStateFlow(false)
            val playbackRequired = MutableStateFlow(true)
            val stopOnTaskClear = MutableStateFlow(true)
            var stops = 0
            val job =
                backgroundScope.launch {
                    observePlaybackServiceLifetime(taskRemoved, playbackRequired, stopOnTaskClear) { stops++ }
                }
            runCurrent()

            taskRemoved.value = true
            runCurrent()
            advanceTimeBy(60_000)
            runCurrent()
            assertEquals(0, stops)

            // Once playback ends or pauses, the saved setting still lets the service stop.
            playbackRequired.value = false
            runCurrent()
            assertEquals(1, stops)
            job.cancel()
        }

    @Test
    fun inactiveServiceStopsImmediatelyWhenStopOnTaskClearIsTrue() =
        runTest {
            val taskRemoved = MutableStateFlow(false)
            val playbackRequired = MutableStateFlow(false)
            val stopOnTaskClear = MutableStateFlow(true)
            var stops = 0
            val job =
                backgroundScope.launch {
                    observePlaybackServiceLifetime(taskRemoved, playbackRequired, stopOnTaskClear) { stops++ }
                }
            runCurrent()

            taskRemoved.value = true
            runCurrent()
            assertEquals(1, stops)
            job.cancel()
        }

    @Test
    fun inactiveServiceWaitsSixtySecondsWhenStopOnTaskClearIsFalse() =
        runTest {
            val taskRemoved = MutableStateFlow(false)
            val playbackRequired = MutableStateFlow(false)
            val stopOnTaskClear = MutableStateFlow(false)
            var stops = 0
            val job =
                backgroundScope.launch {
                    observePlaybackServiceLifetime(taskRemoved, playbackRequired, stopOnTaskClear) { stops++ }
                }
            runCurrent()

            taskRemoved.value = true
            runCurrent()
            advanceTimeBy(59_999)
            runCurrent()
            assertEquals(0, stops)

            advanceTimeBy(1)
            runCurrent()
            assertEquals(1, stops)
            job.cancel()
        }
}
