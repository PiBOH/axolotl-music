package com.metrolist.shared.settings

import androidx.sqlite.execSQL
import com.metrolist.shared.db.JdbcSQLiteDriver
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.PlaylistEntity
import com.metrolist.shared.db.entities.PlaylistSongMap
import com.metrolist.shared.db.upsertHistorySong
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.utils.XdgUtils
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URI

private data class LegacyTrack(
    val id: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val path: String?,
    val contentUri: String?,
    val durationMs: Long,
    val favorite: Boolean,
    val artworkUri: String?,
)

private data class LegacyPlaylist(
    val name: String,
    val songIds: List<String>,
)

/**
 * One-time import of the old desktop edition's local songs and playlists.
 *
 * The old store is read-only. Local files become local songs whose id is the
 * file URI (that is how the player resolves a local track), and the old
 * playlists become local playlists that hold them.
 */
suspend fun importLegacyViviLibrary(
    database: MusicDatabase,
    roots: List<File> = legacyViviRoots(),
) {
    val source = roots.map { File(it, "vivimusicde.db") }.firstOrNull(File::isFile) ?: return
    val marker = File(XdgUtils.getXdgDataHome(), "legacy-vivi/.library-imported")
    if (marker.isFile) return

    val tracks = runCatching { readTracks(source) }.getOrDefault(emptyList())
    val playlists = runCatching { readPlaylists(source) }.getOrDefault(emptyList())
    if (tracks.isEmpty() && playlists.isEmpty()) {
        markImported(marker, source)
        return
    }

    val dao = database.dao()
    val uriById = mutableMapOf<String, String>()
    for (track in tracks) {
        val file = track.localFile() ?: continue
        val uri = file.toURI().toString()
        uriById[track.id] = uri
        dao.upsertHistorySong(
            SongItem(
                id = uri,
                title = track.title.ifBlank { file.nameWithoutExtension },
                thumbnail = track.artworkUri?.takeIf { it.startsWith("file:") },
                artists = track.artist?.takeIf(String::isNotBlank)?.let { listOf(ArtistTiny(null, it)) }.orEmpty(),
                album = track.album?.takeIf(String::isNotBlank)?.let { AlbumTiny(null, it) },
                duration = (track.durationMs / 1000).takeIf { it > 0 },
                isLocal = true,
            ),
        )
        if (track.favorite) {
            val stored = dao.getSongById(uri)?.song ?: continue
            if (!stored.liked) dao.upsert(stored.copy(liked = true, likedDate = stored.likedDate ?: stored.date))
        }
    }

    for (playlist in playlists) {
        val songIds = playlist.songIds.mapNotNull(uriById::get).distinct()
        if (songIds.isEmpty()) continue
        val existing = dao.findEditableLocalPlaylistByName(playlist.name)
        val target = existing ?: PlaylistEntity(name = playlist.name, isLocal = true, isEditable = true).also { dao.insert(it) }
        val stored = dao.playlistSongMaps(target.id, 0).mapTo(mutableSetOf(), PlaylistSongMap::songId)
        var position = dao.nextPlaylistPosition(target.id)
        for (songId in songIds) {
            if (stored.add(songId)) dao.insert(PlaylistSongMap(playlistId = target.id, songId = songId, position = position++))
        }
    }

    markImported(marker, source)
}

private fun markImported(marker: File, source: File) {
    marker.parentFile?.mkdirs()
    marker.writeText(source.absolutePath)
}

private fun LegacyTrack.localFile(): File? {
    // Only the old local-file rows can play: YouTube rows have no uploaded file
    // and their ids are not YouTube video ids.
    val uriFile =
        contentUri
            ?.takeIf { it.startsWith("file:", ignoreCase = true) }
            ?.let { runCatching { File(URI(it)) }.getOrNull() }
    return sequenceOf(uriFile, path?.let(::File)).filterNotNull().firstOrNull(File::isFile)
}

private fun readTracks(file: File): List<LegacyTrack> =
    JdbcSQLiteDriver().open(file.absolutePath).use { connection ->
        connection.execSQL("PRAGMA query_only = ON")
        connection.prepare(
            "SELECT id, title, artist, album, path, content_uri_string, duration, is_favorite, album_art_uri_string FROM songs",
        ).use { statement ->
            buildList {
                while (statement.step()) {
                    fun text(index: Int): String? = if (statement.isNull(index)) null else statement.getText(index)
                    val id = text(0) ?: continue
                    add(
                        LegacyTrack(
                            id = id,
                            title = text(1).orEmpty(),
                            artist = text(2),
                            album = text(3),
                            path = text(4),
                            contentUri = text(5),
                            durationMs = if (statement.isNull(6)) 0 else statement.getLong(6),
                            favorite = !statement.isNull(7) && statement.getLong(7) != 0L,
                            artworkUri = text(8),
                        ),
                    )
                }
            }
        }
    }

private fun readPlaylists(file: File): List<LegacyPlaylist> {
    val json = Json { ignoreUnknownKeys = true }
    return JdbcSQLiteDriver().open(file.absolutePath).use { connection ->
        connection.execSQL("PRAGMA query_only = ON")
        connection.prepare("SELECT name, song_ids_json, is_queue_generated FROM playlists").use { statement ->
            buildList {
                while (statement.step()) {
                    if (!statement.isNull(2) && statement.getLong(2) != 0L) continue
                    val name = (if (statement.isNull(0)) null else statement.getText(0))?.trim().orEmpty()
                    if (name.isEmpty()) continue
                    val ids =
                        runCatching {
                            json.parseToJsonElement(if (statement.isNull(1)) "[]" else statement.getText(1))
                                .jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }
                        }.getOrDefault(emptyList())
                    add(LegacyPlaylist(name, ids))
                }
            }
        }
    }
}
