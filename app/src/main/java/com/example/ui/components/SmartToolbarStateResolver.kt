package com.example.ui.components

/**
 * Strict mutually-exclusive center slot states for the single-row dynamic Gboard-style toolbar.
 */
enum class SmartToolbarContentMode {
    LAUNCHER,
    TYPING_SUGGESTIONS,
    SCREENSHOT_PREVIEW,
    CLIPBOARD_PREVIEW,
    IDLE_EMPTY
}

/**
 * Resolves what occupies the center dynamic slot between the permanent Four-Square Launcher (left)
 * and permanent Microphone button (right) using strict priority rules:
 *
 * 1. Explicit Launcher open -> [SmartToolbarContentMode.LAUNCHER] (complete feature bar)
 * 2. Active typing / pending line-undo / converter context -> [SmartToolbarContentMode.TYPING_SUGGESTIONS]
 * 3. Newly detected screenshot -> [SmartToolbarContentMode.SCREENSHOT_PREVIEW]
 * 4. Newly copied clipboard text -> [SmartToolbarContentMode.CLIPBOARD_PREVIEW]
 * 5. Idle / nothing active -> [SmartToolbarContentMode.IDLE_EMPTY] (completely clean empty bar)
 */
object SmartToolbarStateResolver {

    fun resolveSmartToolbarMode(
        isLauncherOpen: Boolean,
        isOverlayActive: Boolean,
        isInlineSearchTyping: Boolean,
        isVoiceListening: Boolean,
        hasActiveTypingInField: Boolean,
        hasPendingUndo: Boolean,
        hasSuggestionChipsToShow: Boolean,
        hasScreenshotCandidate: Boolean,
        hasClipboardCandidate: Boolean
    ): SmartToolbarContentMode {
        if (isLauncherOpen) {
            return SmartToolbarContentMode.LAUNCHER
        }
        if (isOverlayActive || isInlineSearchTyping || isVoiceListening) {
            return SmartToolbarContentMode.IDLE_EMPTY
        }
        val showTyping = hasPendingUndo || (hasActiveTypingInField && hasSuggestionChipsToShow)
        if (showTyping) {
            return SmartToolbarContentMode.TYPING_SUGGESTIONS
        }
        if (hasScreenshotCandidate) {
            return SmartToolbarContentMode.SCREENSHOT_PREVIEW
        }
        if (hasClipboardCandidate) {
            return SmartToolbarContentMode.CLIPBOARD_PREVIEW
        }
        return SmartToolbarContentMode.IDLE_EMPTY
    }
}
