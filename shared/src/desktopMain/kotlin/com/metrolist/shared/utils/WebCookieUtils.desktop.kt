package com.metrolist.shared.utils

import java.io.File
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

actual suspend fun clearWebCookies() {
    val appDirectory = XdgUtils.getXdgDataHome()
    listOf(File(appDirectory, "WebView"), File(appDirectory, "WebView-Spotify")).forEach {
        deleteWebViewProfileDirectory(it, appDirectory)
    }
}

internal fun deleteWebViewProfileDirectory(
    profileDirectory: File,
    allowedRoot: File,
) {
    val homePath = allowedRoot.toPath().toAbsolutePath().normalize()
    val profilePath = profileDirectory.toPath().toAbsolutePath().normalize()
    check(profilePath != homePath && profilePath.startsWith(homePath)) {
        "Refusing to clear a WebView profile outside the app data directory."
    }

    var current = homePath
    for (segment in homePath.relativize(profilePath)) {
        current = current.resolve(segment)
        check(!Files.isSymbolicLink(current)) { "Refusing to clear a WebView profile through a symbolic link." }
    }
    if (!Files.exists(profilePath, LinkOption.NOFOLLOW_LINKS)) return

    Files.walkFileTree(
        profilePath,
        object : SimpleFileVisitor<java.nio.file.Path>() {
            override fun visitFile(
                file: java.nio.file.Path,
                attrs: BasicFileAttributes,
            ): FileVisitResult {
                Files.delete(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(
                directory: java.nio.file.Path,
                error: java.io.IOException?,
            ): FileVisitResult {
                if (error != null) throw error
                Files.delete(directory)
                return FileVisitResult.CONTINUE
            }
        },
    )
    check(!Files.exists(profilePath, LinkOption.NOFOLLOW_LINKS)) { "Unable to clear the persistent WebView login profile." }
}
