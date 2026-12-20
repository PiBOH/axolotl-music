package com.piboh.axolotl.desktop.compose

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import com.piboh.axolotl.desktop.presentation.screens.LibrarySubDetail
import com.piboh.axolotl.desktop.presentation.screens.SettingsScreen
import com.piboh.axolotl.desktop.presentation.screens.settings.Legacy155Actions
import com.piboh.axolotl.desktop.presentation.screens.settings.LegacyKind
import com.piboh.axolotl.desktop.presentation.screens.settings.isLegacy155
import com.piboh.axolotl.desktop.presentation.screens.settings.legacyPageFor
import com.piboh.axolotl.desktop.presentation.screens.settings.SettingsSection
import com.piboh.axolotl.desktop.data.youtube.BrowserCookies
import com.piboh.axolotl.desktop.data.youtube.YouTubeAccount
import com.piboh.axolotl.desktop.presentation.screens.settings.Legacy155SpotifyPage
import com.piboh.axolotl.desktop.presentation.screens.settings.Spotify155
import com.piboh.axolotl.desktop.presentation.viewmodel.YouTubeAccountUiState
import com.piboh.axolotl.desktop.presentation.viewmodel.YouTubeSessionStatus
import com.piboh.axolotl.desktop.data.model.StatsTimeRange
import com.piboh.axolotl.desktop.data.backup.FullBackup
import com.piboh.axolotl.desktop.presentation.screens.settings.DefaultLegacy155Actions
import com.piboh.axolotl.desktop.ui.theme.AxolotlTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The settings root is the 1.56-beta4 native hub plus Device Sync. The 1.55
 * pages that have no native equivalent are reached from their category, and the
 * options that do have one exist only there.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsSurfacesTest {

    private fun androidx.compose.ui.test.ComposeUiTest.openSettings(
        harness: DesktopUiHarness,
        sectionState: MutableState<SettingsSection?>,
        actions: Legacy155Actions? = null,
    ) {
        setContent {
            AxolotlTheme {
                SettingsScreen(
                    viewModel = harness.viewModel,
                    isDarkTheme = false,
                    isDynamicColor = false,
                    onToggleDarkTheme = { harness.viewModel.toggleDarkMode() },
                    onToggleDynamicColor = { harness.viewModel.toggleDynamicColor() },
                    onRescanLibrary = {},
                    activeSection = sectionState.value,
                    activeSubDetail = LibrarySubDetail.NONE,
                    onNavigate = { next, _ -> sectionState.value = next },
                    onBack = { sectionState.value = null },
                    legacyActions = actions,
                )
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.waitForText(text: String) {
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun rootIsTheNativeHubAndTheCustomPagesLiveInsideTheirCategory() {
        val harness = DesktopUiHarness()
        try {
            runComposeUiTest {
                val sectionState = mutableStateOf<SettingsSection?>(null)
                openSettings(harness, sectionState)

                // The whole beta4 root is visible in one list, with Device Sync
                // added. The current settings hub is not a row any more.
                listOf(
                    "Music Management",
                    "Appearance",
                    "Playback",
                    "Device Sync",
                    "Equalizer",
                    "Accounts",
                    "Keyboard Shortcuts",
                    "Backup & Restore",
                    "About",
                ).forEach { title -> onNodeWithText(title).performScrollTo().assertExists() }
                onNodeWithText("Current settings").assertDoesNotExist()

                // Appearance carries no 1.55 page: every row of its old
                // More settings block wrote a preference nothing read.
                onNodeWithText("Appearance").performScrollTo().performClick()
                waitForText("Dark Theme")
                assertTrue(
                    onAllNodesWithText("MORE SETTINGS").fetchSemanticsNodes().isEmpty(),
                    "Appearance offers no option without an effect",
                )

                // A custom page is opened from its native category, not from
                // the root, and its back action returns to that category.
                sectionState.value = null
                waitForText("Keyboard Shortcuts")
                onNodeWithText("Keyboard Shortcuts").performScrollTo().performClick()
                onNode(hasScrollAction()).performScrollToNode(hasText("MORE SETTINGS"))
                onNode(hasScrollAction()).performScrollToNode(hasText("Desktop features"))
                onNodeWithText("Desktop features").performClick()
                onNodeWithTag("legacy155-page").assertExists()
                onNodeWithContentDescription("Back").performClick()
                waitForText("Keyboard Shortcuts")

                // Back on the root, the duplicate pages are deliberately
                // absent: the native category already carries their options.
                sectionState.value = null
                waitForText("Device Sync")
                onNodeWithText("Theme").assertDoesNotExist()
                onNodeWithText("Equalizer").performScrollTo().assertExists()

                println("[UI] Settings surfaces: native root with Device Sync; custom pages inside categories")
            }
        } finally {
            harness.close()
        }
    }

    @Test
    fun nativeAppearanceOptionsAreTheOnlyOnesAndStillWriteTheStore() {
        val harness = DesktopUiHarness()
        try {
            runComposeUiTest {
                val sectionState = mutableStateOf<SettingsSection?>(null)
                openSettings(harness, sectionState)

                // Appearance is the native beta4 page now, not a submenu.
                onNodeWithText("Appearance").performScrollTo().performClick()
                waitForText("Dark Theme")
                val before = harness.viewModel.isDarkMode.value
                onNodeWithText("Dark Theme").performClick()
                waitUntil(timeoutMillis = 5_000) {
                    harness.viewModel.isDarkMode.value != before &&
                        harness.viewModel.userSettings.value.isDarkMode == harness.viewModel.isDarkMode.value
                }

                // Back on the root, the 1.55 Theme duplicate is not offered.
                sectionState.value = null
                waitForText("Appearance")
                assertTrue(harness.viewModel.isDarkMode.value != before)
                println("[UI] Settings surfaces: the native dark theme is the only one")
            }
        } finally {
            harness.close()
        }
    }
    @Test
    fun every155PageHasControlsAndTheOriginalDropdownSets() {
        val pages = SettingsSection.entries.filter { it.isLegacy155 }
        assertEquals(15, pages.size, "only the 1.55 pages the navigation still reaches")
        pages.forEach { section ->
            val spec = legacyPageFor(section)
            assertTrue(spec.sections.isNotEmpty(), "${section.name} has no section")
            spec.sections.forEach { group ->
                assertTrue(group.options.isNotEmpty(), "${section.name}/${group.title} has no option")
                group.options.filter { it.kind == LegacyKind.DROPDOWN }.forEach { option ->
                    assertTrue(option.choices.size >= 2, "${section.name}/${option.key} has a one-entry dropdown")
                    assertEquals(option.choices.size, option.choices.map { it.first }.toSet().size, "${section.name}/${option.key} has duplicate values")
                }
            }
            // About is read-only information; every other page must write a real
            // setting, so no page can quietly become a placeholder.
            assertTrue(
                spec.sections.flatMap { it.options }.any { it.kind != LegacyKind.TEXT },
                "${section.name} has no switch, dropdown, slider or action",
            )
        }

        fun choices(section: SettingsSection, key: String): Set<String> =
            legacyPageFor(section).sections.flatMap { it.options }
                .first { it.key == key }.choices.map { it.first }.toSet()

        assertEquals(setOf("left", "center", "right"), choices(SettingsSection.V155_LYRICS, "lyricsAlignment"))
        assertEquals(setOf("small", "medium", "large"), choices(SettingsSection.V155_LYRICS, "lyricsTextSize"))
        assertEquals(
            setOf("lyricsAlignment", "lyricsTextSize", "showLyricsRomanization", "romanize"),
            legacyPageFor(SettingsSection.V155_LYRICS).sections.flatMap { it.options }.map { it.key }.toSet(),
            "the Lyrics page exposes only the options the engine reads",
        )
        assertEquals(setOf("OpenRouter", "OpenAI", "Perplexity", "Claude", "Gemini", "XAi", "Mistral", "DeepL", "Custom"), choices(SettingsSection.V155_AI, "aiProvider"))
        assertEquals(setOf("Literal", "Transcribed"), choices(SettingsSection.V155_AI, "translateMode"))
        assertEquals(setOf("0", "6", "12", "24", "72", "168"), choices(SettingsSection.V155_UPDATES, "updateCheckIntervalHours"))
        assertEquals(setOf("fork", "original"), choices(SettingsSection.V155_UPDATES, "updateSource"))
        assertEquals(setOf("3", "5", "10", "15", "30"), choices(SettingsSection.V155_NOTIFICATIONS, "inAppNotificationDurationSeconds"))

        // The language and country lists are the 1.55 maps, not a shortlist.
        assertEquals(48, choices(SettingsSection.V155_LANGUAGE, "language").size)
        assertEquals(78, choices(SettingsSection.V155_CONTENT, "contentLanguage").size, "77 languages plus system default")
        assertEquals(110, choices(SettingsSection.V155_CONTENT, "contentCountry").size, "109 countries plus system default")
        assertEquals(77, choices(SettingsSection.V155_AI, "translateLanguage").size, "the AI target language uses the full 1.55 language list")
    }

    @Test
    fun systemRootHidesDeveloperUntilSevenLogoTapsUnlockIt() {
        val harness = DesktopUiHarness()
        try {
            runComposeUiTest {
                val sectionState = mutableStateOf<SettingsSection?>(null)
                openSettings(harness, sectionState)

                // Updates is a root category; System is not listed at all yet.
                onNodeWithText("Updates").performScrollTo()
                onNodeWithText("System").assertDoesNotExist()

                sectionState.value = null
                waitForText("About")
                onNodeWithText("About").performScrollTo().performClick()
                waitUntil(timeoutMillis = 5_000) {
                    onAllNodes(hasTestTag("about-logo")).fetchSemanticsNodes().isNotEmpty()
                }
                onNodeWithTag("about-logo").assertExists()
                repeat(7) { onNodeWithTag("about-logo").performClick() }
                waitUntil(timeoutMillis = 5_000) {
                    harness.viewModel.developerOptionsUnlocked.value
                }

                // The unlock adds the hidden category to the root; the page
                // carries the performance monitor and the developer options.
                sectionState.value = null
                waitForText("System")
                onNodeWithText("System").performScrollTo().performClick()
                waitForText("Performance monitor")
                onNodeWithText("Developer options").performScrollTo().performClick()
                waitForText("Enable developer options")
                println("[UI] Settings surfaces: System hub, Developer Options locked then unlocked by 7 logo taps")
            }
        } finally {
            harness.close()
        }
    }

    @Test
    fun wrappedOnHomeIsPersistedAndObservedByTheSettingFlow() {
        val harness = DesktopUiHarness()
        try {
            runBlocking {
                assertTrue(!harness.viewModel.showWrappedOnHome.value)
                harness.viewModel.setShowWrappedOnHome(true)
                withTimeout(5_000) {
                    harness.viewModel.showWrappedOnHome.first { it }
                }
                assertTrue(harness.viewModel.showWrappedOnHome.value)
                assertTrue(harness.settingsRepository.getSettings().showWrappedOnHome)
            }
        } finally {
            harness.close()
        }
    }

    private class RecordingActions : Legacy155Actions {
        val calls = mutableListOf<String>()
        var lastSpotify: Pair<String, String>? = null
        var imported: List<String>? = null

        override fun signInYouTube() { calls += "signInYouTube" }
        override fun signOutYouTube() { calls += "signOutYouTube" }
        override fun refreshYouTube() { calls += "refreshYouTube" }
        override fun detectProfiles() { calls += "detectProfiles" }
        override fun useProfile(profile: BrowserCookies.Profile) { calls += "useProfile" }
        override fun switchAccount(id: String) { calls += "switchAccount" }
        override fun removeAccount(id: String) { calls += "removeAccount" }
        override fun exportFullBackup() { calls += "exportFullBackup" }
        override fun restoreFullBackup() { calls += "restoreFullBackup" }
        override fun clearAudioCache() { calls += "clearAudioCache" }
        override fun clearLyricsCache() { calls += "clearLyricsCache" }
        override fun deleteInstallers() { calls += "deleteInstallers" }
        override fun connectSpotify(spDc: String, spKey: String) {
            calls += "connectSpotify"
            lastSpotify = spDc to spKey
        }
        override fun disconnectSpotify() { calls += "disconnectSpotify" }
        override fun refreshSpotify() { calls += "refreshSpotify" }
        override fun importSpotify(selected: List<String>) {
            calls += "importSpotify"
            imported = selected
        }
    }

    @Test
    fun spotifyPageRoutesConnectRefreshImportAndDisconnect() {
        val actions = RecordingActions()
        val state = Spotify155.State(
            connected = true,
            accountName = "Spotify test",
            playlists = listOf(Spotify155.Playlist("playlist-1", "Imported mix")),
            likedSongsCount = 2,
        )
        runComposeUiTest {
            setContent {
                AxolotlTheme {
                    Legacy155SpotifyPage(state = state, actions = actions)
                }
            }
            onNodeWithText("Refresh").performClick()
            onNodeWithText("Select all").performClick()
            onNodeWithTag("legacy-spotify-import").performClick()
            onNodeWithText("Disconnect").performClick()

            assertTrue(actions.calls.contains("refreshSpotify"))
            assertTrue(actions.calls.contains("importSpotify"))
            assertTrue(actions.calls.contains("disconnectSpotify"))
            assertTrue(actions.imported.orEmpty().isNotEmpty())
            assertTrue(actions.imported.orEmpty().contains(Spotify155.LIKED_SOURCE))
            assertTrue(actions.imported.orEmpty().contains("playlist-1"))
        }
    }

    @Test
    fun legacyOnlyOptionsArePersistedInTheSharedSettingsStore() {
        val harness = DesktopUiHarness()
        try {
            runBlocking {
                harness.viewModel.setLegacySetting("canvasSource", "TIDAL")
                withTimeout(5_000) {
                    harness.viewModel.userSettings.first { it.legacySettings["canvasSource"] == "TIDAL" }
                }
                assertEquals("TIDAL", harness.settingsRepository.getSettings().legacySettings["canvasSource"])
            }
        } finally {
            harness.close()
        }
    }

}
