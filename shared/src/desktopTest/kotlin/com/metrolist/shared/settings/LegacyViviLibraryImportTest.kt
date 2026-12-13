package com.metrolist.shared.settings

import androidx.sqlite.execSQL
import com.metrolist.shared.db.JdbcSQLiteDriver
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.db.getDatabaseBuilder
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Imports a real old `vivimusicde.db` into a real new database. */
class LegacyViviLibraryImportTest {
    private lateinit var home: File
    private lateinit var oldRoot: File
    private lateinit var audio: File
    private var database: com.metrolist.shared.db.MusicDatabase? = null

    @BeforeTest
    fun seedOldLibrary() {
        home = Files.createTempDirectory("axolotl-vivi-library").toFile()
        System.setProperty("user.home", home.absolutePath)
        oldRoot = File(home, ".vivimusic").apply { mkdirs() }
        audio = File(oldRoot, "track one.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        createOldDatabase()
    }

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    @Test
    fun localSongsAndPlaylistsAreReadAndStayPlayable() =
        runBlocking {
            val before = digest(oldRoot)
            val db = getDatabaseBuilder(File(home, ".axolotlmusic/test.db")).build().also { database = it }

            importLegacyViviLibrary(db, listOf(oldRoot))

            val uri = audio.toURI().toString()
            val stored = assertNotNull(db.dao().getSongById(uri), "the old local file must be in the new library")
            assertTrue(stored.song.isLocal)
            assertEquals("Track One", stored.song.title)
            assertEquals(uri, stored.toSongItem().endpointParams, "the player resolves a local song from its file URI")
            assertTrue(stored.song.liked, "the old favorite must stay a favorite")

            val playlist = assertNotNull(db.dao().findEditableLocalPlaylistByName("Road Trip"))
            val songs = db.dao().playlistSongMaps(playlist.id, 0).map { it.songId }
            assertEquals(listOf(uri), songs)

            assertTrue(File(home, ".axolotlmusic/legacy-vivi/.library-imported").isFile)
            assertEquals(before, digest(oldRoot), "~/.vivimusic must stay byte-identical")
        }

    @Test
    fun importRunsOnce() {
        runBlocking {
            val db = getDatabaseBuilder(File(home, ".axolotlmusic/test.db")).build().also { database = it }
            importLegacyViviLibrary(db, listOf(oldRoot))
            assertTrue(File(home, ".axolotlmusic/legacy-vivi/.library-imported").isFile)

            oldRoot.deleteRecursively()
            importLegacyViviLibrary(db, listOf(oldRoot))
            assertNotNull(db.dao().findEditableLocalPlaylistByName("Road Trip"))
        }
    }

    private fun createOldDatabase() {
        JdbcSQLiteDriver().open(File(oldRoot, "vivimusicde.db").absolutePath).use { connection ->
            connection.execSQL("CREATE TABLE songs (id TEXT PRIMARY KEY, title TEXT, artist TEXT, album TEXT, path TEXT, content_uri_string TEXT, duration INTEGER, is_favorite INTEGER, album_art_uri_string TEXT)")
            connection.execSQL("CREATE TABLE playlists (id TEXT PRIMARY KEY, name TEXT, song_ids_json TEXT, is_queue_generated INTEGER)")
            connection.execSQL(
                """
                INSERT INTO songs (id, title, artist, album, path, content_uri_string, duration, is_favorite)
                VALUES ('old-1', 'Track One', 'Old Artist', 'Old Album', '${audio.absolutePath}', '${audio.toURI()}', 185000, 1)
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO playlists (id, name, song_ids_json, is_queue_generated)
                VALUES ('p1', 'Road Trip', '["old-1"]', 0)
                """.trimIndent(),
            )
        }
    }

    private fun digest(root: File): Map<String, String> =
        root.walkTopDown().filter(File::isFile).associate { file ->
            file.relativeTo(root).path.replace('\\', '/') to
                MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        }
}
