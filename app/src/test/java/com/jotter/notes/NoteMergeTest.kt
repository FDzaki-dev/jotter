package com.jotter.notes

import com.jotter.notes.data.Note
import com.jotter.notes.viewmodel.mergeWithStored
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteMergeTest {
    private val base = Note(isPinned = true, reminderAt = 1_000L, reminderRepeat = 1)

    @Test
    fun externalChangesSurviveTextEdit() {
        val stored = base.copy(isPinned = false, reminderAt = 2_000L)
        val merged = mergeWithStored(base.copy(title = "baru"), base, stored)
        assertEquals("baru", merged.title)
        assertFalse(merged.isPinned)
        assertEquals(2_000L, merged.reminderAt)
    }

    @Test
    fun editorChangesWin() {
        val edited = base.copy(isPinned = false, reminderAt = null, reminderRepeat = 0)
        val merged = mergeWithStored(edited, base, base.copy(reminderAt = 2_000L))
        assertFalse(merged.isPinned)
        assertNull(merged.reminderAt)
        assertEquals(0, merged.reminderRepeat)
    }

    @Test
    fun newNoteKeepsEditedValues() {
        assertTrue(mergeWithStored(base, base, null).isPinned)
    }
}
