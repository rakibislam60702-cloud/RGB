package com.example.model

import androidx.compose.runtime.Immutable

/**
 * 7 curated VIP Special Effect families — exactly 10 unique effects per category (70 total).
 */
enum class SpecialEffectCategory(
    val id: String,
    val displayName: String,
    val shortName: String,
    val accentHex: Long
) {
    FIRE_FLAME("fire_flame", "Fire & Flame", "Fire", 0xFFFF5722),
    LIGHTNING_THUNDER("lightning_thunder", "Lightning & Thunder", "Lightning", 0xFF00E5FF),
    AURORA_COSMIC("aurora_cosmic", "Aurora & Cosmic", "Aurora", 0xFF8B5CF6),
    LIQUID_GLASS("liquid_glass", "Liquid Glass", "Glass", 0xFF7DD3FC),
    ENERGY_PLASMA("energy_plasma", "Energy & Plasma", "Plasma", 0xFFFF2A85),
    NATURE_ELEMENTS("nature_elements", "Nature & Elements", "Nature", 0xFF34D399),
    GAMING_CYBER("gaming_cyber", "Gaming & Cyber", "Cyber", 0xFF00F5D4)
}

/**
 * 35 genuinely distinct animation behaviors (5 per category, parameterized into 2 unique variants each = 70).
 */
enum class SpecialEffectBehavior {
    // 1. Fire & Flame
    FLAME_PLUME,
    EMBER_FOUNTAIN,
    MAGMA_RING,
    DRAGON_BREATH,
    SOLAR_CORONA,

    // 2. Lightning & Thunder
    LIGHTNING_BOLT,
    CROSS_ARC,
    TESLA_RING,
    STORM_FLASH,
    CHAIN_SPARK,

    // 3. Aurora & Cosmic
    AURORA_RIBBON,
    NEBULA_SWIRL,
    METEOR_STREAK,
    GRAVITY_WELL,
    STARBURST_NOVA,

    // 4. Liquid Glass
    GLASS_REFRACTION,
    MERCURY_RIPPLE,
    CAUSTIC_PRISM,
    JELLY_WAVE,
    WATER_SPLASH,

    // 5. Energy & Plasma
    PLASMA_VORTEX,
    HEX_SHIELD,
    BEAM_SWEEP,
    ORBIT_ATOM,
    SHOCK_PULSE,

    // 6. Nature & Elements
    PETAL_DRIFT,
    FROST_SHATTER,
    WAVE_CREST,
    RAINDROP_RING,
    LEAF_SWIRL,

    // 7. Gaming & Cyber
    MATRIX_BURST,
    PIXEL_EXPLOSION,
    GLITCH_SLICE,
    RADAR_SWEEP,
    CROSSHAIR_LOCK
}

enum class KeyDeformMode {
    NONE,
    GLASS_DIP,
    JELLY_FLEX,
    SOFT_SPRING,
    IMPACT_PUNCH
}

@Immutable
data class SpecialEffectSpec(
    val effectId: String,
    val category: SpecialEffectCategory,
    val behavior: SpecialEffectBehavior,
    val tertiaryHex: Long,
    val speedScale: Float,
    val spreadRadiusFactor: Float,
    val particleCount: Int,
    val ringCount: Int,
    val deformMode: KeyDeformMode,
    val durationMs: Long,
    val matchingPresetId: String,
    val matchingBackgroundLabel: String,
    val variantSeed: Int
)

/**
 * Authoritative catalog mapping all 70 VIP Special Effects to distinct physics,
 * colors, keyboard-wide spread parameters, keycap deformation modes, and matching backdrops.
 */
object SpecialEffectsCatalog {

    private const val BG_DRAGON = "cyber_dragon_fire"
    private const val BG_SUNSET = "sunset_glow"
    private const val BG_TIGER = "golden_royal_tiger"
    private const val BG_THUNDER = "thunder_storm"
    private const val BG_ROYAL_BLUE = "royal_blue"
    private const val BG_AURORA = "aurora_lights"
    private const val BG_GALAXY = "galaxy_nebula"
    private const val BG_MIDNIGHT = "midnight_mountains"
    private const val BG_FIREFLY = "firefly_night"
    private const val BG_GLACIER = "hd_glacier_mint"
    private const val BG_ABSTRACT = "abstract_rgb"
    private const val BG_ROSE_MARBLE = "rose_gold_marble"
    private const val BG_LOVE = "love_heart_glow"
    private const val BG_VICE = "vice_neon_drive"
    private const val BG_SAKURA = "sakura_night"
    private const val BG_EMERALD = "emerald_matrix"
    private const val BG_PALMS = "vice_sunset_palms"
    private const val BG_CYBER = "neon_cyber"
    private const val BG_PRO_DECK = "pro_deck"

    val specs: List<SpecialEffectSpec> = listOf(
        // ==================== 1. FIRE & FLAME (10) ====================
        SpecialEffectSpec("vip_se_inferno_plume", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.FLAME_PLUME, 0xFFFFEA00, 1.05f, 0.56f, 14, 2, KeyDeformMode.IMPACT_PUNCH, 780L, BG_DRAGON, "Cyber Dragon Fire", 11),
        SpecialEffectSpec("vip_se_crimson_blaze", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.FLAME_PLUME, 0xFFFF6D00, 1.25f, 0.68f, 18, 3, KeyDeformMode.SOFT_SPRING, 860L, BG_DRAGON, "Cyber Dragon Fire", 23),
        SpecialEffectSpec("vip_se_ember_fountain", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.EMBER_FOUNTAIN, 0xFFFFD166, 0.95f, 0.62f, 20, 1, KeyDeformMode.SOFT_SPRING, 880L, BG_SUNSET, "Sunset Glow", 31),
        SpecialEffectSpec("vip_se_phoenix_sparks", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.EMBER_FOUNTAIN, 0xFFFF4D6D, 1.18f, 0.75f, 24, 2, KeyDeformMode.JELLY_FLEX, 920L, BG_TIGER, "Golden Royal Tiger", 47),
        SpecialEffectSpec("vip_se_magma_ring", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.MAGMA_RING, 0xFFFF9100, 0.92f, 0.72f, 12, 3, KeyDeformMode.IMPACT_PUNCH, 820L, BG_DRAGON, "Cyber Dragon Fire", 59),
        SpecialEffectSpec("vip_se_obsidian_lava", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.MAGMA_RING, 0xFFFF1744, 1.12f, 0.84f, 16, 4, KeyDeformMode.GLASS_DIP, 900L, BG_SUNSET, "Sunset Glow", 67),
        SpecialEffectSpec("vip_se_dragon_breath", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.DRAGON_BREATH, 0xFFFFD54F, 1.32f, 0.88f, 22, 2, KeyDeformMode.IMPACT_PUNCH, 840L, BG_DRAGON, "Cyber Dragon Fire", 73),
        SpecialEffectSpec("vip_se_hellfire_wave", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.DRAGON_BREATH, 0xFFFF6E40, 1.08f, 0.95f, 18, 3, KeyDeformMode.JELLY_FLEX, 920L, BG_TIGER, "Golden Royal Tiger", 89),
        SpecialEffectSpec("vip_se_solar_corona", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.SOLAR_CORONA, 0xFFFFFFFF, 0.90f, 0.78f, 16, 3, KeyDeformMode.GLASS_DIP, 900L, BG_TIGER, "Golden Royal Tiger", 97),
        SpecialEffectSpec("vip_se_amber_flare", SpecialEffectCategory.FIRE_FLAME, SpecialEffectBehavior.SOLAR_CORONA, 0xFFFFC107, 1.22f, 0.65f, 20, 4, KeyDeformMode.SOFT_SPRING, 780L, BG_SUNSET, "Sunset Glow", 103),

        // ==================== 2. LIGHTNING & THUNDER (10) ====================
        SpecialEffectSpec("vip_se_zeus_bolt", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.LIGHTNING_BOLT, 0xFFFFFFFF, 1.38f, 0.86f, 14, 2, KeyDeformMode.IMPACT_PUNCH, 680L, BG_THUNDER, "Thunder Storm", 109),
        SpecialEffectSpec("vip_se_azure_strike", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.LIGHTNING_BOLT, 0xFF80D8FF, 1.15f, 0.76f, 18, 2, KeyDeformMode.GLASS_DIP, 760L, BG_ROYAL_BLUE, "Royal Blue", 127),
        SpecialEffectSpec("vip_se_cross_arc", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.CROSS_ARC, 0xFFE0F7FA, 1.30f, 1.0f, 12, 2, KeyDeformMode.IMPACT_PUNCH, 650L, BG_THUNDER, "Thunder Storm", 139),
        SpecialEffectSpec("vip_se_hyper_voltage", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.CROSS_ARC, 0xFFA78BFA, 1.45f, 1.0f, 16, 3, KeyDeformMode.JELLY_FLEX, 720L, BG_VICE, "Vice Neon Drive", 149),
        SpecialEffectSpec("vip_se_tesla_ring", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.TESLA_RING, 0xFFFFFFFF, 1.05f, 0.78f, 16, 3, KeyDeformMode.GLASS_DIP, 780L, BG_THUNDER, "Thunder Storm", 157),
        SpecialEffectSpec("vip_se_violet_coil", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.TESLA_RING, 0xFF38BDF8, 1.22f, 0.88f, 20, 4, KeyDeformMode.SOFT_SPRING, 840L, BG_GALAXY, "Galaxy Nebula", 167),
        SpecialEffectSpec("vip_se_storm_flash", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.STORM_FLASH, 0xFFE0F2FE, 1.35f, 1.0f, 18, 2, KeyDeformMode.IMPACT_PUNCH, 700L, BG_THUNDER, "Thunder Storm", 179),
        SpecialEffectSpec("vip_se_monsoon_surge", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.STORM_FLASH, 0xFF67E8F9, 1.02f, 0.92f, 22, 3, KeyDeformMode.GLASS_DIP, 820L, BG_MIDNIGHT, "Midnight Mountains", 191),
        SpecialEffectSpec("vip_se_chain_spark", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.CHAIN_SPARK, 0xFFFFF59D, 1.28f, 0.82f, 20, 1, KeyDeformMode.SOFT_SPRING, 740L, BG_THUNDER, "Thunder Storm", 199),
        SpecialEffectSpec("vip_se_gold_thunder", SpecialEffectCategory.LIGHTNING_THUNDER, SpecialEffectBehavior.CHAIN_SPARK, 0xFFFFFFFF, 1.12f, 0.94f, 24, 2, KeyDeformMode.IMPACT_PUNCH, 800L, BG_TIGER, "Golden Royal Tiger", 211),

        // ==================== 3. AURORA & COSMIC (10) ====================
        SpecialEffectSpec("vip_se_aurora_ribbon", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.AURORA_RIBBON, 0xFF34D399, 0.86f, 0.96f, 14, 2, KeyDeformMode.GLASS_DIP, 960L, BG_AURORA, "Aurora Lights", 223),
        SpecialEffectSpec("vip_se_borealis_silk", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.AURORA_RIBBON, 0xFFF472B6, 1.04f, 1.0f, 18, 3, KeyDeformMode.JELLY_FLEX, 1020L, BG_AURORA, "Aurora Lights", 233),
        SpecialEffectSpec("vip_se_nebula_swirl", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.NEBULA_SWIRL, 0xFF38BDF8, 0.92f, 0.80f, 20, 3, KeyDeformMode.SOFT_SPRING, 980L, BG_GALAXY, "Galaxy Nebula", 241),
        SpecialEffectSpec("vip_se_cosmic_spiral", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.NEBULA_SWIRL, 0xFFFDE047, 1.14f, 0.90f, 24, 4, KeyDeformMode.GLASS_DIP, 920L, BG_GALAXY, "Galaxy Nebula", 251),
        SpecialEffectSpec("vip_se_meteor_streak", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.METEOR_STREAK, 0xFFFFFFFF, 1.32f, 0.95f, 18, 1, KeyDeformMode.IMPACT_PUNCH, 780L, BG_MIDNIGHT, "Midnight Mountains", 263),
        SpecialEffectSpec("vip_se_comet_shower", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.METEOR_STREAK, 0xFF67E8F9, 1.10f, 1.0f, 24, 2, KeyDeformMode.SOFT_SPRING, 880L, BG_GALAXY, "Galaxy Nebula", 271),
        SpecialEffectSpec("vip_se_gravity_well", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.GRAVITY_WELL, 0xFFE879F9, 0.95f, 0.78f, 16, 4, KeyDeformMode.GLASS_DIP, 920L, BG_GALAXY, "Galaxy Nebula", 281),
        SpecialEffectSpec("vip_se_event_horizon", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.GRAVITY_WELL, 0xFF38BDF8, 1.18f, 0.88f, 20, 5, KeyDeformMode.IMPACT_PUNCH, 860L, BG_MIDNIGHT, "Midnight Mountains", 293),
        SpecialEffectSpec("vip_se_starburst_nova", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.STARBURST_NOVA, 0xFFFFFFFF, 1.08f, 0.85f, 22, 3, KeyDeformMode.JELLY_FLEX, 880L, BG_FIREFLY, "Firefly Night", 307),
        SpecialEffectSpec("vip_se_supernova_halo", SpecialEffectCategory.AURORA_COSMIC, SpecialEffectBehavior.STARBURST_NOVA, 0xFFF472B6, 1.24f, 0.96f, 26, 4, KeyDeformMode.IMPACT_PUNCH, 920L, BG_AURORA, "Aurora Lights", 317),

        // ==================== 4. LIQUID GLASS (10) ====================
        SpecialEffectSpec("vip_se_crystal_refract", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.GLASS_REFRACTION, 0xFFFFFFFF, 0.96f, 0.68f, 12, 2, KeyDeformMode.GLASS_DIP, 820L, BG_GLACIER, "Glacier Mint", 331),
        SpecialEffectSpec("vip_se_diamond_lens", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.GLASS_REFRACTION, 0xFFC4B5FD, 1.12f, 0.78f, 16, 3, KeyDeformMode.GLASS_DIP, 880L, BG_ABSTRACT, "Abstract RGB", 347),
        SpecialEffectSpec("vip_se_mercury_ripple", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.MERCURY_RIPPLE, 0xFFF1F5F9, 0.90f, 0.74f, 10, 4, KeyDeformMode.JELLY_FLEX, 900L, BG_PRO_DECK, "Pro Deck", 353),
        SpecialEffectSpec("vip_se_chrome_liquid", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.MERCURY_RIPPLE, 0xFF38BDF8, 1.15f, 0.86f, 14, 5, KeyDeformMode.GLASS_DIP, 840L, BG_ROYAL_BLUE, "Royal Blue", 367),
        SpecialEffectSpec("vip_se_caustic_prism", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.CAUSTIC_PRISM, 0xFFF472B6, 1.02f, 0.80f, 14, 2, KeyDeformMode.GLASS_DIP, 900L, BG_ABSTRACT, "Abstract RGB", 379),
        SpecialEffectSpec("vip_se_opal_sheen", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.CAUSTIC_PRISM, 0xFF67E8F9, 0.88f, 0.92f, 18, 3, KeyDeformMode.SOFT_SPRING, 960L, BG_ROSE_MARBLE, "Rose Gold Marble", 389),
        SpecialEffectSpec("vip_se_jelly_wave", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.JELLY_WAVE, 0xFF38BDF8, 1.05f, 0.72f, 12, 3, KeyDeformMode.JELLY_FLEX, 860L, BG_ABSTRACT, "Abstract RGB", 401),
        SpecialEffectSpec("vip_se_velvet_gel", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.JELLY_WAVE, 0xFFFDE047, 0.92f, 0.82f, 16, 4, KeyDeformMode.JELLY_FLEX, 940L, BG_LOVE, "Love Heart Glow", 409),
        SpecialEffectSpec("vip_se_aqua_splash", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.WATER_SPLASH, 0xFFFFFFFF, 1.18f, 0.76f, 18, 3, KeyDeformMode.SOFT_SPRING, 840L, BG_GLACIER, "Glacier Mint", 421),
        SpecialEffectSpec("vip_se_frost_droplet", SpecialEffectCategory.LIQUID_GLASS, SpecialEffectBehavior.WATER_SPLASH, 0xFF93C5FD, 0.98f, 0.88f, 22, 4, KeyDeformMode.GLASS_DIP, 900L, BG_GLACIER, "Glacier Mint", 433),

        // ==================== 5. ENERGY & PLASMA (10) ====================
        SpecialEffectSpec("vip_se_plasma_vortex", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.PLASMA_VORTEX, 0xFF00E5FF, 1.10f, 0.82f, 20, 3, KeyDeformMode.JELLY_FLEX, 880L, BG_VICE, "Vice Neon Drive", 443),
        SpecialEffectSpec("vip_se_magenta_core", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.PLASMA_VORTEX, 0xFFFDE047, 1.28f, 0.92f, 24, 4, KeyDeformMode.IMPACT_PUNCH, 820L, BG_VICE, "Vice Neon Drive", 457),
        SpecialEffectSpec("vip_se_hex_shield", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.HEX_SHIELD, 0xFFE0F7FA, 1.02f, 0.78f, 14, 3, KeyDeformMode.GLASS_DIP, 820L, BG_ROYAL_BLUE, "Royal Blue", 463),
        SpecialEffectSpec("vip_se_aegis_pulse", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.HEX_SHIELD, 0xFFF472B6, 1.20f, 0.90f, 18, 4, KeyDeformMode.IMPACT_PUNCH, 860L, BG_CYBER, "Neon Cyber", 479),
        SpecialEffectSpec("vip_se_beam_sweep", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.BEAM_SWEEP, 0xFFFFFFFF, 1.32f, 1.0f, 14, 2, KeyDeformMode.IMPACT_PUNCH, 720L, BG_VICE, "Vice Neon Drive", 487),
        SpecialEffectSpec("vip_se_prism_laser", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.BEAM_SWEEP, 0xFF00F5D4, 1.14f, 1.0f, 18, 3, KeyDeformMode.GLASS_DIP, 780L, BG_ABSTRACT, "Abstract RGB", 499),
        SpecialEffectSpec("vip_se_orbit_atom", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.ORBIT_ATOM, 0xFFC084FC, 1.06f, 0.74f, 16, 3, KeyDeformMode.SOFT_SPRING, 920L, BG_GALAXY, "Galaxy Nebula", 509),
        SpecialEffectSpec("vip_se_quantum_ring", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.ORBIT_ATOM, 0xFFFACC15, 1.26f, 0.86f, 20, 4, KeyDeformMode.JELLY_FLEX, 860L, BG_CYBER, "Neon Cyber", 521),
        SpecialEffectSpec("vip_se_shock_pulse", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.SHOCK_PULSE, 0xFFFFFFFF, 1.18f, 0.90f, 16, 4, KeyDeformMode.IMPACT_PUNCH, 760L, BG_ABSTRACT, "Abstract RGB", 541),
        SpecialEffectSpec("vip_se_kinetic_blast", SpecialEffectCategory.ENERGY_PLASMA, SpecialEffectBehavior.SHOCK_PULSE, 0xFFFB7185, 1.38f, 1.0f, 22, 5, KeyDeformMode.IMPACT_PUNCH, 800L, BG_VICE, "Vice Neon Drive", 557),

        // ==================== 6. NATURE & ELEMENTS (10) ====================
        SpecialEffectSpec("vip_se_sakura_drift", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.PETAL_DRIFT, 0xFFFFF1F2, 0.84f, 0.88f, 16, 2, KeyDeformMode.SOFT_SPRING, 1020L, BG_SAKURA, "Sakura Night", 569),
        SpecialEffectSpec("vip_se_blossom_breeze", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.PETAL_DRIFT, 0xFFFDE68A, 1.00f, 0.98f, 22, 2, KeyDeformMode.JELLY_FLEX, 1060L, BG_ROSE_MARBLE, "Rose Gold Marble", 577),
        SpecialEffectSpec("vip_se_frost_shatter", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.FROST_SHATTER, 0xFFFFFFFF, 1.14f, 0.78f, 18, 2, KeyDeformMode.IMPACT_PUNCH, 840L, BG_GLACIER, "Glacier Mint", 587),
        SpecialEffectSpec("vip_se_glacier_bloom", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.FROST_SHATTER, 0xFF38BDF8, 0.92f, 0.88f, 22, 3, KeyDeformMode.GLASS_DIP, 920L, BG_GLACIER, "Glacier Mint", 599),
        SpecialEffectSpec("vip_se_ocean_crest", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.WAVE_CREST, 0xFFE0F2FE, 0.90f, 0.95f, 16, 3, KeyDeformMode.JELLY_FLEX, 960L, BG_PALMS, "Vice Sunset Palms", 607),
        SpecialEffectSpec("vip_se_coral_tide", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.WAVE_CREST, 0xFF34D399, 1.10f, 1.0f, 20, 4, KeyDeformMode.SOFT_SPRING, 920L, BG_AURORA, "Aurora Lights", 619),
        SpecialEffectSpec("vip_se_raindrop_ring", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.RAINDROP_RING, 0xFFE0F2FE, 0.88f, 0.76f, 12, 4, KeyDeformMode.GLASS_DIP, 960L, BG_MIDNIGHT, "Midnight Mountains", 631),
        SpecialEffectSpec("vip_se_mist_pond", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.RAINDROP_RING, 0xFFA7F3D0, 1.04f, 0.90f, 16, 5, KeyDeformMode.SOFT_SPRING, 1020L, BG_FIREFLY, "Firefly Night", 641),
        SpecialEffectSpec("vip_se_emerald_leaf", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.LEAF_SWIRL, 0xFFFEF08A, 0.92f, 0.86f, 16, 2, KeyDeformMode.JELLY_FLEX, 980L, BG_EMERALD, "Emerald Matrix", 653),
        SpecialEffectSpec("vip_se_jade_wind", SpecialEffectCategory.NATURE_ELEMENTS, SpecialEffectBehavior.LEAF_SWIRL, 0xFF67E8F9, 1.12f, 0.96f, 22, 3, KeyDeformMode.SOFT_SPRING, 940L, BG_FIREFLY, "Firefly Night", 661),

        // ==================== 7. GAMING & CYBER (10) ====================
        SpecialEffectSpec("vip_se_matrix_burst", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.MATRIX_BURST, 0xFFD9F99D, 1.24f, 0.88f, 20, 2, KeyDeformMode.IMPACT_PUNCH, 780L, BG_EMERALD, "Emerald Matrix", 673),
        SpecialEffectSpec("vip_se_code_cascade", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.MATRIX_BURST, 0xFF00E5FF, 1.08f, 0.98f, 26, 2, KeyDeformMode.GLASS_DIP, 860L, BG_EMERALD, "Emerald Matrix", 683),
        SpecialEffectSpec("vip_se_pixel_explosion", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.PIXEL_EXPLOSION, 0xFFFF2A85, 1.22f, 0.82f, 20, 1, KeyDeformMode.IMPACT_PUNCH, 740L, BG_CYBER, "Neon Cyber", 691),
        SpecialEffectSpec("vip_se_arcade_voxel", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.PIXEL_EXPLOSION, 0xFF38BDF8, 1.38f, 0.94f, 26, 2, KeyDeformMode.JELLY_FLEX, 800L, BG_PRO_DECK, "Pro Deck", 701),
        SpecialEffectSpec("vip_se_glitch_slice", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.GLITCH_SLICE, 0xFFFF006E, 1.35f, 0.96f, 16, 2, KeyDeformMode.IMPACT_PUNCH, 680L, BG_CYBER, "Neon Cyber", 719),
        SpecialEffectSpec("vip_se_chrono_error", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.GLITCH_SLICE, 0xFFFACC15, 1.18f, 1.0f, 20, 3, KeyDeformMode.SOFT_SPRING, 760L, BG_VICE, "Vice Neon Drive", 727),
        SpecialEffectSpec("vip_se_radar_sweep", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.RADAR_SWEEP, 0xFFA7F3D0, 1.02f, 0.90f, 12, 3, KeyDeformMode.GLASS_DIP, 900L, BG_EMERALD, "Emerald Matrix", 739),
        SpecialEffectSpec("vip_se_sonar_grid", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.RADAR_SWEEP, 0xFF67E8F9, 1.22f, 1.0f, 16, 4, KeyDeformMode.SOFT_SPRING, 860L, BG_PRO_DECK, "Pro Deck", 751),
        SpecialEffectSpec("vip_se_crosshair_lock", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.CROSSHAIR_LOCK, 0xFFFFFFFF, 1.28f, 0.88f, 14, 3, KeyDeformMode.IMPACT_PUNCH, 720L, BG_PRO_DECK, "Pro Deck", 761),
        SpecialEffectSpec("vip_se_cyber_target", SpecialEffectCategory.GAMING_CYBER, SpecialEffectBehavior.CROSSHAIR_LOCK, 0xFF00E5FF, 1.12f, 0.98f, 18, 4, KeyDeformMode.GLASS_DIP, 800L, BG_CYBER, "Neon Cyber", 773)
    )

    val specsById: Map<String, SpecialEffectSpec> = specs.associateBy { it.effectId }

    fun specFor(effect: TouchTypingEffect): SpecialEffectSpec {
        return specsById[effect.id] ?: specs.first()
    }

    fun effectsForCategory(category: SpecialEffectCategory): List<TouchTypingEffect> {
        return TouchTypingEffect.specialEffects.filter { fx ->
            specsById[fx.id]?.category == category
        }
    }

    fun categoryOf(effect: TouchTypingEffect): SpecialEffectCategory {
        return specFor(effect).category
    }
}
