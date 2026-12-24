package com.metrolist.shared.youtube.playback

/**
 * Android installs the BitChord-backed audio resolver here so the shared Koin
 * module stays platform-neutral, matching the desktop edition. When no
 * decorator is installed the module uses [DefaultStreamResolver] directly.
 */
object StreamResolverDecorator {
    var decorate: ((StreamResolver) -> StreamResolver)? = null
}
