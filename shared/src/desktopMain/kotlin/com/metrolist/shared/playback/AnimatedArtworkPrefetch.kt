package com.metrolist.shared.playback

import com.metrolist.shared.playback.ffmpeg.LoopingVideoInput

suspend fun prefetchAnimatedArtworkMedia(
    url: String,
    headers: Map<String, String> = emptyMap(),
): Boolean = LoopingVideoInput(url, headers).use { it.prefetch() }
