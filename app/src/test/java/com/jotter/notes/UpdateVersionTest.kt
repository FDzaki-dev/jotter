package com.jotter.notes

import com.jotter.notes.updater.isReleaseInstalled
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun sameOrNewerBuildIsInstalled() {
        assertTrue(isReleaseInstalled("2.0.0-build58", "build-20261222-58"))
        assertTrue(isReleaseInstalled("2.0.0-build100", "build-20261222-99"))
    }

    @Test
    fun olderBuildNeedsUpdate() {
        assertFalse(isReleaseInstalled("2.0.0-build9", "build-20261222-10"))
    }

    @Test
    fun unknownFormatNeedsUpdate() {
        assertFalse(isReleaseInstalled("2.0.0-dev", "build-20261222-58"))
        assertFalse(isReleaseInstalled(null, "build-20261222-58"))
        assertFalse(isReleaseInstalled("2.0.0-build58", "v2"))
    }
}
