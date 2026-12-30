package com.metrolist.shared.update

const val NIGHTLY_TAG = "nightly"
const val UPDATE_CHANNEL_STABLE = "stable"
const val UPDATE_CHANNEL_NIGHTLY = "nightly"

/** The short commit in a nightly version such as `14.0.0+a0d7aaf`. */
fun nightlyBuildCommit(version: String): String? =
    version.substringAfter('+', "").takeIf { commit -> commit.length >= 7 && commit.all { it in '0'..'9' || it in 'a'..'f' } }

/** An unset channel follows the kind of build that is running. */
fun followsNightlyUpdates(
    channel: String,
    currentVersion: String,
): Boolean =
    when (channel) {
        UPDATE_CHANNEL_NIGHTLY -> true
        UPDATE_CHANNEL_STABLE -> false
        else -> nightlyBuildCommit(currentVersion) != null
    }

data class NightlyCheck(
    val available: Boolean,
    val installedDigest: String,
)

/**
 * A stable release is an update when its version is newer. When the version is equal, a rebuilt
 * release APK with a different digest is still an update for a non-nightly install.
 */
fun isReleaseUpdate(
    currentVersion: String,
    releaseVersion: String,
    releaseDigest: String?,
    installedDigest: String,
    allowSameVersionDigest: Boolean,
): Boolean {
    val current = ReleaseVersion.parse(currentVersion) ?: return false
    val release = ReleaseVersion.parse(releaseVersion) ?: return false
    val order = release.compareTo(current)
    if (order != 0) return order > 0
    if (!allowSameVersionDigest) return false
    val asset = releaseDigest?.trim()?.let { value -> value.substringAfter(':', value).lowercase() }.orEmpty()
    val installed = installedDigest.trim().lowercase()
    return asset.isNotEmpty() && installed.isNotEmpty() && asset != installed
}

/**
 * The nightly tag moves on every build, so the package digest tells whether the published package changed since the
 * one this install last confirmed. A nightly built from the running commit confirms its digest as installed.
 */
fun checkNightly(
    currentVersion: String,
    targetCommit: String?,
    assetDigest: String?,
    installedDigest: String,
): NightlyCheck {
    val asset = assetDigest?.trim()?.let { value -> value.substringAfter(':', value).lowercase() }
    val installed = installedDigest.trim().lowercase()
    val commit = nightlyBuildCommit(currentVersion)
    return when {
        asset.isNullOrEmpty() || asset == installed -> NightlyCheck(false, installed)
        commit != null && targetCommit?.startsWith(commit) == true -> NightlyCheck(false, asset)
        else -> NightlyCheck(true, installed)
    }
}
