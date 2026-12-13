package com.example.engine

/**
 * Pure-JVM detector for very fast Backspace double-taps.
 * Ensures normal single taps, slow repeated taps, interleaved typing, and long-press hold repeats
 * continue working as usual without falsely showing the "All Clear" popup.
 */
class BackspaceDoubleTapDetector(
    private val quickDoubleTapWindowMs: Long = DEFAULT_QUICK_DOUBLE_TAP_WINDOW_MS
) {
    private var lastQuickTapDownMs: Long = 0L
    private var lastPressWasHoldRepeat: Boolean = false

    fun onBackspaceDown(nowMs: Long): Boolean {
        val elapsed = nowMs - lastQuickTapDownMs
        val isQuickDoubleTap = !lastPressWasHoldRepeat &&
            lastQuickTapDownMs > 0L &&
            elapsed in 1L..quickDoubleTapWindowMs

        lastPressWasHoldRepeat = false
        lastQuickTapDownMs = if (isQuickDoubleTap) 0L else nowMs
        return isQuickDoubleTap
    }

    fun onBackspaceHoldRepeat() {
        lastPressWasHoldRepeat = true
        lastQuickTapDownMs = 0L
    }

    fun onNonBackspaceKey() {
        lastPressWasHoldRepeat = false
        lastQuickTapDownMs = 0L
    }

    fun reset() {
        lastPressWasHoldRepeat = false
        lastQuickTapDownMs = 0L
    }

    companion object {
        const val DEFAULT_QUICK_DOUBLE_TAP_WINDOW_MS = 280L
    }
}

data class LineUndoSnapshot(
    val deletedLineContent: String,
    val includesLeadingNewline: Boolean = false
) {
    val textToRestore: String
        get() = if (includesLeadingNewline) "\n$deletedLineContent" else deletedLineContent
}

/**
 * Tracks deletion bursts on the active line and reveals a one-tap "Undo" pill
 * ONLY when an entire line of meaningful text (>= 3 non-whitespace characters) is deleted.
 * Never triggers Undo when deleting only 1 or 2 characters or part of a line.
 */
class SmartDeletionTracker(
    private val minUndoLineChars: Int = MIN_FULL_LINE_UNDO_CHARS
) {
    private val deletedLineChunks = StringBuilder()
    private var isTrackingLine: Boolean = false
    private var expectedRemainingBeforeLine: String = ""
    private var expectedRemainingAfterLine: String = ""

    var pendingUndo: LineUndoSnapshot? = null
        private set

    fun recordDeletion(
        beforeCursor: String,
        afterCursor: String,
        deletedFragment: String,
        wasSelectionDelete: Boolean = false
    ) {
        if (deletedFragment.isEmpty()) return

        val beforeLine = beforeCursor.substringAfterLast('\n', beforeCursor)
        val afterLine = afterCursor.substringBefore('\n', afterCursor)

        // Case 1: Selected text was deleted in one action (e.g. user selected an entire line)
        if (wasSelectionDelete) {
            isTrackingLine = false
            deletedLineChunks.clear()
            expectedRemainingBeforeLine = ""
            expectedRemainingAfterLine = ""

            val normalizedContent = deletedFragment.trim('\n')
            val spansMultipleContentLines = normalizedContent.contains('\n')
            val isWholeLineSelected = beforeLine.isEmpty() &&
                (afterLine.isEmpty() || deletedFragment.endsWith('\n')) &&
                !spansMultipleContentLines

            if (isWholeLineSelected && meetsUndoThreshold(normalizedContent)) {
                pendingUndo = LineUndoSnapshot(
                    deletedLineContent = deletedFragment,
                    includesLeadingNewline = false
                )
            } else {
                pendingUndo = null
                // If user deleted selection at the end of a partial line, start tracking remainder
                if (!deletedFragment.contains('\n') && afterLine.isEmpty()) {
                    isTrackingLine = true
                    deletedLineChunks.append(deletedFragment)
                    expectedRemainingBeforeLine = beforeLine
                    expectedRemainingAfterLine = afterLine
                }
            }
            return
        }

        // Case 2: Deleting a lone newline right after an entire line was just deleted
        if (deletedFragment == "\n" && beforeLine.isEmpty()) {
            val currentUndo = pendingUndo
            if (currentUndo != null && !currentUndo.includesLeadingNewline) {
                pendingUndo = currentUndo.copy(includesLeadingNewline = true)
            } else {
                pendingUndo = null
            }
            isTrackingLine = false
            deletedLineChunks.clear()
            expectedRemainingBeforeLine = ""
            expectedRemainingAfterLine = ""
            return
        }

        // Case 3: Deleting across a newline in a single batch (rare) — focus on the portion from current line
        val effectiveDeleted = if (deletedFragment.contains('\n')) {
            // Only keep if deletion ended cleanly at line boundary without eating previous line content
            val afterLastNl = deletedFragment.substringAfterLast('\n')
            if (afterLastNl.isEmpty()) {
                pendingUndo = null
                resetLineTracking()
                return
            }
            afterLastNl
        } else {
            deletedFragment
        }

        // If cursor jumped externally or user started deleting a different line, restart tracking cleanly
        if (!isTrackingLine ||
            beforeLine != expectedRemainingBeforeLine ||
            afterLine != expectedRemainingAfterLine
        ) {
            deletedLineChunks.clear()
            isTrackingLine = true
            pendingUndo = null
        }

        // Guard: beforeLine must actually end with effectiveDeleted (or fallback safely)
        val remainingBeforeLine = if (beforeLine.endsWith(effectiveDeleted)) {
            beforeLine.dropLast(effectiveDeleted.length)
        } else if (beforeLine.length >= effectiveDeleted.length) {
            beforeLine.dropLast(effectiveDeleted.length)
        } else {
            ""
        }

        deletedLineChunks.insert(0, effectiveDeleted)
        expectedRemainingBeforeLine = remainingBeforeLine
        expectedRemainingAfterLine = afterLine

        // Check if the ENTIRE line is now deleted (no chars left before or after cursor on this line)
        if (remainingBeforeLine.isEmpty() && afterLine.isEmpty()) {
            val fullDeletedLine = deletedLineChunks.toString()
            if (meetsUndoThreshold(fullDeletedLine)) {
                pendingUndo = LineUndoSnapshot(
                    deletedLineContent = fullDeletedLine,
                    includesLeadingNewline = false
                )
            } else {
                pendingUndo = null
            }
            isTrackingLine = false
            deletedLineChunks.clear()
            expectedRemainingBeforeLine = ""
            expectedRemainingAfterLine = ""
        } else {
            pendingUndo = null
        }
    }

    fun recordComposingBackspace(
        beforeCursorBefore: String,
        beforeCursorAfter: String,
        afterCursor: String
    ) {
        val beforeLineBefore = beforeCursorBefore.substringAfterLast('\n', beforeCursorBefore)
        val beforeLineAfter = beforeCursorAfter.substringAfterLast('\n', beforeCursorAfter)
        val afterLine = afterCursor.substringBefore('\n', afterCursor)

        if (!isTrackingLine ||
            beforeLineBefore != expectedRemainingBeforeLine ||
            afterLine != expectedRemainingAfterLine
        ) {
            deletedLineChunks.clear()
            isTrackingLine = true
            pendingUndo = null
        }

        val commonPrefixLen = beforeLineBefore.commonPrefixWith(beforeLineAfter).length
        val removedSuffix = beforeLineBefore.substring(commonPrefixLen)
        val newSuffix = beforeLineAfter.substring(commonPrefixLen)

        if (newSuffix.isEmpty() && removedSuffix.isNotEmpty()) {
            deletedLineChunks.insert(0, removedSuffix)
        } else if (beforeLineAfter.isEmpty() && beforeLineBefore.isNotEmpty()) {
            val alreadyDeleted = deletedLineChunks.toString()
            deletedLineChunks.clear()
            deletedLineChunks.append(beforeLineBefore).append(alreadyDeleted)
        } else {
            // Re-anchor cleanly using the delta if composing spell-transform changed mid-word
            val tail = deletedLineChunks.toString()
            if (removedSuffix.isNotEmpty()) {
                deletedLineChunks.clear()
                deletedLineChunks.append(removedSuffix).append(tail)
            }
        }

        expectedRemainingBeforeLine = beforeLineAfter
        expectedRemainingAfterLine = afterLine

        if (beforeLineAfter.isEmpty() && afterLine.isEmpty()) {
            val fullDeletedLine = deletedLineChunks.toString()
            if (meetsUndoThreshold(fullDeletedLine)) {
                pendingUndo = LineUndoSnapshot(
                    deletedLineContent = fullDeletedLine,
                    includesLeadingNewline = false
                )
            } else {
                pendingUndo = null
            }
            isTrackingLine = false
            deletedLineChunks.clear()
            expectedRemainingBeforeLine = ""
            expectedRemainingAfterLine = ""
        } else {
            pendingUndo = null
        }
    }

    fun onTextCommitted() {
        pendingUndo = null
        resetLineTracking()
    }

    fun onFullClear() {
        pendingUndo = null
        resetLineTracking()
    }

    fun consumePendingUndo(): LineUndoSnapshot? {
        val snapshot = pendingUndo
        pendingUndo = null
        resetLineTracking()
        return snapshot
    }

    fun reset() {
        pendingUndo = null
        resetLineTracking()
    }

    private fun resetLineTracking() {
        isTrackingLine = false
        deletedLineChunks.clear()
        expectedRemainingBeforeLine = ""
        expectedRemainingAfterLine = ""
    }

    private fun meetsUndoThreshold(text: String): Boolean {
        val trimmed = text.trim()
        return text.length >= minUndoLineChars && trimmed.length >= minUndoLineChars
    }

    companion object {
        const val MIN_FULL_LINE_UNDO_CHARS = 3
    }
}
