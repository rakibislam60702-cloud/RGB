package com.example.data

import android.content.Context
import kotlin.math.abs

// UNIQUE 208 TOUCH RESPONSE EFFECTS (NO DUPLICATES) + EXISTING REWARDED AD SYSTEM
object UniqueTouchEffectsCatalog {

    const val REWARDED_AD_UNIT_ID = "ca-app-pub-4131072313382717/8308987310"
    const val FALLBACK_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TARGET_EFFECT_COUNT = 208
    const val UNLOCK_DAYS = 15

    enum class EffectFamily(val label: String) {
        PARTICLE("Particle"),
        RIPPLE("Ripple"),
        LIGHTNING("Lightning"),
        GEOMETRY("Geometry"),
        PLASMA("Plasma"),
        EQUALIZER("Equalizer"),
        LIQUID("Liquid"),
        PRISM("Prism")
    }

    enum class MotionPattern {
        EXPAND_RING,
        BURST_RADIAL,
        ARC_SWEEP,
        ORBIT_SPIRAL,
        SHATTER_GRID,
        PULSE_WAVE,
        DRIFT_TRAIL,
        SCAN_BEAM
    }

    data class TouchEffectItem(
        val id: Int,
        val uniqueKey: String,
        val title: String,
        val family: EffectFamily,
        val pattern: MotionPattern,
        val primaryColorHex: Long,
        val secondaryColorHex: Long,
        val glowIntensity: Float,
        val particleCount: Int,
        val durationMs: Int,
        val adCost: Int = 1,
        val validityDays: Int = UNLOCK_DAYS
    )

    private val families = EffectFamily.entries
    private val patterns = MotionPattern.entries

    private val palettePairs: List<Pair<Long, Long>> = listOf(
        0xFF00F5D4L to 0xFF00BBF9L,
        0xFFFF006EL to 0xFFFFBE0BL,
        0xFF8338ECL to 0xFF3A86FFL,
        0xFFFF5400L to 0xFFFFBD00L,
        0xFF06D6A0L to 0xFF118AB2L,
        0xFFEF476FL to 0xFFFFD166L,
        0xFF7209B7L to 0xFFF72585L,
        0xFF4CC9F0L to 0xFF4361EEL,
        0xFF80ED99L to 0xFF38A3A5L,
        0xFFFF9F1CL to 0xFFE71D36L,
        0xFF9B5DE5L to 0xFFF15BB5L,
        0xFF00BBF9L to 0xFF9B5DE5L,
        0xFF2EC4B6L to 0xFFE71D36L,
        0xFFFFBE0BL to 0xFFFB5607L,
        0xFF3A0CA3L to 0xFF4CC9F0L,
        0xFF52B788L to 0xFFB7E4C7L,
        0xFFFF758FL to 0xFFFFB3C1L,
        0xFF00B4D8L to 0xFF90E0EFL,
        0xFFC77DFFL to 0xFF7B2CBFL,
        0xFFF9C74FL to 0xFFF9844AL,
        0xFF43AA8BL to 0xFF90BE6DL,
        0xFFF94144L to 0xFFF3722CL,
        0xFF577590L to 0xFF43AA8BL,
        0xFFFF007FL to 0xFF7A00FFL,
        0xFF00FFA3L to 0xFF0066FFL,
        0xFFFFD60AL to 0xFFFF0055L
    )

    private val adjectives = listOf(
        "Neon", "Nova", "Quantum", "Velvet", "Hyper", "Solar", "Cyber", "Crystal",
        "Sonic", "Astral", "Prism", "Ember", "Frost", "Turbo", "Luminous", "Vortex",
        "Pulse", "Mirage", "Zenith", "Echo", "Flux", "Aurora", "Titan", "Aero",
        "Cobalt", "Onyx"
    )

    // Generates exact 208 unique, deduplicated touch effects
    fun buildUnique208Effects(existingCustomItems: List<TouchEffectItem> = emptyList()): List<TouchEffectItem> {
        val seenKeys = HashSet<String>(TARGET_EFFECT_COUNT * 2)
        val result = ArrayList<TouchEffectItem>(TARGET_EFFECT_COUNT)

        // First deduplicate any incoming items by signature
        for (item in existingCustomItems) {
            val sig = buildSignature(item.family, item.pattern, item.primaryColorHex, item.secondaryColorHex, item.particleCount)
            if (seenKeys.add(sig) && result.size < TARGET_EFFECT_COUNT) {
                result.add(item.copy(id = result.size + 1, uniqueKey = sig))
            }
        }

        var cursor = 0
        var guard = 0
        val maxGuard = 5000

        while (result.size < TARGET_EFFECT_COUNT && guard < maxGuard) {
            guard++
            val family = families[result.size % families.size]
            val pattern = patterns[(cursor + result.size / families.size) % patterns.size]
            val paletteIdx = (cursor * 7 + result.size) % palettePairs.size
            val (primary, secondary) = palettePairs[paletteIdx]

            val particles = 10 + ((result.size * 3 + cursor * 5) % 46)
            val duration = 260 + ((result.size * 19 + cursor * 13) % 520)
            val glow = 0.55f + ((result.size % 9) * 0.05f)

            val sig = buildSignature(family, pattern, primary, secondary, particles)
            if (seenKeys.add(sig)) {
                val adj = adjectives[result.size % adjectives.size]
                val variantNo = (result.size / families.size) + 1
                result.add(
                    TouchEffectItem(
                        id = result.size + 1,
                        uniqueKey = sig,
                        title = "$adj ${family.label} #$variantNo",
                        family = family,
                        pattern = pattern,
                        primaryColorHex = primary,
                        secondaryColorHex = secondary,
                        glowIntensity = glow.coerceIn(0.55f, 1.0f),
                        particleCount = particles,
                        durationMs = duration,
                        adCost = 1,
                        validityDays = UNLOCK_DAYS
                    )
                )
            } else {
                cursor++
            }
        }

        return result
    }

    // Remove duplicates from any list passed by UI/storage
    fun deduplicateEffects(items: List<TouchEffectItem>): List<TouchEffectItem> {
        return buildUnique208Effects(items)
    }

    fun getEffectById(id: Int): TouchEffectItem {
        val list = buildUnique208Effects()
        val safeIdx = abs(id - 1) % list.size
        return list[safeIdx]
    }

    fun saveEffectUnlockAfterAd(context: Context, effectId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val expiryMillis = nowMillis + UNLOCK_DAYS * 24L * 60L * 60L * 1000L
        context.applicationContext
            .getSharedPreferences("ai_keyboard_touch_effects_v1", Context.MODE_PRIVATE)
            .edit()
            .putLong("effect_expiry_$effectId", expiryMillis)
            .apply()
    }

    fun isEffectUnlocked(context: Context, effectId: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val expiry = context.applicationContext
            .getSharedPreferences("ai_keyboard_touch_effects_v1", Context.MODE_PRIVATE)
            .getLong("effect_expiry_$effectId", 0L)
        return expiry > nowMillis
    }

    private fun buildSignature(
        family: EffectFamily,
        pattern: MotionPattern,
        primary: Long,
        secondary: Long,
        particles: Int
    ): String {
        val bucket = particles / 6
        return "${family.name}|${pattern.name}|${primary.toULong().toString(16)}|${secondary.toULong().toString(16)}|$bucket"
    }
}
