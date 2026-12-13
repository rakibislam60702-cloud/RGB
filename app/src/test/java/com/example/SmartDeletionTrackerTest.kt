package com.example

import com.example.engine.BackspaceDoubleTapDetector
import com.example.engine.SmartDeletionTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartDeletionTrackerTest {

    @Test
    fun `quick double-tap triggers All Clear popup while slow taps and hold-repeats do not`() {
        val detector = BackspaceDoubleTapDetector(quickDoubleTapWindowMs = 280L)

        // Single tap
        assertFalse(detector.onBackspaceDown(1000L))
        // Second tap quickly (180ms later) -> triggers All Clear popup
        assertTrue(detector.onBackspaceDown(1180L))
        // Immediately tapping a 3rd time shouldn't re-fire until next pair
        assertFalse(detector.onBackspaceDown(1300L))

        // Slow tap (> 280ms later) -> normal single delete, no popup
        assertFalse(detector.onBackspaceDown(1700L))

        // Interleaved non-backspace key cancels double-tap pairing
        detector.onNonBackspaceKey()
        assertFalse(detector.onBackspaceDown(1750L))

        // Long-press hold repeat on first press clears quick-tap eligibility
        detector.onBackspaceHoldRepeat()
        assertFalse(detector.onBackspaceDown(1850L))
    }

    @Test
    fun `deleting 1 or 2 characters never shows Undo even if the line becomes empty`() {
        val tracker = SmartDeletionTracker()

        // 1-char line "a" deleted completely -> NO Undo
        tracker.recordDeletion(beforeCursor = "a", afterCursor = "", deletedFragment = "a")
        assertNull(tracker.pendingUndo)

        // 2-char line "hi" deleted completely -> NO Undo
        tracker.recordDeletion(beforeCursor = "hi", afterCursor = "", deletedFragment = "i")
        assertNull(tracker.pendingUndo)
        tracker.recordDeletion(beforeCursor = "h", afterCursor = "", deletedFragment = "h")
        assertNull(tracker.pendingUndo)

        // 2-char line with trailing space "ok " -> NO Undo
        tracker.recordDeletion(beforeCursor = "ok ", afterCursor = "", deletedFragment = " ")
        tracker.recordDeletion(beforeCursor = "ok", afterCursor = "", deletedFragment = "k")
        tracker.recordDeletion(beforeCursor = "o", afterCursor = "", deletedFragment = "o")
        assertNull(tracker.pendingUndo)

        // Deleting 1 or 2 chars from a longer line -> NO Undo
        tracker.recordDeletion(beforeCursor = "Hello world", afterCursor = "", deletedFragment = "d")
        assertNull(tracker.pendingUndo)
        tracker.recordDeletion(beforeCursor = "Hello worl", afterCursor = "", deletedFragment = "l")
        assertNull(tracker.pendingUndo)
    }

    @Test
    fun `partial line deletion does not show Undo until entire line is deleted`() {
        val tracker = SmartDeletionTracker()
        var current = "Good morning friend"

        // Delete "friend" (6 chars) leaving "Good morning " -> NOT whole line, so NO Undo
        val word1 = "friend"
        tracker.recordDeletion(beforeCursor = current, afterCursor = "", deletedFragment = word1)
        current = current.dropLast(word1.length)
        assertNull(tracker.pendingUndo)

        // Delete " morning " leaving "Good" -> still NOT whole line, so NO Undo
        val word2 = " morning "
        tracker.recordDeletion(beforeCursor = current, afterCursor = "", deletedFragment = word2)
        current = current.dropLast(word2.length)
        assertNull(tracker.pendingUndo)

        // Delete remaining "Good" char-by-char -> NOW entire line is deleted -> shows Undo for full line
        while (current.isNotEmpty()) {
            val ch = current.takeLast(1)
            tracker.recordDeletion(beforeCursor = current, afterCursor = "", deletedFragment = ch)
            current = current.dropLast(1)
        }

        val undo = tracker.pendingUndo
        assertNotNull(undo)
        assertEquals("Good morning friend", undo?.textToRestore)

        // Consuming Undo restores once and clears pill
        assertEquals("Good morning friend", tracker.consumePendingUndo()?.textToRestore)
        assertNull(tracker.pendingUndo)
    }

    @Test
    fun `multiline deletion shows Undo only for deleted line and handles trailing newline cleanly`() {
        val tracker = SmartDeletionTracker()
        val line1 = "First line stays"
        val line2 = "Second line here"
        var before = "$line1\n$line2"

        // Delete line2 char-by-char back to "\n"
        while (before.length > "$line1\n".length) {
            val ch = before.takeLast(1)
            tracker.recordDeletion(beforeCursor = before, afterCursor = "", deletedFragment = ch)
            before = before.dropLast(1)
        }

        assertNotNull(tracker.pendingUndo)
        assertEquals(line2, tracker.pendingUndo?.textToRestore)

        // If user also taps backspace 1 more time to delete the '\n', Undo preserves leading newline
        tracker.recordDeletion(beforeCursor = before, afterCursor = "", deletedFragment = "\n")
        assertNotNull(tracker.pendingUndo)
        assertEquals("\n$line2", tracker.pendingUndo?.textToRestore)
    }

    @Test
    fun `deleting half a line when text remains after cursor does not trigger Undo`() {
        val tracker = SmartDeletionTracker()
        // Cursor is in the middle: "Hello |world"
        var before = "Hello "
        val after = "world"

        while (before.isNotEmpty()) {
            val ch = before.takeLast(1)
            tracker.recordDeletion(beforeCursor = before, afterCursor = after, deletedFragment = ch)
            before = before.dropLast(1)
        }

        // "world" is still on the line after cursor, so the entire line was NOT deleted
        assertNull(tracker.pendingUndo)
    }

    @Test
    fun `selecting an entire line and deleting triggers Undo while new typing clears it`() {
        val tracker = SmartDeletionTracker()

        tracker.recordDeletion(
            beforeCursor = "First line\n",
            afterCursor = "",
            deletedFragment = "Selected full line",
            wasSelectionDelete = true
        )
        assertEquals("Selected full line", tracker.pendingUndo?.textToRestore)

        // Typing a new character clears pending Undo
        tracker.onTextCommitted()
        assertNull(tracker.pendingUndo)
    }

    @Test
    fun `banglish composing backspace tracks full line undo cleanly`() {
        val tracker = SmartDeletionTracker()

        tracker.recordComposingBackspace("Ami", "Am", "")
        assertNull(tracker.pendingUndo)
        tracker.recordComposingBackspace("Am", "A", "")
        assertNull(tracker.pendingUndo)
        tracker.recordComposingBackspace("A", "", "")

        assertNotNull(tracker.pendingUndo)
        assertEquals("Ami", tracker.pendingUndo?.textToRestore)
    }
}
