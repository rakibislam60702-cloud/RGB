package com.example

import com.example.ui.components.SmartToolbarContentMode
import com.example.ui.components.SmartToolbarStateResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartDynamicToolbarTest {

    @Test
    fun idleStateWithoutTypingOrMediaIsCompletelyEmpty() {
        val mode = SmartToolbarStateResolver.resolveSmartToolbarMode(
            isLauncherOpen = false,
            isOverlayActive = false,
            isInlineSearchTyping = false,
            isVoiceListening = false,
            hasActiveTypingInField = false,
            hasPendingUndo = false,
            hasSuggestionChipsToShow = false,
            hasScreenshotCandidate = false,
            hasClipboardCandidate = false
        )
        assertEquals(SmartToolbarContentMode.IDLE_EMPTY, mode)
    }

    @Test
    fun strictPriorityOrderResolvesLauncherTypingScreenshotClipboard() {
        // 1. Launcher takes highest precedence over everything else
        assertEquals(
            SmartToolbarContentMode.LAUNCHER,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = true,
                isOverlayActive = false,
                isInlineSearchTyping = false,
                isVoiceListening = false,
                hasActiveTypingInField = true,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = true,
                hasClipboardCandidate = true
            )
        )

        // 2. Active typing overrides screenshot and clipboard
        assertEquals(
            SmartToolbarContentMode.TYPING_SUGGESTIONS,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = false,
                isInlineSearchTyping = false,
                isVoiceListening = false,
                hasActiveTypingInField = true,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = true,
                hasClipboardCandidate = true
            )
        )

        // 3. Screenshot overrides clipboard when not typing
        assertEquals(
            SmartToolbarContentMode.SCREENSHOT_PREVIEW,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = false,
                isInlineSearchTyping = false,
                isVoiceListening = false,
                hasActiveTypingInField = false,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = true,
                hasClipboardCandidate = true
            )
        )

        // 4. Clipboard preview shows when no typing or screenshot is pending
        assertEquals(
            SmartToolbarContentMode.CLIPBOARD_PREVIEW,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = false,
                isInlineSearchTyping = false,
                isVoiceListening = false,
                hasActiveTypingInField = false,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = false,
                hasClipboardCandidate = true
            )
        )
    }

    @Test
    fun pendingLineUndoShowsTypingSuggestionsEvenAfterFieldCleared() {
        val mode = SmartToolbarStateResolver.resolveSmartToolbarMode(
            isLauncherOpen = false,
            isOverlayActive = false,
            isInlineSearchTyping = false,
            isVoiceListening = false,
            hasActiveTypingInField = false,
            hasPendingUndo = true,
            hasSuggestionChipsToShow = false,
            hasScreenshotCandidate = true,
            hasClipboardCandidate = true
        )
        assertEquals(SmartToolbarContentMode.TYPING_SUGGESTIONS, mode)
    }

    @Test
    fun overlaysInlineSearchAndVoiceHideDynamicCenterContent() {
        assertEquals(
            SmartToolbarContentMode.IDLE_EMPTY,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = true,
                isInlineSearchTyping = false,
                isVoiceListening = false,
                hasActiveTypingInField = true,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = true,
                hasClipboardCandidate = true
            )
        )
        assertEquals(
            SmartToolbarContentMode.IDLE_EMPTY,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = false,
                isInlineSearchTyping = true,
                isVoiceListening = false,
                hasActiveTypingInField = true,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = false,
                hasClipboardCandidate = true
            )
        )
        assertEquals(
            SmartToolbarContentMode.IDLE_EMPTY,
            SmartToolbarStateResolver.resolveSmartToolbarMode(
                isLauncherOpen = false,
                isOverlayActive = false,
                isInlineSearchTyping = false,
                isVoiceListening = true,
                hasActiveTypingInField = true,
                hasPendingUndo = false,
                hasSuggestionChipsToShow = true,
                hasScreenshotCandidate = false,
                hasClipboardCandidate = false
            )
        )
    }
}
