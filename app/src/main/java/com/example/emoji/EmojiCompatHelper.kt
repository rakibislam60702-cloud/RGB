package com.example.emoji

import android.content.Context
import android.graphics.Paint
import androidx.core.graphics.PaintCompat
import androidx.emoji2.text.DefaultEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Configures Android EmojiCompat using the system/downloadable Noto Color Emoji Compat provider
 * and validates glyph support cleanly so unsupported sequences never display missing-glyph boxes.
 */
object EmojiCompatHelper {
    private val initAttempted = AtomicBoolean(false)

    fun ensureInitialized(context: Context) {
        if (EmojiCompat.isConfigured()) return
        if (!initAttempted.compareAndSet(false, true)) return
        runCatching {
            val appContext = context.applicationContext ?: context
            val config = DefaultEmojiCompatConfig.create(appContext)
            if (config != null) {
                config.setReplaceAll(true)
                EmojiCompat.init(config)
            }
        }
    }

    fun isEmojiSupported(emoji: String, paint: Paint?): Boolean {
        if (emoji.isBlank()) return false
        val compatReady = runCatching {
            EmojiCompat.isConfigured() && EmojiCompat.get().loadState == EmojiCompat.LOAD_STATE_SUCCEEDED
        }.getOrDefault(false)

        if (compatReady) {
            val match = runCatching {
                EmojiCompat.get().getEmojiMatch(emoji, Int.MAX_VALUE)
            }.getOrDefault(EmojiCompat.EMOJI_FALLBACK)
            if (match == EmojiCompat.EMOJI_SUPPORTED) {
                return true
            }
        }

        if (paint == null) return true

        val directGlyph = runCatching { PaintCompat.hasGlyph(paint, emoji) }.getOrDefault(false)
        if (directGlyph) return true

        // Some OEM fonts omit FE0F variation selector in cmap while supporting the base glyph
        if (emoji.contains("\uFE0F")) {
            val stripped = emoji.replace("\uFE0F", "")
            if (stripped.isNotEmpty() && runCatching { PaintCompat.hasGlyph(paint, stripped) }.getOrDefault(false)) {
                return true
            }
        }
        return false
    }

    fun formatForTextView(emoji: String): CharSequence {
        val compatReady = runCatching {
            EmojiCompat.isConfigured() && EmojiCompat.get().loadState == EmojiCompat.LOAD_STATE_SUCCEEDED
        }.getOrDefault(false)
        if (!compatReady) return emoji
        return runCatching { EmojiCompat.get().process(emoji) ?: emoji }.getOrDefault(emoji)
    }
}
