package com.piboh.axolotl.desktop.utils

import java.io.File

/**
 * Every file the desktop edition owns lives under `~/.axolotlmusic`: the
 * settings mirror, the library/device store, caches, artist images, playlist
 * covers and the single-instance lock.
 *
 * The three directory overrides (`AXOLOTL_CONFIG_DIR`, `AXOLOTL_CACHE_DIR`,
 * `AXOLOTL_SYNC_STATE_FILE`, `AXOLOTL_SETTINGS_FILE`) exist for the headless
 * checks, which must never touch the real profile.
 */
object DesktopPathProvider {

    private val userHome = System.getProperty("user.home") ?: "."

    val configDir: File by lazy {
        val override = System.getenv("AXOLOTL_CONFIG_DIR")?.takeIf { it.isNotBlank() }
        override?.let(::File) ?: File(userHome, ".axolotlmusic")
    }

    val cacheDir: File by lazy {
        val override = System.getenv("AXOLOTL_CACHE_DIR")?.takeIf { it.isNotBlank() }
        if (override != null) {
            val dir = File(override)
            if (!dir.exists()) dir.mkdirs()
            return@lazy dir
        }
        File(configDir, "cache")
    }

    val artworkCacheDir: File by lazy {
        val dir = File(cacheDir, "artworks")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    val artistImagesDir: File by lazy {
        val dir = File(configDir, "artist_images")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    val playlistCoversDir: File by lazy {
        val dir = File(configDir, "playlist_covers")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    val databaseFile: File by lazy {
        File(configDir, "axolotlmusicde.db")
    }

    /**
     * The library store: `~/.axolotlmusic/device-sync.json`, the JSON shape the
     * store has always read.
     */
    val syncStateFile: File by lazy {
        val override = System.getenv("AXOLOTL_SYNC_STATE_FILE")?.takeIf { it.isNotBlank() }
        override?.let(::File) ?: File(configDir, "device-sync.json").apply { parentFile?.mkdirs() }
    }

    val settingsFile: File by lazy {
        val override = System.getenv("AXOLOTL_SETTINGS_FILE")?.takeIf { it.isNotBlank() }
        override?.let(::File) ?: File(configDir, "settings.json")
    }

    val loginDebugLog: File by lazy {
        File(configDir, "login-debug.log")
    }

    val defaultMusicDirectories: List<String> by lazy {
        val defaultMusic = File(userHome, "Music")
        if (defaultMusic.exists() && defaultMusic.isDirectory) {
            listOf(defaultMusic.absolutePath)
        } else {
            listOf(userHome)
        }
    }
}
