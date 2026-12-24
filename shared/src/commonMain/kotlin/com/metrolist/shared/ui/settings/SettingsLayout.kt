/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.settings

/**
 * The settings structure, written as one table.
 *
 * Every page names its sections in the order the screen draws them, so the
 * order of a page is readable in one place instead of being spread over the
 * registration files. The shape is this project's own: four root groups, and
 * inside each page the sections that belong together, from the thing the user
 * changes most often to the options that belong to no other section.
 *
 * A section a page declares but this table does not name keeps its declared
 * position after the named ones, and `misc`/`device` always close a page: they
 * collect the options that fit nowhere else, so they read last.
 */
internal object SettingsLayout {
    private val trailingSections = setOf("misc", "device")

    /**
     * Section ids per page, in draw order.
     *
     * Some pages register the same section id twice inside mutually exclusive
     * branches (the desktop and phone halves of Appearance). Listing it once is
     * correct: only the branch the platform takes is ever composed.
     */
    private val sections: Map<SettingsPageId, List<String>> =
        mapOf(
            SettingsPageId.APPEARANCE to
                listOf("theme", "appLogo", "libraryGrid", "displayDensity", "tabs", "playerAppearance", "gestures", "desktopLayouts"),
            SettingsPageId.FONTS to listOf("fonts", "downloads"),
            SettingsPageId.THEME_COLORS to listOf("theme"),
            SettingsPageId.SPONSOR_BLOCK to listOf("sponsorBlock"),
            SettingsPageId.PLAYER to listOf("audio", "sound", "queue", "cast"),
            SettingsPageId.PLAYER_STYLE to listOf("layout", "background", "progress"),
            SettingsPageId.PLAYER_ARTWORK to listOf("animatedCovers", "artistArtwork"),
            SettingsPageId.MINI_PLAYER_STYLE to listOf("style", "expressiveControls", "controls"),
            SettingsPageId.CONTENT to
                listOf("youtubeAccount", "localization", "filtering", "artistSources", "sharing"),
            SettingsPageId.LYRICS to
                listOf("behavior", "display", "alignment", "accessibility", "lyricsAdvanced"),
            SettingsPageId.LYRICS_SOURCES to listOf("fetchedLyrics"),
            SettingsPageId.LYRICS_AI_TRANSLATION to
                listOf("setup", "runtime", "provider", "connection", "models", "connectionTest"),
            SettingsPageId.LYRICS_ROMANIZATION to listOf("display"),
            SettingsPageId.PRIVACY to listOf("history", "blocklists", "diagnostics"),
            SettingsPageId.HIDDEN_HOME_ITEMS to listOf("hiddenHomeItems"),
            SettingsPageId.HIDDEN_LIBRARY_ITEMS to listOf("hiddenItems"),
            SettingsPageId.BLOCKED_ARTISTS to listOf("blockedArtists"),
            SettingsPageId.BLOCKED_SONGS to listOf("blockedSongs"),
            SettingsPageId.DEVICE_SYNC to listOf("deviceSyncMaster", "deviceSyncRelay", "deviceSyncJoin"),
        )

    /**
     * Row ids per page and section, in draw order.
     *
     * The reference edition's order applies to every row it lists; the rows
     * only this fork has follow, in the order the app shipped them, and a
     * section the reference does not cover keeps its current order.
     */
    private val rows: Map<SettingsPageId, Map<String, List<String>>> =
        mapOf(
            SettingsPageId.APPEARANCE to
                mapOf(
                    // reference order, then the rows only this fork has
                    "tabs" to
                        listOf(
                            "defaultOpenTab",
                            "slimNavigation",
                            "showHomeTab",
                            "showSearchTab",
                            "showLibraryTab",
                            "forceBottomNavBar",
                            "voiceSearch",
                        ),
                    // the reference opens Theme & Colors from a row here
                    "theme" to
                        listOf(
                            "themeColors",
                            "fonts",
                        ),
                ),
            SettingsPageId.THEME_COLORS to
                mapOf(
                    // current order: the reference arranges its own theme page
                    "theme" to
                        listOf(
                            "themeMode",
                            "matugen",
                            "materialYou",
                            "themeColor",
                            "dynamicTheme",
                            "paletteStyle",
                            "wrappedStyle",
                        ),
                ),
            SettingsPageId.CONTENT to
                mapOf(
                    // reference order, then the rows only this fork has
                    "filtering" to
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
                        ),
                    // reference order, then the rows only this fork has
                    "localization" to
                        listOf(
                            "contentLanguage",
                            "contentCountry",
                            "appLanguage",
                        ),
                ),
            SettingsPageId.FONTS to
                mapOf(
                    // current order: the reference lists none of these rows
                    "fonts" to
                        listOf(
                            "importFont",
                            "resetFont",
                        ),
                ),
            SettingsPageId.LYRICS to
                mapOf(
                    // current order: the reference lists none of these rows
                    "accessibility" to
                        listOf(
                            "lyricsActiveByRealTiming",
                            "lyricsProgressiveBlur",
                            "lyricsPlusLighter",
                        ),
                    // reference order, then the rows only this fork has
                    "behavior" to
                        listOf(
                            "lyricsClickToSeek",
                            "lyricsAutoScroll",
                            "showLyricsOnPlayer",
                            "activeLyricsAboveArtwork",
                            "hideStatusBar",
                        ),
                    // current order: the reference lists none of these rows
                    "display" to
                        listOf(
                            "lyricsAnimation",
                            "lyricsTextSize",
                            "lyricsColor",
                            "lyricsAlwaysShowBackgroundLines",
                            "lyricsLineSpacing",
                            "subtitleTextSize",
                        ),
                ),
            SettingsPageId.LYRICS_AI_TRANSLATION to
                mapOf(
                    // reference order, then the rows only this fork has
                    "connection" to
                        listOf(
                            "baseUrl",
                            "deepLFormality",
                        ),
                    // current order: the reference lists none of these rows
                    "runtime" to
                        listOf(
                            "targetLanguage",
                            "translationEnabled",
                            "activationMode",
                            "translationMode",
                        ),
                ),
            SettingsPageId.PLAYER to
                mapOf(
                    // reference order, then the rows only this fork has
                    "audio" to
                        listOf(
                            "audioQuality",
                            "skipSilence",
                            "skipSilenceInstant",
                            "autoSkipOnError",
                            "seekDuration",
                            "playbackSpeed",
                            "sponsorBlock",
                            "keepPausedOnSongChange",
                            "playbackPitch",
                            "varispeed",
                            "audioTrackPlaybackParams",
                        ),
                    // reference order, then the rows only this fork has
                    "device" to
                        listOf(
                            "pauseOnMute",
                            "resumeOnBluetoothConnect",
                            "keepScreenOnMode",
                        ),
                    // reference order, then the rows only this fork has
                    "queue" to
                        listOf(
                            "persistentQueue",
                            "autoLoadMore",
                            "autoDownloadOnLike",
                            "persistentShuffle",
                            "rememberShuffleRepeat",
                            "preventDuplicates",
                            "classicRecommendations",
                            "autoDownloadSavedCollections",
                            "promptContinuePlayback",
                            "legacyShuffle",
                        ),
                    // reference order, then the rows only this fork has
                    "sound" to
                        listOf(
                            "crossfadeEnabled",
                            "crossfadeGapless",
                        ),
                ),
            SettingsPageId.PLAYER_STYLE to
                mapOf(
                    // current order: the reference lists none of these rows
                    "layout" to
                        listOf(
                            "playerType",
                            "playerThumbnailStyle",
                            "roundedPlayButton",
                            "immersivePlayer",
                            "showPlayerCastButton",
                            "musicVideoPlaybackEnabled",
                            "showPlayerVideoButton",
                            "musicVideoQuality",
                        ),
                ),
            SettingsPageId.PRIVACY to
                mapOf(
                    // current order: the reference lists none of these rows
                    "history" to
                        listOf(
                            "clearSearchHistory",
                            "pauseListenHistory",
                            "pauseSearchHistory",
                            "hideRecentSearches",
                            "blockScreenshots",
                            "historyPlaylists",
                            "historyDuration",
                            "queueOfflineHistory",
                        ),
                ),
        )

    /** The rows of [section] on [page], in draw order; empty keeps declaration order. */
    fun rowOrder(
        page: SettingsPageId,
        section: String,
    ): List<String> = rows[page]?.get(section).orEmpty()

    /** The sections of [page] in draw order; an unknown page keeps its own order. */
    fun sectionOrder(page: SettingsPageId): List<String> = sections[page].orEmpty()

    /** Whether a section belongs at the end of its page. */
    fun isTrailing(sectionId: String): Boolean = sectionId in trailingSections
}
