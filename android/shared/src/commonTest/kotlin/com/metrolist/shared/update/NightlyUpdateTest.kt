package com.metrolist.shared.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NightlyUpdateTest {
    private val digest = "dd8080a245cf269d2d9b7d5c4a3f1e0a9b8c7d6e5f4a3b2c1d0e9f8a7b6c5d4e"

    @Test
    fun identicalDigestWithSha256PrefixIsNotAnUpdate() {
        val result = checkNightly("14.1.0.10", "4e7824bf", "sha256:$digest", digest)
        assertFalse(result.available)
        assertEquals(digest, result.installedDigest)
    }

    @Test
    fun differentDigestIsAnUpdate() {
        val result = checkNightly("14.1.0.10", "4e7824bf", "sha256:${"a".repeat(64)}", digest)
        assertTrue(result.available)
        assertEquals(digest, result.installedDigest)
    }

    @Test
    fun sameCommitMarksDigestInstalled() {
        val result = checkNightly("14.1.0.10+4e7824bf", "4e7824bf", "sha256:${"a".repeat(64)}", "")
        assertFalse(result.available)
        assertEquals("a".repeat(64), result.installedDigest)
    }

    @Test
    fun newerReleaseVersionIsAnUpdate() {
        assertTrue(isReleaseUpdate("14.1.0.5", "14.1.0.11", "sha256:$digest", digest, allowSameVersionDigest = true))
        assertTrue(isReleaseUpdate("14.1.0.10", "14.1.0.11", null, "", allowSameVersionDigest = true))
    }

    @Test
    fun rebuiltReleaseWithSameVersionIsAnUpdateForStableInstalls() {
        assertTrue(
            isReleaseUpdate("14.1.0.11", "14.1.0.11", "sha256:${"a".repeat(64)}", digest, allowSameVersionDigest = true),
        )
        assertFalse(
            isReleaseUpdate("14.1.0.11", "14.1.0.11", "sha256:${digest.uppercase()}", digest, allowSameVersionDigest = true),
        )
    }

    @Test
    fun nightlyBuildIsNotOfferedAnEqualVersionRelease() {
        assertFalse(
            isReleaseUpdate(
                "14.1.0.11+59a4d86",
                "14.1.0.11",
                "sha256:${"a".repeat(64)}",
                digest,
                allowSameVersionDigest = false,
            ),
        )
        assertFalse(
            isReleaseUpdate("14.1.0.12", "14.1.0.11", "sha256:${"a".repeat(64)}", digest, allowSameVersionDigest = true),
        )
    }
}
