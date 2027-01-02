package com.metrolist.desktop.utils

import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLibrary

internal enum class DesktopRenderBackend {
    AUTO,
    DIRECT3D,
    OPENGL,
    SOFTWARE,
    METAL,
}

internal fun desktopRenderBackends(
    osName: String = System.getProperty("os.name"),
    osArch: String = System.getProperty("os.arch"),
): List<DesktopRenderBackend> {
    val windows = osName.startsWith("Windows", ignoreCase = true)
    val mac = osName.startsWith("Mac", ignoreCase = true)
    val arm64 = osArch.equals("aarch64", ignoreCase = true) || osArch.equals("arm64", ignoreCase = true)
    return DesktopRenderBackend.entries.filter {
        when (it) {
            DesktopRenderBackend.DIRECT3D -> windows
            DesktopRenderBackend.OPENGL -> !windows || !arm64
            DesktopRenderBackend.METAL -> mac
            else -> true
        }
    }
}

internal fun desktopRenderApiOverride(
    choice: String,
    osName: String,
    osArch: String,
    environment: String?,
    property: String?,
): String? {
    if (environment != null || property != null) return null
    val chosen =
        desktopRenderBackends(osName, osArch)
            .firstOrNull { it.name == choice && it != DesktopRenderBackend.AUTO }
    if (chosen != null) return chosen.name
    // Windows falls back to OpenGL when Direct3D 12 has no adapter; on old Intel
    // drivers that OpenGL path blocks in glFinish for about a second per frame.
    // Keep the normal hardware path whenever a Direct3D 12 device exists.
    if (choice == DesktopRenderBackend.AUTO.name && osName.startsWith("Windows", ignoreCase = true) && !direct3D12Available()) {
        return DesktopRenderBackend.SOFTWARE.name
    }
    return null
}

/**
 * One COM call into d3d12.dll: whether the machine can create a device. It runs
 * before Skiko, is wrapped in runCatching, and answers `true` when the probe
 * itself cannot run, so an unknown host keeps the normal Direct3D preference.
 */
private object Direct3D12 {
    private const val D3D_FEATURE_LEVEL_11_0 = 0xB000

    fun isAvailable(): Boolean =
        try {
            val library = NativeLibrary.getInstance("d3d12")
            val createDevice = library.getFunction("D3D12CreateDevice")
            // IID_ID3D12Device = {189819f1-1db6-4b57-be54-1821339b85f7}, in GUID layout.
            val iid = Memory(16)
            iid.setInt(0, 0x189819f1)
            iid.setShort(4, 0x1db6.toShort())
            iid.setShort(6, 0x4b57.toShort())
            iid.write(8, byteArrayOf(0xbe.toByte(), 0x54, 0x18, 0x21, 0x33, 0x9b.toByte(), 0x85.toByte(), 0xf7.toByte()), 0, 8)
            val devicePointer = Memory(Native.POINTER_SIZE.toLong()).apply { clear() }
            val result =
                createDevice.invokeInt(
                    arrayOf(null, D3D_FEATURE_LEVEL_11_0, iid, devicePointer),
                )
            // The device reference is intentionally kept for the process lifetime.
            result >= 0 && devicePointer.getPointer(0) != null
        } catch (_: Throwable) {
            true
        }
}

private fun direct3D12Available(): Boolean = Direct3D12.isAvailable()
