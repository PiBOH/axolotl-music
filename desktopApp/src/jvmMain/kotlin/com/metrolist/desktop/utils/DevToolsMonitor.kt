package com.metrolist.desktop.utils

import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.OsUtil
import com.sun.jna.Function
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.GraphicsEnvironment
import java.io.File
import java.lang.management.ManagementFactory
import java.util.Base64
import java.util.Locale

/** Where the live performance monitor is shown. */
enum class DevToolsMode { OVERLAY, WINDOW, TITLE_BAR }

/** One snapshot of the metrics shown by the performance monitor. */
data class SystemStats(
    val cpuProcess: Double,
    val cpuSystem: Double,
    val heapUsedBytes: Long,
    val heapMaxBytes: Long,
    val sysRamUsedBytes: Long,
    val sysRamTotalBytes: Long,
    val processRamBytes: Long,
    val threadCount: Int,
    val netDownBps: Long,
    val netUpBps: Long,
    val netDownTotalBytes: Long,
    val netUpTotalBytes: Long,
    val availableProcessors: Int,
    val uptimeMs: Long,
    val osName: String,
    val javaVersion: String,
    val gpuDevice: String,
)

/** Startup milestones measured from JVM start, in milliseconds (-1 when not reached). */
object StartupMetrics {
    @Volatile var windowShownMs: Long = -1L
    @Volatile var shellFrameMs: Long = -1L
    @Volatile var appFrameMs: Long = -1L
    @Volatile var backendReadyMs: Long = -1L

    private fun uptimeMs(): Long = ManagementFactory.getRuntimeMXBean().uptime

    fun markWindowShown() {
        if (windowShownMs < 0) windowShownMs = uptimeMs()
    }

    fun markShellFrame() {
        if (shellFrameMs < 0) shellFrameMs = uptimeMs()
    }

    fun markAppFrame() {
        if (appFrameMs < 0) appFrameMs = uptimeMs()
    }

    fun markBackendReady() {
        if (backendReadyMs < 0) backendReadyMs = uptimeMs()
    }
}

/**
 * Samples JVM and OS metrics for the Developer options monitor (the 1.55
 * overlay, window and title-bar modes). The network counters are read every
 * 10 seconds because on Windows they launch a process; the rest is sampled
 * every 2 seconds.
 */
object DevToolsMonitor {
    private const val NET_SAMPLE_MS = 10_000L

    private val osBean: com.sun.management.OperatingSystemMXBean? =
        ManagementFactory.getOperatingSystemMXBean() as? com.sun.management.OperatingSystemMXBean
    private val threadBean = ManagementFactory.getThreadMXBean()
    private val runtimeBean = ManagementFactory.getRuntimeMXBean()
    private val runtime = Runtime.getRuntime()
    private val memoryBean = ManagementFactory.getMemoryMXBean()
    private val gpuDevice: String =
        runCatching {
            GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.getIDstring()
        }.getOrNull().orEmpty().ifBlank { "—" }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _mode = MutableStateFlow(DevToolsMode.OVERLAY)
    val mode: StateFlow<DevToolsMode> = _mode.asStateFlow()

    private val _movable = MutableStateFlow(true)
    val movable: StateFlow<Boolean> = _movable.asStateFlow()

    private val _stats = MutableStateFlow(emptyStats())
    val stats: StateFlow<SystemStats> = _stats.asStateFlow()

    private var job: Job? = null

    private var lastRx = -1L
    private var lastTx = -1L
    private var lastNetSampleMs = 0L
    private var netDownBps = -1L
    private var netUpBps = -1L
    private var netDownTotal = -1L
    private var netUpTotal = -1L

    fun load() {
        val settings = Settings.shared
        _enabled.value = settings.devtoolsUnlocked && settings.devtoolsMonitorEnabled
        _mode.value = runCatching { DevToolsMode.valueOf(settings.devtoolsMonitorMode) }.getOrDefault(DevToolsMode.OVERLAY)
        _movable.value = settings.devtoolsOverlayMovable
        if (_enabled.value) start() else stop()
    }

    fun setEnabled(value: Boolean) {
        _enabled.value = value
        Settings.shared.devtoolsMonitorEnabled = value
        if (value) start() else stop()
    }

    fun setMode(value: DevToolsMode) {
        _mode.value = value
        Settings.shared.devtoolsMonitorMode = value.name
    }

    fun setMovable(value: Boolean) {
        _movable.value = value
        Settings.shared.devtoolsOverlayMovable = value
    }

    fun start() {
        if (job?.isActive == true) return
        job =
            scope.launch {
                while (isActive) {
                    withContext(Dispatchers.IO) { runCatching { sample() } }
                    delay(2_000L)
                }
            }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun emptyStats() =
        SystemStats(
            cpuProcess = -1.0,
            cpuSystem = -1.0,
            heapUsedBytes = 0,
            heapMaxBytes = 0,
            sysRamUsedBytes = -1,
            sysRamTotalBytes = -1,
            processRamBytes = -1,
            threadCount = 0,
            netDownBps = -1,
            netUpBps = -1,
            netDownTotalBytes = -1,
            netUpTotalBytes = -1,
            availableProcessors = runtime.availableProcessors(),
            uptimeMs = 0,
            osName = System.getProperty("os.name").orEmpty(),
            javaVersion = System.getProperty("java.version").orEmpty(),
            gpuDevice = gpuDevice,
        )

    private fun sample() {
        val cpuProcess = osBean?.processCpuLoad?.takeIf { it >= 0 } ?: -1.0
        val cpuSystem = osBean?.systemCpuLoad?.takeIf { it >= 0 } ?: -1.0
        val heapUsed = runtime.totalMemory() - runtime.freeMemory()
        val heapMax = runtime.maxMemory()
        val ramTotal = osBean?.totalMemorySize ?: -1
        val ramFree = osBean?.freeMemorySize ?: -1
        val ramUsed = if (ramTotal >= 0 && ramFree >= 0) ramTotal - ramFree else -1
        val processRam = readProcessRam()
        val threads = threadBean.threadCount

        val now = System.currentTimeMillis()
        if (now - lastNetSampleMs >= NET_SAMPLE_MS) {
            val (rx, tx) = readNetworkTotals()
            if (lastRx >= 0 && rx >= 0 && tx >= 0 && now > lastNetSampleMs) {
                val dtSec = (now - lastNetSampleMs) / 1000.0
                if (dtSec > 0) {
                    netDownBps = ((rx - lastRx) / dtSec).toLong().coerceAtLeast(0)
                    netUpBps = ((tx - lastTx) / dtSec).toLong().coerceAtLeast(0)
                }
            }
            lastRx = rx
            lastTx = tx
            netDownTotal = rx
            netUpTotal = tx
            lastNetSampleMs = now
        }

        _stats.value =
            SystemStats(
                cpuProcess = cpuProcess,
                cpuSystem = cpuSystem,
                heapUsedBytes = heapUsed,
                heapMaxBytes = heapMax,
                sysRamUsedBytes = ramUsed,
                sysRamTotalBytes = ramTotal,
                processRamBytes = processRam,
                threadCount = threads,
                netDownBps = netDownBps,
                netUpBps = netUpBps,
                netDownTotalBytes = netDownTotal,
                netUpTotalBytes = netUpTotal,
                availableProcessors = runtime.availableProcessors(),
                uptimeMs = runtimeBean.uptime,
                osName = System.getProperty("os.name").orEmpty(),
                javaVersion = System.getProperty("java.version").orEmpty(),
                gpuDevice = gpuDevice,
            )
    }

    private fun readProcessRam(): Long {
        val value =
            when {
                OsUtil.isWindows -> windowsProcessRam()
                OsUtil.isLinux -> linuxProcessRam()
                else -> committedMemory()
            }
        return value.takeIf { it > 0 } ?: committedMemory()
    }

    private fun committedMemory(): Long =
        runCatching {
            memoryBean.heapMemoryUsage.committed + memoryBean.nonHeapMemoryUsage.committed
        }.getOrDefault(-1L)

    private fun windowsProcessRam(): Long =
        runCatching {
            val getProcessMemoryInfo = Function.getFunction("psapi", "GetProcessMemoryInfo", Function.ALT_CONVENTION)
            val is64 = Native.POINTER_SIZE == 8
            val size = if (is64) 72 else 40
            val counters = Memory(size.toLong())
            counters.clear()
            counters.setInt(0, size)
            val ok =
                getProcessMemoryInfo.invoke(
                    Integer::class.java,
                    arrayOf(Pointer.createConstant(-1L), counters, size),
                )
            if (ok == 0) {
                -1L
            } else if (is64) {
                counters.getLong(16)
            } else {
                Integer.toUnsignedLong(counters.getInt(12))
            }
        }.getOrDefault(-1L)

    private fun linuxProcessRam(): Long =
        runCatching {
            val line = File("/proc/self/status").readLines().firstOrNull { it.startsWith("VmRSS:") }
                ?: return@runCatching -1L
            val kb = line.split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: return@runCatching -1L
            kb * 1024
        }.getOrDefault(-1L)

    private fun readNetworkTotals(): Pair<Long, Long> =
        runCatching {
            when {
                OsUtil.isLinux -> linuxNetTotals()
                OsUtil.isMac -> macNetTotals()
                OsUtil.isWindows -> windowsNetTotals()
                else -> -1L to -1L
            }
        }.getOrDefault(-1L to -1L)

    private fun linuxNetTotals(): Pair<Long, Long> {
        var rx = 0L
        var tx = 0L
        File("/proc/net/dev").readLines().drop(2).forEach { line ->
            val idx = line.indexOf(':')
            if (idx < 0) return@forEach
            val iface = line.substring(0, idx).trim()
            if (iface == "lo") return@forEach
            val fields = line.substring(idx + 1).trim().split(Regex("\\s+"))
            if (fields.size >= 9) {
                rx += fields[0].toLongOrNull() ?: 0L
                tx += fields[8].toLongOrNull() ?: 0L
            }
        }
        return rx to tx
    }

    private fun macNetTotals(): Pair<Long, Long> {
        val out =
            ProcessBuilder("netstat", "-ib")
                .redirectErrorStream(true)
                .start()
                .inputStream
                .bufferedReader()
                .readText()
        var rx = 0L
        var tx = 0L
        var rxIdx = -1
        var txIdx = -1
        for (line in out.lines()) {
            if (line.contains("Ibytes") && line.contains("Obytes")) {
                val header = line.split(Regex("\\s+"))
                rxIdx = header.indexOfFirst { it == "Ibytes" }
                txIdx = header.indexOfFirst { it == "Obytes" }
                continue
            }
            if (rxIdx < 0) continue
            val fields = line.split(Regex("\\s+"))
            if (fields.size > maxOf(rxIdx, txIdx)) {
                rx += fields.getOrNull(rxIdx)?.toLongOrNull() ?: 0L
                tx += fields.getOrNull(txIdx)?.toLongOrNull() ?: 0L
            }
        }
        return rx to tx
    }

    private fun windowsNetTotals(): Pair<Long, Long> {
        val fast =
            runCatching {
                val out =
                    ProcessBuilder("netstat.exe", "-e")
                        .redirectErrorStream(true)
                        .start()
                        .inputStream
                        .bufferedReader()
                        .readText()
                val row =
                    out.lineSequence()
                        .map { it.trim().split(Regex("\\s+")) }
                        .firstOrNull { fields ->
                            fields.size >= 2 && fields.takeLast(2).all { tok -> tok.isNotEmpty() && tok.all { c -> c in '0'..'9' } }
                        }
                if (row != null) row[row.size - 2].toLong() to row[row.size - 1].toLong() else null
            }.getOrNull()
        if (fast != null && fast.first >= 0 && fast.second >= 0) return fast
        return windowsNetTotalsViaPowerShell()
    }

    private fun windowsNetTotalsViaPowerShell(): Pair<Long, Long> {
        val script =
            """
            ${'$'}ErrorActionPreference = 'Stop'
            (Get-NetAdapterStatistics -ErrorAction SilentlyContinue | Measure-Object -Property ReceivedBytes, SentBytes -Sum | ForEach-Object { [long]${'$'}_.Sum }) -join ' '
            """.trimIndent()
        val encoded = Base64.getEncoder().encodeToString(script.toByteArray(Charsets.UTF_16LE))
        val out =
            runCatching {
                ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-EncodedCommand", encoded,
                ).redirectErrorStream(true).start().inputStream.bufferedReader().readText()
            }.getOrDefault("")
        val match = Regex("(\\d+)\\s+(\\d+)").find(out.trim())
        return if (match != null) {
            (match.groupValues[1].toLongOrNull() ?: -1L) to (match.groupValues[2].toLongOrNull() ?: -1L)
        } else {
            -1L to -1L
        }
    }
}

fun formatMonitorBytes(bytes: Long): String =
    when {
        bytes < 0 -> "—"
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(Locale.ROOT, bytes / 1024.0)
        bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(Locale.ROOT, bytes / (1024.0 * 1024))
        else -> "%.2f GB".format(Locale.ROOT, bytes / (1024.0 * 1024 * 1024))
    }

fun formatMonitorSpeed(bytesPerSecond: Long): String =
    if (bytesPerSecond < 0) "—" else "${formatMonitorBytes(bytesPerSecond)}/s"

fun formatMonitorPercent(value: Double): String = if (value < 0) "—" else "%.1f%%".format(Locale.ROOT, value * 100)

fun formatMonitorUptime(ms: Long): String {
    if (ms < 0) return "—"
    val totalSec = ms / 1000
    val d = totalSec / 86400
    val h = (totalSec % 86400) / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (d > 0) "${d}d ${h}h" else if (h > 0) "${h}h ${m}m" else "${m}m ${s}s"
}

fun SystemStats.monitorTitleBarText(): String =
    " · CPU ${formatMonitorPercent(cpuProcess)} · RAM ${formatMonitorBytes(processRamBytes)}"
