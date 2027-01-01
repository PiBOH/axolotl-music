/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.update

import com.metrolist.desktop.utils.AppLogger
import com.metrolist.shared.BuildConfig
import com.metrolist.shared.network.sharedOkHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.update.NIGHTLY_TAG
import com.metrolist.shared.update.ReleaseVersion
import com.metrolist.shared.update.checkNightly
import com.metrolist.shared.update.followsNightlyUpdates
import com.metrolist.shared.utils.OsUtil
import com.metrolist.shared.utils.XdgUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Request
import java.awt.Desktop
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Snapshot of an in-progress update download (percent + bytes + speed). */
data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSecond: Long,
) {
    val percent: Int
        get() = if (totalBytes <= 0) 0 else ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
}

/**
 * In-app updater modelled on the 1.55 one, now covering every desktop package:
 * Windows setup.exe/.msi, macOS dmg/pkg, Linux deb/rpm/AppImage, and the
 * nightly channel published as `nightly.json` on the `de-nightly` branch.
 *
 * Downloads go to `~/.axolotlmusic/updates/<name>.part` and are renamed only
 * after the size and SHA-256 check pass. Installers older than 7 days and
 * stale `.part` files older than 1 hour are removed at startup.
 */
object DesktopUpdateManager {
    private const val API_BASE = "https://api.github.com/repos/PiBOH/axolotl-music"
    internal const val RELEASES_URL = "$API_BASE/releases?per_page=50"
    private const val NIGHTLY_RAW_BASE = "https://raw.githubusercontent.com/PiBOH/axolotl-music/de-nightly"
    private const val CACHE_SOURCE = "desktop-github-releases-axolotl-v2"
    private const val INSTALLER_MAX_AGE_MS = 7L * 24L * 60L * 60L * 1000L
    private const val PARTIAL_SUFFIX = ".part"
    private const val VERIFIED_SUFFIX = ".verified"

    private val client = sharedOkHttpClient
    private val json = Json { ignoreUnknownKeys = true }

    val updatesDir: File = File(XdgUtils.getXdgStateHome(), "updates")

    private val _downloadProgress = MutableStateFlow<DownloadProgress?>(null)
    val downloadProgress = _downloadProgress.asStateFlow()

    private val _downloadedInstaller = MutableStateFlow<File?>(null)
    val downloadedInstaller = _downloadedInstaller.asStateFlow()

    private val _installerCount = MutableStateFlow(0)
    val installerCount = _installerCount.asStateFlow()

    @Volatile private var activeDownload: Call? = null

    data class RecoveryRelease(
        val version: String,
        val url: String,
        val inApp: Boolean,
    )

    init {
        runCatching {
            cleanupExpiredInstallers()
            _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
        }
    }

    /**
     * Removes completed installers older than seven days and `.part` files from
     * interrupted downloads older than one hour.
     */
    fun cleanupExpiredInstallers(now: Long = System.currentTimeMillis()) {
        updatesDir.mkdirs()
        val cutoff = now - INSTALLER_MAX_AGE_MS
        val partialCutoff = now - 60L * 60L * 1000L
        updatesDir
            .listFiles { file ->
                file.isFile && !file.name.endsWith(VERIFIED_SUFFIX) && file.lastModified() < cutoff
            }?.forEach { file ->
                file.delete()
                verificationStamp(file).delete()
            }
        updatesDir
            .listFiles { file ->
                file.isFile && file.name.endsWith(PARTIAL_SUFFIX) && file.lastModified() < partialCutoff
            }?.forEach { it.delete() }
    }

    /** Files previously downloaded by this updater (installers only). */
    fun downloadedInstallers(): List<File> {
        cleanupExpiredInstallers()
        return updatesDir
            .listFiles { file ->
                file.isFile && !file.name.endsWith(PARTIAL_SUFFIX) && !file.name.endsWith(VERIFIED_SUFFIX)
            }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    /** Installers that carry the currently running version's name. */
    fun installedInstallers(version: String): List<File> =
        downloadedInstallers().filter { it.name.contains(version) }

    fun deleteInstalledInstallers() {
        installedInstallers(BuildConfig.APP_VERSION).forEach(::deleteInstallerFiles)
        _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
    }

    fun deleteInstaller(file: File) {
        deleteInstallerFiles(file)
        if (_downloadedInstaller.value == file) _downloadedInstaller.value = null
        _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
    }

    /** The complete, verified installer for this release, if present. */
    fun downloadedInstallerFor(release: GitHubDesktopRelease?): File? {
        val asset = release?.installer ?: return null
        return File(updatesDir, asset.name).takeIf { isVerifiedInstaller(it, release) }
    }

    private fun verificationStamp(installer: File): File =
        File(installer.parentFile, installer.name + VERIFIED_SUFFIX)

    private fun markInstallerVerified(installer: File, release: GitHubDesktopRelease) {
        runCatching { verificationStamp(installer).writeText("${release.updateKey}\n${installer.length()}") }
    }

    private fun isVerifiedInstaller(file: File, release: GitHubDesktopRelease?): Boolean {
        val asset = release?.installer ?: return false
        if (!file.isFile || file.name != asset.name || file.length() != asset.size) return false
        val stamp = verificationStamp(file)
        if (!stamp.isFile) return false
        val lines = runCatching { stamp.readLines() }.getOrNull() ?: return false
        return lines.getOrNull(0) == release.updateKey && lines.getOrNull(1)?.toLongOrNull() == file.length()
    }

    private fun deleteInstallerFiles(file: File) {
        runCatching { file.delete() }
        runCatching { verificationStamp(file).delete() }
    }

    /** Re-derives the on-disk installer for [release] and refreshes the count. */
    fun syncWithStatus(release: GitHubDesktopRelease?) {
        _downloadedInstaller.value = downloadedInstallerFor(release)
        _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
    }

    suspend fun checkForRecovery(): Result<RecoveryRelease?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val releases = fetchAllReleases()
                (releases.firstOrNull {
                    !it.isNightly && isDesktopReleaseTag(it.tagName) && isNewerDesktopVersion(it.version, BuildConfig.APP_VERSION)
                }
                    ?: newNightly(releases, confirm = false))
                    ?.let {
                        RecoveryRelease(
                            it.version,
                            it.url,
                            it.canInstall(),
                        )
                    }
            }
        }

    suspend fun check(): Result<List<GitHubDesktopRelease>> =
        withContext(Dispatchers.IO) {
            runCatching {
                Settings.shared.lastUpdateCheckAttemptTimestamp = System.currentTimeMillis()
                val releases = fetchAllReleases()
                currentCoroutineContext().ensureActive()
                Settings.shared.cachedUpdateReleasesJson = json.encodeToString(releases)
                Settings.shared.lastUpdateCheckTimestamp = System.currentTimeMillis()
                releases
            }.onFailure { if (it is CancellationException) throw it }
        }

    suspend fun cachedReleases(): List<GitHubDesktopRelease> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Settings.shared.updateCacheSource != CACHE_SOURCE) {
                    Settings.shared.cachedUpdateReleasesJson = ""
                    Settings.shared.lastUpdateCheckTimestamp = 0L
                    Settings.shared.lastUpdateCheckAttemptTimestamp = 0L
                    Settings.shared.updateCacheSource = CACHE_SOURCE
                }
                parseReleases(Settings.shared.cachedUpdateReleasesJson)
            }.getOrDefault(emptyList())
        }

    internal fun parseReleases(releasesJson: String): List<GitHubDesktopRelease> =
        json
            .decodeFromString<List<GitHubDesktopRelease>>(releasesJson)
            .filter {
                !it.draft &&
                    (it.isNightly || isDesktopReleaseTag(it.tagName)) &&
                    (ReleaseVersion.parse(it.version) != null || it.isNightly)
            }
            .sortedByDescending { ReleaseVersion.parse(it.version) }

    private fun fetchAllReleases(): List<GitHubDesktopRelease> {
        val releases = parseReleases(getReleaseJson(RELEASES_URL))
        val nightly = runCatching { fetchNightlyRelease() }.getOrNull()
        return if (nightly == null) releases else (releases + nightly).sortedByDescending { ReleaseVersion.parse(it.version) }
    }

    private fun fetchNightlyRelease(): GitHubDesktopRelease? {
        val record = fetchNightlyRecord()
        val assets = buildNightlyAssets(record)
        return GitHubDesktopRelease(
            tagName = NIGHTLY_TAG,
            draft = false,
            prerelease = true,
            body = null,
            publishedAt = record.builtAt.ifBlank { null },
            assets = assets,
            targetCommit = record.commit.ifBlank { null },
            nightlyRelease = record.release.ifBlank { "${record.version}_DE-${record.deVersion}-${record.channel}" },
        )
    }

    private fun fetchNightlyRecord(): NightlyRecord {
        val request =
            Request
                .Builder()
                .url("$NIGHTLY_RAW_BASE/nightly.json")
                .header("User-Agent", "Axolotl-Music-Desktop/${BuildConfig.APP_VERSION}")
                .build()
        return client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Nightly record returned ${response.code}" }
            json.decodeFromString<NightlyRecord>(checkNotNull(response.body).string())
        }
    }

    private fun buildNightlyAssets(record: NightlyRecord): List<GitHubDesktopAsset> {
        val groups = LinkedHashMap<String, MutableList<NightlyAsset>>()
        record.assets
            .filter { it.name != "nightly.json" && it.size > 0 }
            .forEach { asset ->
                val base = asset.splitFrom?.takeIf { it.isNotBlank() } ?: asset.name
                groups.getOrPut(base) { mutableListOf() }.add(asset)
            }
        return groups.map { (baseName, parts) ->
            val sorted = parts.sortedWith(compareBy<NightlyAsset> { it.part ?: 0 }.thenBy { it.name })
            GitHubDesktopAsset(
                name = baseName,
                state = "uploaded",
                size = sorted.sumOf { it.size },
                digest = "sha256:${combinedSha256(sorted)}",
                downloadUrl = "$NIGHTLY_RAW_BASE/${sorted.first().name}",
            )
        }
    }

    private fun combinedSha256(parts: List<NightlyAsset>): String {
        if (parts.size == 1 && parts[0].part == null && parts[0].splitFrom.isNullOrBlank()) {
            return parts[0].sha256.lowercase()
        }
        val digest = MessageDigest.getInstance("SHA-256")
        parts.forEach { digest.update(it.sha256.lowercase().toByteArray(Charsets.US_ASCII)) }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    internal fun newNightly(
        releases: List<GitHubDesktopRelease>,
        confirm: Boolean,
        currentVersion: String = BuildConfig.APP_VERSION,
    ): GitHubDesktopRelease? {
        val nightly = releases.firstOrNull { it.isNightly } ?: return null
        val asset = nightly.nightlyAsset ?: return null
        val result = checkNightly(currentVersion, nightly.targetCommit, asset.digest, Settings.shared.installedNightlyDigest)
        if (confirm) Settings.shared.installedNightlyDigest = result.installedDigest
        return nightly.takeIf { result.available }
    }

    internal fun availableUpdate(releases: List<GitHubDesktopRelease>): GitHubDesktopRelease? =
        releases.firstOrNull { !it.isNightly && isNewerDesktopVersion(it.version, BuildConfig.APP_VERSION) }
            ?: newNightly(releases, confirm = true)
                ?.takeIf { followsNightlyUpdates(Settings.shared.updateChannel, BuildConfig.APP_VERSION) }

    internal fun findUpdate(
        releasesJson: String,
        currentVersion: String,
        includePrereleases: Boolean = true,
    ): GitHubDesktopRelease? =
        parseReleases(releasesJson)
            .firstOrNull { !it.isNightly && (includePrereleases || !it.prerelease) && isNewerDesktopVersion(it.version, currentVersion) }

    suspend fun canInstall(release: GitHubDesktopRelease): Boolean =
        withContext(Dispatchers.IO) { release.canInstall() }

    fun cancelDownload() {
        activeDownload?.cancel()
    }

    /**
     * Downloads the installer for [release] into [updatesDir] using a `.part`
     * file, verifies every chunk/asset against its SHA-256 and total size, then
     * moves it to its final name. A no-op when the complete installer is already
     * on disk.
     */
    suspend fun downloadInstaller(release: GitHubDesktopRelease): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                cleanupExpiredInstallers()
                val plan = buildDownloadPlan(release)
                val destination = File(updatesDir, plan.fileName)
                if (destination.isFile && destination.length() == plan.totalSize && verifyPlanFile(destination, plan)) {
                    markInstallerVerified(destination, release)
                    _downloadedInstaller.value = destination
                    _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
                    return@withContext Result.success(destination)
                }
                deleteInstallerFiles(destination)
                _downloadProgress.value = DownloadProgress(0, plan.totalSize, 0)
                val file = downloadPlan(plan, destination)
                markInstallerVerified(file, release)
                _downloadedInstaller.value = file
                _installerCount.value = installedInstallers(BuildConfig.APP_VERSION).size
                AppLogger.log("cache", "update installer ready: ${file.name} (${file.length()} bytes)")
                Result.success(file)
            } catch (e: CancellationException) {
                _downloadProgress.value = null
                throw e
            } catch (error: Throwable) {
                _downloadProgress.value = null
                AppLogger.warning("Updates", "Update download failed", error)
                Result.failure(error)
            }
        }

    private fun buildDownloadPlan(release: GitHubDesktopRelease): DownloadPlan {
        if (release.isNightly) {
            val record = fetchNightlyRecord()
            val logical = buildNightlyReleaseFromRecord(record)
            val asset = checkNotNull(logical.installer) { "The nightly does not contain an installer for this system" }
            val parts =
                record.assets
                    .filter { (it.splitFrom?.takeIf(String::isNotBlank) ?: it.name) == asset.name }
                    .sortedWith(compareBy<NightlyAsset> { it.part ?: 0 }.thenBy { it.name })
            check(parts.isNotEmpty()) { "Nightly asset ${asset.name} is missing" }
            val chunks =
                parts.map { part ->
                    check(part.size > 0) { "Nightly asset ${part.name} has an invalid size" }
                    check(isSha256Hex(part.sha256)) { "Nightly asset ${part.name} is missing a valid SHA-256" }
                    DownloadChunk("$NIGHTLY_RAW_BASE/${part.name}", part.size, part.sha256.lowercase())
                }
            val total = parts.sumOf { it.size }
            check(total == asset.size) { "Nightly asset ${asset.name} size mismatch" }
            return DownloadPlan(asset.name, total, chunks)
        }
        val asset = checkNotNull(release.installer) { "Release ${release.version} does not contain an installer for this system" }
        check(asset.state == "uploaded") { "The update asset is not ready" }
        check(asset.size > 0) { "The update asset has an invalid size" }
        val digest = parseGitHubSHA256(asset.digest).toHex()
        return DownloadPlan(asset.name, asset.size, listOf(DownloadChunk(asset.downloadUrl, asset.size, digest)))
    }

    private fun buildNightlyReleaseFromRecord(record: NightlyRecord): GitHubDesktopRelease =
        GitHubDesktopRelease(
            tagName = NIGHTLY_TAG,
            draft = false,
            prerelease = true,
            body = null,
            publishedAt = record.builtAt.ifBlank { null },
            assets = buildNightlyAssets(record),
            targetCommit = record.commit.ifBlank { null },
            nightlyRelease = record.release.ifBlank { "${record.version}_DE-${record.deVersion}-${record.channel}" },
        )

    private fun isSha256Hex(value: String): Boolean =
        value.length == 64 && value.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }

    private suspend fun downloadPlan(
        plan: DownloadPlan,
        destination: File,
    ): File {
        updatesDir.mkdirs()
        val partial = File(updatesDir, destination.name + PARTIAL_SUFFIX)
        Files.deleteIfExists(partial.toPath())
        Files.deleteIfExists(destination.toPath())
        var downloaded = 0L
        var lastSampleAt = System.currentTimeMillis()
        var lastSampleBytes = 0L
        var speed = 0L
        try {
            partial.outputStream().buffered().use { output ->
                for (chunk in plan.chunks) {
                    currentCoroutineContext().ensureActive()
                    val request =
                        Request
                            .Builder()
                            .url(chunk.url)
                            .header("User-Agent", "Axolotl-Music-Desktop/${BuildConfig.APP_VERSION}")
                            .build()
                    val call = client.newCall(request)
                    activeDownload = call
                    call.execute().use { response ->
                        check(response.isSuccessful) { "Update download returned HTTP ${response.code}" }
                        val body = checkNotNull(response.body)
                        val contentLength = body.contentLength()
                        check(contentLength < 0 || contentLength == chunk.size) { "Update download size mismatch" }
                        val digest = MessageDigest.getInstance("SHA-256")
                        var chunkRead = 0L
                        body.byteStream().buffered().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                chunkRead += read
                                check(chunkRead <= chunk.size) { "Update download exceeded its expected size" }
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                val elapsed = now - lastSampleAt
                                if (elapsed >= 500) {
                                    speed = ((downloaded - lastSampleBytes) * 1000L) / elapsed
                                    lastSampleAt = now
                                    lastSampleBytes = downloaded
                                }
                                _downloadProgress.value = DownloadProgress(downloaded, plan.totalSize, speed)
                                if (elapsed >= 500) partial.setLastModified(now)
                            }
                        }
                        check(chunkRead == chunk.size) { "Update download was incomplete" }
                        chunk.sha256?.let { expected ->
                            check(MessageDigest.isEqual(digest.digest(), parseHex(expected))) {
                                "Update SHA-256 verification failed"
                            }
                        }
                    }
                    activeDownload = null
                }
            }
            check(downloaded == plan.totalSize) { "Update download was incomplete" }
            currentCoroutineContext().ensureActive()
            Files.move(partial.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
            return destination
        } catch (error: Throwable) {
            runCatching { Files.deleteIfExists(partial.toPath()) }
            throw error
        } finally {
            activeDownload = null
        }
    }

    /** Verifies an existing final file chunk by chunk before reusing it after a restart. */
    private fun verifyPlanFile(file: File, plan: DownloadPlan): Boolean {
        if (file.length() != plan.totalSize) return false
        return runCatching {
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                for (chunk in plan.chunks) {
                    val digest = MessageDigest.getInstance("SHA-256")
                    var remaining = chunk.size
                    while (remaining > 0) {
                        val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                        if (read < 0) return@use false
                        digest.update(buffer, 0, read)
                        remaining -= read
                    }
                    val expected = chunk.sha256 ?: return@use false
                    if (!MessageDigest.isEqual(digest.digest(), parseHex(expected))) return@use false
                }
                input.read() < 0
            }
        }.getOrDefault(false)
    }

    private fun parseHex(hex: String): ByteArray {
        require(isSha256Hex(hex)) { "Invalid SHA-256 value" }
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    /**
     * Opens a downloaded installer with the OS handler. Returns false when the
     * file is missing or no handler accepted it.
     */
    fun openInstaller(file: File): Boolean {
        if (!file.isFile) return false
        val opened =
            runCatching {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(file)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        if (opened) return true
        val command =
            when {
                OsUtil.isWindows -> listOf(file.absolutePath)
                OsUtil.isMac -> listOf("open", file.absolutePath)
                else -> listOf("xdg-open", file.absolutePath)
            }
        return runCatching {
            ProcessBuilder(command).start()
            true
        }.getOrDefault(false)
    }

    /** Downloads (if needed) and opens the installer for [version]. */
    suspend fun downloadAndLaunch(
        version: String,
        onLaunched: suspend () -> Unit = {},
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val release = findRelease(version)
                val existing = downloadedInstallerFor(release)
                val installer =
                    if (existing != null) {
                        _downloadedInstaller.value = existing
                        existing
                    } else {
                        downloadInstaller(release).getOrThrow()
                    }
                currentCoroutineContext().ensureActive()
                check(openInstaller(installer)) { "Could not open the downloaded installer" }
                withContext(NonCancellable) { onLaunched() }
            }.onFailure { if (it is CancellationException) throw it }
        }

    private fun findRelease(version: String): GitHubDesktopRelease {
        val releases = fetchAllReleases()
        releases.firstOrNull { !it.isNightly && it.version == version }?.let { return it }
        releases.firstOrNull { it.isNightly && it.version == version }?.let { return it }
        // Tags have no leading "v" on this repository; keep the prefixed fallback for older tags.
        val tagCandidates = listOf(version, "v$version")
        for (tag in tagCandidates) {
            val found = runCatching { getRelease("$API_BASE/releases/tags/$tag") }.getOrNull()
            if (found != null) return found
        }
        error("Release $version was not found")
    }

    private fun getRelease(url: String): GitHubDesktopRelease = json.decodeFromString(getReleaseJson(url))

    private fun getReleaseJson(url: String): String {
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2026-03-10")
                .header("User-Agent", "Axolotl-Music-Desktop/${BuildConfig.APP_VERSION}")
                .build()
        return client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "GitHub returned ${response.code}" }
            checkNotNull(response.body).string()
        }
    }
}

private data class DownloadChunk(
    val url: String,
    val size: Long,
    val sha256: String?,
)

private data class DownloadPlan(
    val fileName: String,
    val totalSize: Long,
    val chunks: List<DownloadChunk>,
)

@Serializable
private data class NightlyPart(
    val name: String,
    val size: Long = 0,
    val sha256: String = "",
    val splitFrom: String? = null,
    val part: Int? = null,
)

private typealias NightlyAsset = NightlyPart

@Serializable
private data class NightlyRecord(
    val version: String = "",
    val deVersion: String = "",
    val deVersionCode: Int = 0,
    val channel: String = "",
    val release: String = "",
    val commit: String = "",
    val builtAt: String = "",
    val assets: List<NightlyPart> = emptyList(),
)

@Serializable
data class GitHubDesktopRelease(
    @SerialName("tag_name") val tagName: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<GitHubDesktopAsset>,
    @SerialName("target_commitish") val targetCommit: String? = null,
    @SerialName("nightly_release") val nightlyRelease: String? = null,
) {
    // This desktop line tags a release `<prefix>_DE-<de>-<channel>`, so the
    // comparable version is the part after `_DE-`.
    val version: String
        get() =
            if (isNightly) {
                nightlyRelease?.takeIf { it.isNotBlank() } ?: NIGHTLY_TAG
            } else {
                tagName.removePrefix("v").substringAfter("_DE-", tagName.removePrefix("v"))
            }

    val isNightly: Boolean get() = tagName == NIGHTLY_TAG

    /** Nightlies share one tag, so their package digest tells them apart. */
    val updateKey: String get() = if (isNightly) "$NIGHTLY_TAG:${nightlyAsset?.digest}" else version

    /** The logical nightly package for this platform (parts are joined at download time). */
    val nightlyAsset: GitHubDesktopAsset? get() = if (isNightly) installer else null

    /** Installer chosen for the host OS and architecture (installer first, archive fallback). */
    val installer: GitHubDesktopAsset? get() = selectInstallerAsset(assets)

    val url: String
        get() =
            if (isNightly) {
                "https://github.com/PiBOH/axolotl-music/tree/de-nightly"
            } else {
                "https://github.com/PiBOH/axolotl-music/releases/tag/$tagName"
            }

    internal fun canInstall(): Boolean = !draft && installer != null
}

@Serializable
data class GitHubDesktopAsset(
    val name: String,
    val state: String,
    val size: Long,
    val digest: String? = null,
    @SerialName("browser_download_url") val downloadUrl: String,
)

/** Picks the best package for the current OS/arch and distro. */
internal fun selectInstallerAsset(assets: List<GitHubDesktopAsset>): GitHubDesktopAsset? {
    // Never let an Android APK or updater metadata be picked as a desktop installer.
    val usable =
        assets.filter {
            it.state == "uploaded" && it.size > 0 &&
                !it.name.endsWith(".apk", ignoreCase = true) &&
                !it.name.endsWith(".json", ignoreCase = true)
        }
    if (usable.isEmpty()) return null
    val arch = desktopArchitecture()
    fun matchesArch(name: String): Boolean {
        val lower = name.lowercase()
        val hasArm = lower.contains("arm64") || lower.contains("aarch64")
        val hasX64 = lower.contains("x64") || lower.contains("amd64") || lower.contains("x86_64")
        return if (arch == "arm64") hasArm || !hasX64 else hasX64 || !hasArm
    }
    val preferred =
        when {
            OsUtil.isWindows -> listOf("-setup.exe", ".exe", ".msi")
            OsUtil.isMac -> listOf(".dmg", ".pkg")
            else -> {
                if (isDebianBased()) listOf(".deb", ".AppImage", ".rpm") else listOf(".AppImage", ".deb", ".rpm")
            }
        }
    for (extension in preferred) {
        usable
            .firstOrNull { it.name.endsWith(extension, ignoreCase = true) && matchesArch(it.name) }
            ?.let { return it }
    }
    for (extension in preferred) {
        usable
            .firstOrNull { it.name.endsWith(extension, ignoreCase = true) }
            ?.let { return it }
    }
    return null
}

private fun isDebianBased(): Boolean =
    runCatching {
        val osRelease = File("/etc/os-release")
        if (!osRelease.isFile) return@runCatching false
        val text = osRelease.readText().lowercase()
        listOf("debian", "ubuntu", "linuxmint", "pop!_os", "elementary", "kali", "zorin", "mx").any { text.contains("id=$it") || text.contains("id_like=\"$it") || text.contains(" $it") }
    }.getOrDefault(false)

internal fun parseGitHubSHA256(value: String?): ByteArray {
    val digest = value?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")
    require(digest != null && digest.length == 64 && digest.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        "The GitHub asset is missing a valid SHA-256 digest"
    }
    return digest.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

internal fun isDesktopReleaseTag(tagName: String): Boolean =
    tagName.trim().removePrefix("v").contains("_DE-", ignoreCase = true)

internal fun isNewerDesktopVersion(
    candidate: String,
    current: String,
): Boolean {
    val candidateVersion = ReleaseVersion.parse(candidate) ?: return false
    val currentVersion = ReleaseVersion.parse(current) ?: return false
    return candidateVersion > currentVersion
}

internal suspend fun copyVerifiedUpdate(
    input: InputStream,
    output: OutputStream,
    expectedSize: Long,
    expectedDigest: ByteArray,
    onProgress: (Int) -> Unit,
) {
    require(expectedSize > 0)
    val digest = MessageDigest.getInstance("SHA-256")
    var downloaded = 0L
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    onProgress(0)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count < 0) break
        check(downloaded + count <= expectedSize) { "Update download exceeded its expected size" }
        output.write(buffer, 0, count)
        digest.update(buffer, 0, count)
        downloaded += count
        onProgress(((downloaded * 100) / expectedSize).toInt())
    }
    currentCoroutineContext().ensureActive()
    check(downloaded == expectedSize) { "Update download was incomplete" }
    check(MessageDigest.isEqual(digest.digest(), expectedDigest)) { "Update SHA-256 verification failed" }
}

internal fun desktopUpdateCheckIsDue(
    lastAttempt: Long,
    now: Long,
): Boolean = lastAttempt !in 1..now || now - lastAttempt >= 60 * 60 * 1_000L

private fun desktopArchitecture(): String =
    when (System.getProperty("os.arch").lowercase()) {
        "aarch64", "arm64" -> "arm64"
        else -> "x64"
    }
