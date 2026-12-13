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
internal fun importLegacyViviProfile(publicProperties: Properties) {
    if (publicProperties.getProperty(VIVI_IMPORTED).toBoolean()) return
    val oldRoot = File(System.getProperty("user.home"), ".vivimusic")
    if (!oldRoot.isDirectory) {
        publicProperties.setProperty(VIVI_IMPORTED, true.toString())
        return
    }

    val json = Json { ignoreUnknownKeys = true }
    val settings =
        readObject(File(oldRoot, "settings.json"), json)
            ?: readObject(File(oldRoot, "device-sync.json"), json)?.get("settings")?.let { runCatching { it.jsonObject }.getOrNull() }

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
        put("densityScaleFactor", settings.float("uiScale")?.toString())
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

    runCatching {
        val target = File(XdgUtils.getXdgDataHome(), "legacy-vivi")
        target.mkdirs()
        for (name in listOf("settings.json", "device-sync.json")) {
            val source = File(oldRoot, name)
            if (source.isFile) source.copyTo(File(target, name), overwrite = false)
        }
        val backups = File(oldRoot, "backups")
        if (backups.isDirectory) backups.copyRecursively(File(target, "backups"), overwrite = false)
    }

    publicProperties.setProperty(VIVI_IMPORTED, true.toString())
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
