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
                listOf("theme", "libraryGrid", "displayDensity", "tabs", "playerAppearance", "gestures", "desktopLayouts"),
            SettingsPageId.FONTS to listOf("fonts", "downloads"),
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

    /** The sections of [page] in draw order; an unknown page keeps its own order. */
    fun sectionOrder(page: SettingsPageId): List<String> = sections[page].orEmpty()

    /** Whether a section belongs at the end of its page. */
    fun isTrailing(sectionId: String): Boolean = sectionId in trailingSections
}
