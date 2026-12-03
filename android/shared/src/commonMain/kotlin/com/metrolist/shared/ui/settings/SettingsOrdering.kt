package com.metrolist.shared.ui.settings

internal fun List<SettingsGroupRegistration>.prioritized(page: SettingsPageId): List<SettingsGroupRegistration> {
    // The section order of every page lives in `SettingsLayout`, one table for
    // the whole screen set; this helper only applies it and keeps the sections
    // that fit nowhere else at the end.
    val groupOrder = SettingsLayout.sectionOrder(page)
    return sortedWith(
        compareBy(
            { SettingsLayout.isTrailing(it.id) },
            { groupOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE },
        ),
    ).map { group ->
        val itemOrder =
            when (page to group.id) {
                SettingsPageId.APPEARANCE to "theme" -> {
                    listOf(
                        "themeMode",
                        "matugen",
                        "materialYou",
                        "themeColor",
                        "dynamicTheme",
                        "paletteStyle",
                        "fonts",
                        "appIcon",
                    )
                }

                SettingsPageId.APPEARANCE to "tabs" -> {
                    listOf(
                        "defaultOpenTab",
                        "showHomeTab",
                        "showSearchTab",
                        "showLibraryTab",
                        "slimNavigation",
                        "forceBottomNavBar",
                        "voiceSearch",
                    )
                }

                SettingsPageId.PLAYER to "audio" -> {
                    listOf(
                        "audioQuality",
                        "seekDuration",
                        "playbackSpeed",
                        "sponsorBlockEnabled",
                        "skipSilence",
                        "skipSilenceInstant",
                        "autoSkipOnError",
                        "keepPausedOnSongChange",
                        "playbackPitch",
                        "varispeed",
                        "audioTrackPlaybackParams",
                    )
                }

                SettingsPageId.PLAYER to "queue" -> {
                    listOf(
                        "autoLoadMore",
                        "classicRecommendations",
                        "autoDownloadOnLike",
                        "autoDownloadSavedCollections",
                        "persistentQueue",
                        "promptContinuePlayback",
                        "rememberShuffleRepeat",
                        "persistentShuffle",
                        "legacyShuffle",
                        "preventDuplicates",
                    )
                }

                SettingsPageId.CONTENT to "localization" -> {
                    listOf("appLanguage", "contentLanguage", "contentCountry")
                }

                SettingsPageId.CONTENT to "filtering" -> {
                    listOf(
                        "hideExplicit",
                        "hideVideoSongs",
                        "hideNonMusicalVideos",
                        "hidePodcasts",
                        "hidePlaylistRecommendations",
                        "blockAiArtists",
                        "hideShortSongs",
                        "minimumDuration",
                        "explicitOnly",
                    )
                }

                SettingsPageId.LYRICS to "behavior" -> {
                    listOf("showLyricsOnPlayer", "activeLyricsAboveArtwork", "lyricsAutoScroll", "lyricsClickToSeek", "hideStatusBar")
                }

                SettingsPageId.LYRICS to "display" -> {
                    listOf(
                        "lyricsTextSize",
                        "lyricsColor",
                        "lyricsAnimation",
                        "lyricsAlwaysShowBackgroundLines",
                        "lyricsLineSpacing",
                        "subtitleTextSize",
                    )
                }

                SettingsPageId.LYRICS to "accessibility" -> {
                    listOf("lyricsActiveByRealTiming", "lyricsProgressiveBlur", "lyricsPlusLighter")
                }

                SettingsPageId.PRIVACY to "history" -> {
                    listOf(
                        "pauseListenHistory",
                        "pauseSearchHistory",
                        "hideRecentSearches",
                        "clearSearchHistory",
                        "blockScreenshots",
                        "historyPlaylists",
                        "historyDuration",
                        "queueOfflineHistory",
                    )
                }

                SettingsPageId.FONTS to "fonts" -> {
                    listOf("importFont", "resetFont")
                }

                SettingsPageId.PLAYER_STYLE to "layout" -> {
                    listOf(
                        "playerType",
                        "playerThumbnailStyle",
                        "roundedPlayButton",
                        "immersivePlayer",
                        "showPlayerCastButton",
                        "musicVideoPlaybackEnabled",
                        "showPlayerVideoButton",
                        "musicVideoQuality",
                    )
                }

                SettingsPageId.LYRICS_AI_TRANSLATION to "runtime" -> {
                    listOf(
                        "translationEnabled",
                        "targetLanguage",
                        "activationMode",
                        "translationMode",
                    )
                }

                else -> {
                    emptyList()
                }
            }
        group.copy(items = group.items.sortedBy { itemOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE })
    }
}
