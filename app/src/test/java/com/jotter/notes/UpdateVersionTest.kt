package com.jotter.notes

import org.junit.Assert.assertEquals
import com.jotter.notes.ui.components.buildLabel
import com.jotter.notes.ui.components.releaseNotes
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

    @Test
    fun labelBuildDariVersiDanTag() {
        assertEquals("#160", buildLabel("2.0.0-build160"))
        assertEquals("#161", buildLabel("build-20261222-161"))
    }

    @Test
    fun catatanRilisBersihDariMarkdown() {
        val body = "**Commit:** `a8ff9c5` — Batch v2_Batch145: Geser diganti\n**Build:** #161 (`build-20261222-161`)\n\n### APK per arsitektur\n- x.apk"
        assertEquals(listOf("Geser diganti"), releaseNotes(body))
    }
}
