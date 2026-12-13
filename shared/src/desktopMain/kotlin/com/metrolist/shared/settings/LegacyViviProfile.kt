package com.metrolist.shared.settings

import com.metrolist.shared.utils.XdgUtils
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.Properties

private const val VIVI_IMPORTED = "legacyViviProfileImported"

/**
 * One-time import of the pre-freeze VIVI Music DE profile at `~/.vivimusic`.
 *
 * The old folder is only read. Settings that map onto the new store are copied,
 * and the rest of the profile (library store, backups) is kept under
 * `~/.axolotlmusic/legacy-vivi` so nothing is lost.
 */
/** The folders the pre-freeze editions used: the home folder and the Windows app-data one. */
internal fun legacyViviRoots(): List<File> =
    buildList {
        add(File(System.getProperty("user.home"), ".vivimusic"))
        System.getenv("APPDATA")?.takeIf(String::isNotBlank)?.let { add(File(it, "VIVI Music DE")) }
    }.filter(File::isDirectory)

internal fun importLegacyViviProfile(publicProperties: Properties): Boolean {
    val oldRoots = legacyViviRoots()
    // Copy on every start: a half-finished earlier import must not lose the
    // old settings, database or backups for good.
    copyLegacyViviFiles(oldRoots)
    if (publicProperties.getProperty(VIVI_IMPORTED).toBoolean()) return false
    if (oldRoots.isEmpty()) {
        publicProperties.setProperty(VIVI_IMPORTED, true.toString())
        return true
    }

    val json = Json { ignoreUnknownKeys = true }
    val settings =
        oldRoots.firstNotNullOfOrNull { root ->
            readObject(File(root, "settings.json"), json)
                ?: readObject(File(root, "device-sync.json"), json)?.get("settings")?.let { runCatching { it.jsonObject }.getOrNull() }
        }

    if (settings != null) {
        fun put(
            key: String,
            value: String?,
        ) {
            if (value != null && !publicProperties.containsKey(key)) publicProperties.setProperty(key, value)
        }

        put("volume", settings.float("volume")?.toString())
        put("shuffleEnabled", settings.boolean("isShuffleEnabled")?.toString())
        put("crossfadeEnabled", settings.boolean("crossfadeEnabled")?.toString())
        put("crossfadeDuration", settings.int("crossfadeDurationSeconds")?.toFloat()?.toString())
        put("equalizerEnabled", settings.boolean("equalizerEnabled")?.toString())
        put("density_scale_factor", settings.float("uiScale")?.toString())
        put("minimizeToTrayOnClose", settings.boolean("closeToTray")?.toString())
        put("checkForUpdates", settings.boolean("checkUpdatesOnStartup")?.toString())
        put("defaultOpenTab", settings.string("defaultTab"))
        put("selectedThemeColor", settings.int("lastKnownAccentColor")?.toLong()?.toString())
        put("themeMode", settings.boolean("isDarkMode")?.let { (if (it) ThemeMode.DARK else ThemeMode.LIGHT).ordinal.toString() })
        put("themePaletteStyle", settings.string("albumArtPaletteStyle")?.let(::paletteOrdinal))
        put("listenBrainzToken", settings.string("listenBrainzToken"))
        put("listenBrainzUsername", settings.string("listenBrainzUserName"))
        put("listenBrainzEnabled", settings.boolean("listenBrainzEnabled")?.toString())
        put("listenBrainzApiUrl", settings.string("listenBrainzServerUrl"))
    }

    publicProperties.setProperty(VIVI_IMPORTED, true.toString())
    return true
}

private fun copyLegacyViviFiles(oldRoots: List<File>) {
    runCatching {
        val base = File(XdgUtils.getXdgDataHome(), "legacy-vivi")
        for (oldRoot in oldRoots) {
            val target = if (oldRoot.name == ".vivimusic") base else File(base, oldRoot.name)
            target.mkdirs()
            for (name in listOf("settings.json", "device-sync.json", "vivimusicde.db")) {
                val source = File(oldRoot, name)
                if (source.isFile) runCatching { source.copyTo(File(target, name), overwrite = false) }
            }
            for (name in listOf("backups", "artist_images", "playlist_covers")) {
                val source = File(oldRoot, name)
                val copy = File(target, name)
                if (source.isDirectory && !copy.exists()) runCatching { source.copyRecursively(copy, overwrite = false) }
            }
        }
    }
}

private fun readObject(
    file: File,
    json: Json,
): JsonObject? =
    runCatching {
        if (file.isFile) json.parseToJsonElement(file.readText()).jsonObject else null
    }.getOrNull()

private fun JsonObject.string(key: String): String? =
    runCatching { this[key]?.jsonPrimitive?.content }.getOrNull()?.takeIf { it.isNotEmpty() }

private fun JsonObject.boolean(key: String): Boolean? = runCatching { this[key]?.jsonPrimitive?.booleanOrNull }.getOrNull()

private fun JsonObject.int(key: String): Int? = runCatching { this[key]?.jsonPrimitive?.intOrNull }.getOrNull()

private fun JsonObject.float(key: String): Float? = runCatching { this[key]?.jsonPrimitive?.floatOrNull }.getOrNull()

private fun paletteOrdinal(value: String): String? {
    val name = value.uppercase().replace('-', '_').replace(' ', '_')
    return ThemePaletteStyle.entries.firstOrNull { it.name == name }?.ordinal?.toString()
}
