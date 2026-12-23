/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.utils

import com.metrolist.shared.BuildConfig
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.LogBridge
import com.metrolist.shared.utils.XdgUtils
import com.metrolist.shared.utils.redactDiagnosticText
import com.metrolist.shared.youtube.playback.PlaybackEventLevel
import com.metrolist.shared.youtube.playback.PlaybackEventLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.PrintStream
import java.io.PrintWriter
import java.io.StringWriter
import java.lang.management.ManagementFactory
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.time.Duration.Companion.milliseconds

/**
 * Single desktop logger: the original rotation-safe `app.log` plus the session
 * folders and live stream of the 1.55 developer tools.
 *
 * Every launch creates `logs/<yyyyMMdd-HHmmss>/` with one file per category
 * (`actions.log`, `playback.log`, `queue.log`, ...). Session folders older than
 * seven days are removed at startup. The newest 4000 lines are exposed through
 * [entries] for the Live log viewer, and [exportLogs] packages the logs plus
 * system info, a redacted settings summary and saved crash reports.
 */
object AppLogger {
    private const val MAX_LOG_SIZE = 10 * 1024 * 1024
    private const val MAX_LOG_FILES = 5
    private const val LOG_BUFFER_SIZE = 1000
    private const val MAX_LIVE_ENTRIES = 4000
    private const val MAX_CATEGORY_FILE_BYTES = 2L * 1024 * 1024
    private const val MAX_EXPORT_FILE_BYTES = 4L * 1024 * 1024
    private const val MAX_EXPORT_SESSIONS = 20
    private const val SESSION_RETENTION_MS = 7L * 24 * 60 * 60 * 1000

    private val KNOWN_CATEGORIES =
        listOf(
            "actions", "browse", "cache", "gc", "lyrics", "nav",
            "playback", "playlists", "queue", "settings", "spotify", "sync", "volume", "window",
        )

    private val sensitiveQueryRegex =
        Regex("""(?i)([?&](?:pot|sig|signature|n|ns|spc|lsig|token|key|auth|cookie)=)[^&\s]+""")
    private val sensitiveHeaderRegex = Regex("""(?i)\b(cookie|authorization)\s*[:=]\s*[^\r\n]+""")
    private val urlCredentialsRegex = Regex("""(?i)(https?://)[^/@\s]+@""")
    private val ipAddressRegex = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private val sessionNameRegex = Regex("""\d{8}-\d{6}(?:-\d+)?""")
    private val liveTimestampFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    private val sessionStampFormat = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /** One live-log line with a unique monotonic id, used as the LazyColumn key. */
    data class LiveEntry(val seq: Long, val text: String)

    private data class LogEntry(
        val timestamp: Long,
        val level: Level,
        val tag: String,
        val message: String,
        val throwable: Throwable? = null,
        val consoleTarget: PrintStream? = null,
        val category: String = "actions",
    )

    enum class Level {
        VERBOSE,
        DEBUG,
        INFO,
        WARNING,
        ERROR,
    }

    private var logDir = File(XdgUtils.getXdgStateHome(), "logs")
    private var sessionDir: File? = null
    private val logFile get() = File(logDir, "app.log")
    private val bufferLock = Any()
    private var logBuffer = ArrayDeque<LogEntry>(LOG_BUFFER_SIZE)
    private val isInitialized = AtomicBoolean(false)
    private var originalOut: PrintStream? = null
    private var originalErr: PrintStream? = null
    private var flushJob: Job? = null
    private var scope: CoroutineScope? = null
    private val detailedLoggingEnabled = AtomicBoolean(false)
    private val nextSeq = AtomicLong(0L)
    private val _entries = MutableStateFlow<List<LiveEntry>>(emptyList())

    /** Last [MAX_LIVE_ENTRIES] lines (oldest first) for the Live log viewer. */
    val entries: StateFlow<List<LiveEntry>> = _entries.asStateFlow()

    fun initialize(
        coroutineScope: CoroutineScope,
        logDirectory: File = File(XdgUtils.getXdgStateHome(), "logs"),
        writerDispatcher: CoroutineDispatcher = Dispatchers.IO,
        onUncaughtException: (() -> Unit)? = null,
    ) {
        if (isInitialized.getAndSet(true)) return

        scope = coroutineScope
        logDir = logDirectory
        logDir.mkdirs()
        prepareSession()
        originalOut = System.out
        originalErr = System.err

        System.setOut(createTeePrintStream(originalOut, Level.INFO, "STDOUT"))
        System.setErr(createTeePrintStream(originalErr, Level.WARNING, "STDERR"))

        LogBridge.sink = { level, tag, message, throwable ->
            when (level) {
                "VERBOSE" -> {
                    verbose(tag, message)
                }

                "DEBUG" -> {
                    debug(tag, message)
                }

                "INFO" -> {
                    info(tag, message)
                }

                "WARN" -> {
                    if (throwable != null) {
                        warning(tag, message, throwable)
                    } else {
                        warning(tag, message)
                    }
                }

                "ERROR" -> {
                    if (throwable != null) {
                        error(tag, message, throwable)
                    } else {
                        error(tag, message)
                    }
                }
            }
            if (tag == "FFmpeg" && (level == "WARN" || level == "ERROR")) flush()
        }

        flushJob =
            scope?.launch(writerDispatcher) {
                while (true) {
                    delay(250.milliseconds)
                    flush()
                }
            }

        val defaultUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                error("UncaughtException", "Uncaught exception type=${throwable::class.simpleName ?: "Throwable"}", throwable)
                if (!BuildConfig.DEBUG) originalErr?.println(sanitize(getStackTrace(throwable)))
                flush()
            } finally {
                if (onUncaughtException != null) {
                    runCatching(onUncaughtException)
                } else {
                    defaultUncaughtExceptionHandler?.uncaughtException(thread, throwable)
                }
            }
        }
        flush()
    }

    fun setEnabled(enabled: Boolean) {
        detailedLoggingEnabled.set(enabled)
    }

    fun shutdown() {
        flushJob?.cancel()
        flush()
        isInitialized.set(false)
        sessionDir = null
    }

    private fun prepareSession() {
        val stamp = LocalDateTime.now().format(sessionStampFormat)
        var candidate = File(logDir, stamp)
        var suffix = 2
        while (candidate.exists()) {
            candidate = File(logDir, "$stamp-${suffix++}")
        }
        candidate.mkdirs()
        sessionDir = candidate
        pruneOldSessions()
        for (category in KNOWN_CATEGORIES) {
            runCatching { File(candidate, "$category.log").createNewFile() }
        }
    }

    /** Deletes session folders older than seven days; the current session is never touched. */
    internal fun pruneOldSessions(now: Long = System.currentTimeMillis()) {
        runCatching {
            val currentName = sessionDir?.name
            val cutoff = now - SESSION_RETENTION_MS
            logDir
                .listFiles { file -> file.isDirectory }
                .orEmpty()
                .filter { dir ->
                    dir.name != currentName &&
                        sessionNameRegex.matches(dir.name) &&
                        dir.lastModified() < cutoff
                }.forEach { stale ->
                    stale.listFiles()?.forEach { it.delete() }
                    stale.delete()
                }
        }
    }

    private fun normalizeCategory(category: String): String =
        category
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._-]"), "_")
            .ifBlank { "misc" }

    private fun categoryFor(tag: String): String {
        val value = tag.lowercase(Locale.ROOT)
        return when {
            value.contains("playback") || value.contains("player") || value.contains("mpv") ||
                value.contains("stream") || value.contains("sabr") || value.contains("yt") -> "playback"

            value.contains("queue") -> "queue"
            value.contains("lyric") -> "lyrics"
            value.contains("nav") || value.contains("route") || value.contains("screen") -> "nav"
            value.contains("setting") || value.contains("pref") -> "settings"
            value.contains("sync") -> "sync"
            value.contains("cache") || value.contains("download") || value.contains("update") -> "cache"
            value.contains("spotify") -> "spotify"
            value.contains("window") || value.contains("tray") || value.contains("frame") -> "window"
            value.contains("volume") || value.contains("audio") -> "volume"
            value.contains("playlist") || value.contains("library") || value.contains("like") -> "playlists"
            value.contains("browse") || value.contains("home") || value.contains("search") -> "browse"
            value.contains("gc") || value.contains("memory") -> "gc"
            else -> "actions"
        }
    }

    private fun formatLiveTimestamp(timestamp: Long): String =
        liveTimestampFormat.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

    private fun appendLive(entry: LiveEntry) {
        _entries.update { current -> (current + entry).takeLast(MAX_LIVE_ENTRIES) }
    }

    /**
     * Structured diagnostic line, e.g. `AppLogger.log("sync", "paired")`.
     * Written to the current session's `<category>.log` and to the live stream.
     */
    fun log(
        category: String,
        message: String,
    ) {
        val now = System.currentTimeMillis()
        val safeCategory = normalizeCategory(category)
        val safeMessage = sanitize(message)
        appendLive(LiveEntry(nextSeq.incrementAndGet(), "[${formatLiveTimestamp(now)}] [$safeCategory] $safeMessage"))
        if (!isInitialized.get()) return
        val entry =
            LogEntry(
                timestamp = now,
                level = Level.INFO,
                tag = safeCategory,
                message = message,
                category = safeCategory,
            )
        synchronized(bufferLock) {
            if (logBuffer.size == LOG_BUFFER_SIZE) logBuffer.removeFirst()
            logBuffer.addLast(entry)
        }
    }

    /** Records a user click in the session's `actions.log`. */
    fun click(target: String) {
        log("actions", "click $target")
    }

    /** Clears the live buffer and the current session's category logs. */
    fun clear() {
        _entries.value = emptyList()
        val dir = sessionDir ?: return
        runCatching {
            dir
                .listFiles { file -> file.isFile && file.extension.equals("log", ignoreCase = true) }
                ?.forEach { it.delete() }
            for (category in KNOWN_CATEGORIES) {
                File(dir, "$category.log").createNewFile()
            }
        }
    }

    fun verbose(
        tag: String,
        message: String,
    ) {
        write(Level.VERBOSE, tag, message)
    }

    fun debug(
        tag: String,
        message: String,
    ) {
        write(Level.DEBUG, tag, message)
    }

    fun info(
        tag: String,
        message: String,
    ) {
        write(Level.INFO, tag, message)
    }

    fun warning(
        tag: String,
        message: String,
    ) {
        write(Level.WARNING, tag, message)
    }

    fun warning(
        tag: String,
        message: String,
        throwable: Throwable,
    ) {
        write(Level.WARNING, tag, message, throwable)
    }

    fun error(
        tag: String,
        message: String,
    ) {
        write(Level.ERROR, tag, message)
    }

    fun error(
        tag: String,
        message: String,
        throwable: Throwable,
    ) {
        write(Level.ERROR, tag, message, throwable)
    }

    private fun write(
        level: Level,
        tag: String,
        message: String,
        throwable: Throwable? = null,
        consoleTarget: PrintStream? = null,
    ) {
        if (!isInitialized.get()) return
        if (!detailedLoggingEnabled.get() && level < Level.WARNING) return

        if (level >= Level.WARNING && tag != "STDERR" && tag != "FFmpeg") {
            PlaybackEventLog.captureApplicationFailure(
                level = if (level == Level.ERROR) PlaybackEventLevel.ERROR else PlaybackEventLevel.WARN,
                tag = tag,
                message = message,
                error = throwable,
            )
        }

        val now = System.currentTimeMillis()
        val category = categoryFor(tag)
        appendLive(
            LiveEntry(
                nextSeq.incrementAndGet(),
                "[${formatLiveTimestamp(now)}] [${sanitize(tag)}] ${sanitize(message)}",
            ),
        )
        val entry =
            LogEntry(
                timestamp = now,
                level = level,
                tag = tag,
                message = message,
                throwable = throwable,
                consoleTarget = consoleTarget,
                category = category,
            )

        synchronized(bufferLock) {
            if (logBuffer.size == LOG_BUFFER_SIZE) logBuffer.removeFirst()
            logBuffer.addLast(entry)
        }
    }

    private fun createTeePrintStream(
        target: PrintStream?,
        level: Level,
        tag: String,
    ): PrintStream =
        PrintStream(
            object : OutputStream() {
                private val buffer = StringBuilder()

                override fun write(b: Int) {
                    if (b == '\n'.code) {
                        flushBuffer()
                    } else if (b != '\r'.code) {
                        buffer.append(b.toChar())
                    }
                }

                override fun write(
                    b: ByteArray,
                    off: Int,
                    len: Int,
                ) {
                    val text = String(b, off, len)
                    text.forEach { ch ->
                        when (ch) {
                            '\n' -> {
                                flushBuffer()
                            }

                            '\r' -> {}

                            else -> {
                                buffer.append(ch)
                            }
                        }
                    }
                }

                override fun flush() {
                    flushBuffer()
                }

                override fun close() {
                    flushBuffer()
                    target?.flush()
                }

                private fun flushBuffer() {
                    if (buffer.isEmpty()) return
                    val line = buffer.toString()
                    buffer.setLength(0)
                    if (line.isNotBlank()) {
                        if (isInitialized.get() && (detailedLoggingEnabled.get() || level >= Level.WARNING)) {
                            write(level, tag, line, consoleTarget = target)
                        } else {
                            target?.println(sanitize(line))
                        }
                    }
                }
            },
            true,
        )

    private fun formatEntry(
        entry: LogEntry,
        timestampFormat: java.text.SimpleDateFormat,
    ): String {
        val timestamp = timestampFormat.format(java.util.Date(entry.timestamp))
        val levelStr = entry.level.name.take(4)
        val throwableStr =
            if (entry.throwable != null) {
                "\n${sanitize(getStackTrace(entry.throwable))}"
            } else {
                ""
            }
        return "[$timestamp] [$levelStr] [${sanitize(entry.tag)}] ${sanitize(entry.message)}$throwableStr"
    }

    internal fun sanitize(value: String): String =
        redactDiagnosticText(value)
            .replace(sensitiveQueryRegex, "$1<redacted>")
            .replace(sensitiveHeaderRegex, "$1: <redacted>")
            .replace(urlCredentialsRegex, "$1<redacted>@")
            .replace(ipAddressRegex, "<redacted-ip>")

    private fun getStackTrace(throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        return sw.toString()
    }

    @Synchronized
    fun flush() = flush { FileOutputStream(it, true) }

    @Synchronized
    internal fun flush(openOutput: (File) -> OutputStream) {
        val batch =
            synchronized(bufferLock) {
                if (logBuffer.isEmpty()) return
                logBuffer.also { logBuffer = ArrayDeque(LOG_BUFFER_SIZE) }
            }
        try {
            logDir.mkdirs()
            val timestampFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT)
            var size = logFile.length()
            var output = openOutput(logFile).buffered()
            var written = 0
            try {
                while (written < batch.size) {
                    val entry = batch[written]
                    val formatted = formatEntry(entry, timestampFormat)
                    entry.consoleTarget?.println(sanitize(entry.message))
                    if (BuildConfig.DEBUG) {
                        when (entry.level) {
                            Level.VERBOSE, Level.DEBUG, Level.INFO -> originalOut?.println(formatted)
                            Level.WARNING -> originalErr?.println("WARNING: $formatted")
                            Level.ERROR -> originalErr?.println("ERROR: $formatted")
                        }
                    }
                    val bytes = (formatted.take(MAX_LOG_SIZE / 4 - 1) + "\n").toByteArray(Charsets.UTF_8)
                    if (size + bytes.size > MAX_LOG_SIZE) {
                        output.close()
                        repeat(written) { batch.removeFirst() }
                        written = 0
                        rotateLogs()
                        output = openOutput(logFile).buffered()
                        size = 0L
                    }
                    output.write(bytes)
                    size += bytes.size
                    written++
                }
            } finally {
                output.close()
            }
            writeCategoryLogs(batch)
        } catch (e: Exception) {
            synchronized(bufferLock) {
                batch.addAll(logBuffer)
                while (batch.size > LOG_BUFFER_SIZE) batch.removeFirst()
                logBuffer = batch
            }
            originalErr?.println("Failed to flush logs: ${sanitize(e.toString())}")
        }
    }

    private fun writeCategoryLogs(batch: List<LogEntry>) {
        val dir = sessionDir ?: return
        if (!dir.isDirectory) return
        val timestampFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT)
        val grouped =
            batch.groupBy { entry ->
                if (entry.tag == entry.category || entry.category.isNotBlank()) entry.category else categoryFor(entry.tag)
            }
        for ((category, entries) in grouped) {
            runCatching {
                val file = File(dir, "${normalizeCategory(category)}.log")
                val text =
                    buildString {
                        for (entry in entries) {
                            val timestamp = timestampFormat.format(java.util.Date(entry.timestamp))
                            val categoryTag = sanitize(entry.category.ifBlank { entry.tag })
                            appendLine("[$timestamp] [$categoryTag] ${sanitize(entry.message)}")
                            entry.throwable?.let { appendLine(sanitize(getStackTrace(it))) }
                        }
                    }
                file.appendText(text, Charsets.UTF_8)
                if (file.length() > MAX_CATEGORY_FILE_BYTES) {
                    val tail = file.readText(Charsets.UTF_8).takeLast((MAX_CATEGORY_FILE_BYTES / 2).toInt())
                    file.writeText(tail, Charsets.UTF_8)
                }
            }
        }
    }

    private fun rotateLogs() {
        Files.deleteIfExists(File(logDir, "app.log.$MAX_LOG_FILES").toPath())
        for (index in MAX_LOG_FILES downTo 2) {
            val previous = File(logDir, "app.log.${index - 1}").toPath()
            if (Files.exists(previous)) {
                Files.move(previous, File(logDir, "app.log.$index").toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
        if (logFile.exists()) {
            Files.move(logFile.toPath(), File(logDir, "app.log.1").toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    fun getLogFiles(): List<File> {
        val logs = mutableListOf<File>()
        if (logFile.exists()) {
            logs.add(logFile)
        }
        for (i in 1..MAX_LOG_FILES) {
            val rotated = File(logDir, "app.log.$i")
            if (rotated.exists()) {
                logs.add(rotated)
            }
        }
        return logs.sortedByDescending { it.lastModified() }
    }

    /** Session folders newest first, capped for the support archive. */
    fun getSessionDirectories(limit: Int = MAX_EXPORT_SESSIONS): List<File> =
        logDir
            .listFiles { file -> file.isDirectory && sessionNameRegex.matches(file.name) }
            ?.sortedByDescending { it.name }
            ?.take(limit)
            .orEmpty()

    fun getSessionDirectory(): File? = sessionDir

    // ---------------------------------------------------------------------
    // Support export (1.55 LogExporter behaviour inside the single logger)
    // ---------------------------------------------------------------------

    private fun readCapped(file: File): ByteArray? =
        runCatching {
            val bytes = file.readBytes()
            if (bytes.size > MAX_EXPORT_FILE_BYTES) bytes.copyOfRange(bytes.size - MAX_EXPORT_FILE_BYTES.toInt(), bytes.size) else bytes
        }.getOrNull()

    private fun formatBytes(bytes: Long): String =
        when {
            bytes < 0 -> "—"
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "%.1f KB".format(Locale.ROOT, bytes / 1024.0)
            bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(Locale.ROOT, bytes / (1024.0 * 1024))
            else -> "%.2f GB".format(Locale.ROOT, bytes / (1024.0 * 1024 * 1024))
        }

    fun buildSystemInfo(): String {
        val runtime = Runtime.getRuntime()
        return buildString {
            appendLine("[Axolotl Music DE — system info]")
            appendLine("Generated: ${LocalDateTime.now()}")
            appendLine("App version: ${BuildConfig.APP_VERSION}")
            appendLine("OS: ${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})")
            appendLine("Java: ${System.getProperty("java.version")} (${System.getProperty("java.vendor")})")
            appendLine("Processors: ${runtime.availableProcessors()}")
            appendLine("Max heap: ${formatBytes(runtime.maxMemory())}")
            appendLine("Used heap: ${formatBytes(runtime.totalMemory() - runtime.freeMemory())}")
            appendLine("Uptime: ${ManagementFactory.getRuntimeMXBean().uptime} ms")
            appendLine("Log directory: ${logDir.absolutePath}")
            appendLine("Current session: ${sessionDir?.name ?: "none"}")
        }
    }

    fun buildSettingsSummary(): String {
        val settings = runCatching { Settings.shared }.getOrNull()
        return buildString {
            appendLine("[Axolotl Music DE — settings summary (redacted)]")
            if (settings == null) {
                appendLine("Settings unavailable")
                return@buildString
            }
            runCatching {
                appendLine("Diagnostic logging: ${settings.enableLogging}")
                appendLine("Update channel: ${settings.updateChannel.ifBlank { "default" }}")
                appendLine("Check for updates: ${settings.checkForUpdates}")
                appendLine("Update notifications: ${settings.updateNotifications}")
                appendLine("Devtools unlocked: ${settings.devtoolsUnlocked}")
                appendLine("Devtools playback client: ${settings.devtoolsPlaybackClient}")
                appendLine("Desktop render backend: ${settings.desktopRenderBackend}")
                appendLine("Device Sync mode: ${settings.deviceSyncMode}")
                appendLine("Device Sync paired: ${settings.deviceSyncPairId.isNotBlank()}")
                appendLine("Device Sync sync volume: ${settings.deviceSyncVolumeOverlay}")
                appendLine("Device Sync auto resync: ${settings.deviceSyncAutoResync}")
                appendLine("(cookies, tokens, account fields and device ids are intentionally excluded)")
            }
        }
    }

    @Synchronized
    fun exportLogs(destination: File): Boolean =
        try {
            flush()
            val files = mutableListOf<Pair<String, ByteArray>>()
            files += "system-info.txt" to buildSystemInfo().toByteArray(Charsets.UTF_8)
            files += "settings-summary.txt" to buildSettingsSummary().toByteArray(Charsets.UTF_8)
            getLogFiles().forEach { file ->
                readCapped(file)?.let { files += "logs/${file.name}" to it }
            }
            getSessionDirectories().forEach { dir ->
                dir.walkTopDown()
                    .filter { it.isFile && it.extension.equals("log", ignoreCase = true) }
                    .sortedBy { it.name }
                    .forEach { file ->
                        readCapped(file)?.let { files += "logs/${dir.name}/${file.name}" to it }
                    }
            }
            val crashDir = File(XdgUtils.getXdgDataHome(), "crashes")
            if (crashDir.isDirectory) {
                crashDir
                    .listFiles { file -> file.isFile }
                    .orEmpty()
                    .sortedBy { it.name }
                    .forEach { file ->
                        readCapped(file)?.let { files += "crashes/${file.name}" to it }
                    }
            }
            writeStoredZip(destination, files)
            true
        } catch (e: Exception) {
            runCatching { Files.deleteIfExists(destination.toPath()) }
            error("AppLogger", "Failed to export logs", e)
            false
        }

    private fun writeStoredZip(
        destination: File,
        files: List<Pair<String, ByteArray>>,
    ) {
        destination.parentFile?.mkdirs()
        ZipOutputStream(destination.outputStream().buffered()).use { zip ->
            for ((name, bytes) in files) {
                val entry = ZipEntry(name)
                entry.method = ZipEntry.STORED
                entry.size = bytes.size.toLong()
                entry.crc = CRC32().apply { update(bytes) }.value
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    fun getLogDirectory(): File = logDir
}

internal fun readLogTail(
    file: File,
    maxChars: Int = 10_000,
): String =
    Files.newByteChannel(file.toPath()).use { input ->
        val length = input.size()
        val bytes = ByteBuffer.allocate(minOf(length, maxChars.toLong() * 4).toInt())
        input.position(length - bytes.capacity())
        while (bytes.hasRemaining()) {
            if (input.read(bytes) == -1) throw EOFException()
        }
        bytes.array().decodeToString().takeLast(maxChars)
    }

internal fun readLogPreview(files: List<File>): String =
    files
        .asSequence()
        .mapNotNull { file ->
            try {
                "--- ${file.name} ---\n${readLogTail(file)}"
            } catch (_: NoSuchFileException) {
                // Rotation may move the path after the dialog listed it.
                null
            }
        }.take(3)
        .joinToString("\n\n---\n\n")
