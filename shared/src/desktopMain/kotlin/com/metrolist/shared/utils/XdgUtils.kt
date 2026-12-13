/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.utils

import java.io.File

/**
 * Every path the desktop edition writes lives under `~/.axolotlmusic`, the
 * folder the previous desktop edition used. `AXOLOTL_CONFIG_DIR` moves the
 * whole profile for tests and portable installs.
 */
object XdgUtils {
    private val appRoot: File by lazy {
        val override = System.getenv("AXOLOTL_CONFIG_DIR")?.takeIf(String::isNotBlank)
        (override?.let(::File) ?: File(System.getProperty("user.home"), ".axolotlmusic")).apply { mkdirs() }
    }

    fun getXdgDataHome(): File = appRoot

    fun getXdgCacheHome(): File = appRoot

    fun getXdgStateHome(): File = appRoot

    fun getXdgConfigHome(): File = appRoot

    /** The operating system's own data folder, for files other programs read. */
    fun getSystemDataHome(): File {
        val env = System.getenv("XDG_DATA_HOME")
        return if (env != null && File(env).isAbsolute) {
            File(env)
        } else {
            File(System.getProperty("user.home"), ".local/share")
        }
    }
}
