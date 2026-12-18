package com.metrolist.shared.youtube.playback

/**
 * Desktop installs the BitChord-backed audio resolver here so the shared Koin
 * module can stay platform-neutral: Android and iOS keep [DefaultStreamResolver]
 * while the desktop app wraps it before playback starts.
 */
object StreamResolverDecorator {
    var decorate: ((StreamResolver) -> StreamResolver)? = null
}
