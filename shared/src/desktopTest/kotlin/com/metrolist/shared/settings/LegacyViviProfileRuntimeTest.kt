package com.metrolist.shared.settings

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Drives the real desktop settings store with a seeded `~/.vivimusic`, so the
 * import is proven on the code the app runs, not on a copy of it.
 */
class LegacyViviProfileRuntimeTest {
    private lateinit var home: File
    private lateinit var oldRoot: File

    @BeforeTest
    fun seedOldProfile() {
        home = Files.createTempDirectory("axolotl-vivi-home").toFile()
        System.setProperty("user.home", home.absolutePath)
        oldRoot = File(home, ".vivimusic").apply { mkdirs() }

        File(oldRoot, "settings.json").writeText(
            """
            {
              "initialSetupDone": true,
              "volume": 0.23,
              "isShuffleEnabled": true,
              "crossfadeEnabled": true,
              "crossfadeDurationSeconds": 7,
              "equalizerEnabled": true,
              "isDarkMode": false,
              "uiScale": 1.25,
              "closeToTray": true,
              "checkUpdatesOnStartup": false,
              "defaultTab": "LIBRARY",
              "lastKnownAccentColor": -12345,
              "albumArtPaletteStyle": "vibrant",
              "listenBrainzToken": "tok-vivi",
              "listenBrainzUserName": "vivi-user",
              "listenBrainzEnabled": true,
              "listenBrainzServerUrl": "https://lb.vivi.test"
            }
            """.trimIndent(),
        )
        File(oldRoot, "device-sync.json").writeText(
            """
            {
              "localLibrary": {
                "songs": [{"id": "vivi-song-1", "title": "Vivi Track"}],
                "playlists": [{"id": "vivi-list-1", "title": "Vivi List"}]
              }
            }
            """.trimIndent(),
        )
        File(oldRoot, "backups").mkdirs()
        File(oldRoot, "backups/2026-01-01.vivide.backup").writeBytes(byteArrayOf(1, 2, 3, 4, 5))
    }

    @Test
    fun oldSettingsAndContentAreReadAndTheOldFolderIsUntouched() {
        val before = treeDigest(oldRoot)

        val loaded = Settings(defaultKmpSettings())
        assertEquals(0.23f, loaded.volume, 0.0001f)
        assertTrue(loaded.shuffleEnabled)
        assertTrue(loaded.crossfadeEnabled)
        assertEquals(7f, loaded.crossfadeDuration, 0.0001f)
        assertTrue(loaded.equalizerEnabled)
        assertEquals(ThemeMode.LIGHT, loaded.themeMode)
        assertEquals(1.25f, loaded.densityScaleFactor, 0.0001f)
        assertTrue(loaded.minimizeToTrayOnClose)
        assertFalse(loaded.checkForUpdates)
        assertEquals("LIBRARY", loaded.defaultOpenTab)
        assertEquals(-12345L, loaded.selectedThemeColor)
        assertEquals(ThemePaletteStyle.VIBRANT, loaded.themePaletteStyle)
        assertEquals("tok-vivi", loaded.listenBrainzToken)
        assertEquals("vivi-user", loaded.listenBrainzUsername)
        assertTrue(loaded.listenBrainzEnabled)
        assertEquals("https://lb.vivi.test", loaded.listenBrainzApiUrl)
        assertEquals(DesktopPlayerDesign.AXOLOTL, loaded.desktopPlayerDesign)

        val appRoot = File(home, ".axolotlmusic")
        val settingsText = File(appRoot, "settings.properties").readText()
        assertFalse(settingsText.contains("tok-vivi"), "the ListenBrainz token must not stay in the public file")

        val kept = File(appRoot, "legacy-vivi")
        assertEquals(File(oldRoot, "settings.json").readBytes().toList(), File(kept, "settings.json").readBytes().toList())
        assertEquals(File(oldRoot, "device-sync.json").readBytes().toList(), File(kept, "device-sync.json").readBytes().toList())
        assertEquals(
            File(oldRoot, "backups/2026-01-01.vivide.backup").readBytes().toList(),
            File(kept, "backups/2026-01-01.vivide.backup").readBytes().toList(),
        )

        assertEquals(before, treeDigest(oldRoot), "~/.vivimusic must stay byte-identical")
    }

    @Test
    fun missingCopyIsRestoredAfterTheImportMarkerWasWritten() {
        defaultKmpSettings()
        flushDesktopSettings()
        val copied = File(home, ".axolotlmusic/legacy-vivi/settings.json")
        assertTrue(copied.isFile)

        assertTrue(copied.delete())
        defaultKmpSettings()
        assertTrue(copied.isFile, "a later start must put the old profile back")
    }

    @Test
    fun importRunsOnce() {
        val first = defaultKmpSettings()
        assertEquals(0.23f, Settings(first).volume, 0.0001f)
        flushDesktopSettings()

        File(oldRoot, "settings.json").writeText("""{"volume": 0.99}""")
        val second = defaultKmpSettings()
        assertEquals(0.23f, Settings(second).volume, 0.0001f, "a second start must not re-read the old profile")
    }

    @Test
    fun eachDesignPersistsOnItsOwnKey() {
        val first = Settings(defaultKmpSettings())
        first.desktopPlayerDesign = DesktopPlayerDesign.METROLIST
        first.desktopMiniPlayerDesign = DesktopMiniPlayerDesign.METROLIST
        first.desktopWindowedPlayerDesign = DesktopWindowedPlayerDesign.AXOLOTL
        flushDesktopSettings()

        val second = Settings(defaultKmpSettings())
        assertEquals(DesktopPlayerDesign.METROLIST, second.desktopPlayerDesign)
        assertEquals(DesktopMiniPlayerDesign.METROLIST, second.desktopMiniPlayerDesign)
        assertEquals(DesktopWindowedPlayerDesign.AXOLOTL, second.desktopWindowedPlayerDesign)

        second.desktopMiniPlayerDesign = DesktopMiniPlayerDesign.AXOLOTL
        flushDesktopSettings()

        val third = Settings(defaultKmpSettings())
        assertEquals(DesktopPlayerDesign.METROLIST, third.desktopPlayerDesign)
        assertEquals(DesktopMiniPlayerDesign.AXOLOTL, third.desktopMiniPlayerDesign)
        assertEquals(DesktopWindowedPlayerDesign.AXOLOTL, third.desktopWindowedPlayerDesign)
    }

    private fun treeDigest(root: File): Map<String, String> =
        root
            .walkTopDown()
            .filter(File::isFile)
            .associate { file ->
                file.relativeTo(root).path.replace('\\', '/') to
                    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
            }
}
