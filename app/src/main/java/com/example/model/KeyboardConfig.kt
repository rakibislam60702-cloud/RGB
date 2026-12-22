package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class TouchEffectCategory(val id: String, val label: String) {
    ALL("all", "✨ All (208)"),
    SPECIAL_EFFECTS("special", "🌟 Special Effects"),
    AI_NEURAL("ai", "🧠 AI & Neural"),
    QUANTUM_SPACE("quantum", "🌌 Quantum & Space"),
    CYBER_LASER("cyber", "⚡ Cyber & Laser"),
    PLASMA_ELEMENTAL("plasma", "🔥 Plasma & Cryo"),
    PRISM_CHRONO("prism", "💎 Prism & Chrono")
}

enum class TouchEffectVisualStyle {
    NONE,
    NEURAL_SYNAPSE,
    RADIAL_SHOCKWAVE,
    ELECTRIC_CROSS,
    PRISM_SHATTER,
    RISING_EMBER,
    GRAVITY_IMPLOSION,
    CHRONO_ORBIT,
    COMET_STREAK,
    FROST_CRYSTAL,
    GLITCH_PULSE,
    AURORA_RIPPLE,
    LIQUID_GLASS_PRESS,
    JELLY_FLEX,
    ELECTRIC_TRACE,
    INK_BLOOM,
    HOLO_PRISM,
    MAGNETIC_ORBIT,
    EMBER_GLOW,
    SOFT_SPRING,
    PIXEL_BURST
}

/**
 * 208 AI & Physics Touch-Reactive Typing Effects + 70 VIP Special Effects + NONE (Off/Clean).
 * Layer cleanly on top of any active Background Theme, Banner, or Ambient RGB Animation.
 */
enum class TouchTypingEffect(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val badge: String,
    val description: String,
    val category: TouchEffectCategory = TouchEffectCategory.AI_NEURAL,
    val visualStyle: TouchEffectVisualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
    val primaryHex: Long = 0xFF00F0FF,
    val secondaryHex: Long = 0xFFFF2A85,
    val isVipEffect: Boolean = true,
    val isSpecialEffect: Boolean = false
) {
    NONE(
        id = "touch_none",
        displayName = "অফ (Clean Keycaps)",
        shortLabel = "Off (Clean)",
        badge = "🖤 Off",
        description = "Clean keycaps with zero typing glow — keeps Banners & Package Themes crisp",
        category = TouchEffectCategory.ALL,
        visualStyle = TouchEffectVisualStyle.NONE,
        primaryHex = 0xFF000000,
        secondaryHex = 0xFF000000,
        isVipEffect = false
    ),

    // --- Preserved Core 7 Touch Effects (1..7) ---
    TOUCH_SPARK(
        id = "touch_spark",
        displayName = "✨ Touch Spark",
        shortLabel = "Touch Spark",
        badge = "✨ Spark",
        description = "Stealth matte keys at rest; pressed key rises in vivid neon glow",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF00F0FF,
        secondaryHex = 0xFFFF2A85
    ),
    TOUCH_ELECTRIC_CROSS(
        id = "touch_electric_cross",
        displayName = "⚡ Touch Electric Cross",
        shortLabel = "Electric Cross",
        badge = "⚡ Cross",
        description = "Pressing a key illuminates its horizontal row & vertical column in a neon laser cross",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFFFFFF
    ),
    TOUCH_SHOCKWAVE_RING(
        id = "touch_shockwave_ring",
        displayName = "💥 Touch Shockwave Ring",
        shortLabel = "Shockwave Ring",
        badge = "💥 Ring",
        description = "Tapping any key expands a glowing radial neon shockwave ring outward",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFFF2A85
    ),
    TOUCH_MAGMA_EMBER(
        id = "touch_magma_ember",
        displayName = "🔥 Touch Magma Ember",
        shortLabel = "Magma Ember",
        badge = "🔥 Ember",
        description = "Tapped keys ignite in molten gold-crimson glow and launch rising micro-sparks",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF3D00,
        secondaryHex = 0xFFFFD600
    ),
    TOUCH_FROST_FREEZE(
        id = "touch_frost_freeze",
        displayName = "❄️ Touch Frost Freeze",
        shortLabel = "Frost Freeze",
        badge = "❄️ Frost",
        description = "Tapping a key freezes it and immediate neighbors in icy cyan-white crystal light",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFE0FBFC,
        secondaryHex = 0xFF38BDF8
    ),
    TOUCH_COMET_TRAIL(
        id = "touch_comet_trail",
        displayName = "🌠 Touch Comet Trail",
        shortLabel = "Comet Trail",
        badge = "🌠 Comet",
        description = "Rapid typing draws a luminous neon comet tail connecting the last 4 pressed keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00F5D4
    ),
    TOUCH_DIAMOND_FLASH(
        id = "touch_diamond_flash",
        displayName = "💎 Touch Diamond Flash",
        shortLabel = "Diamond Flash",
        badge = "💎 Glint",
        description = "Every keypress triggers a crisp 4-point diamond star glint across beveled key edges",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFA855F7
    ),

    // --- 🧠 AI & NEURAL TOUCH RESPONSES (8..18) ---
    AI_NEURAL_PULSE(
        id = "ai_neural_pulse",
        displayName = "🧠 AI Neural Pulse",
        shortLabel = "AI Neural",
        badge = "🧠 Neural",
        description = "Synaptic cyan-violet neural signal fires from pressed key to neighboring nodes",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF7B2FFF
    ),
    PLASMA_SYNAPSE(
        id = "plasma_synapse",
        displayName = "⚡ Plasma Synapse",
        shortLabel = "Synapse",
        badge = "⚡ Synapse",
        description = "Bio-electric neon dendrites arc brightly between keycaps on every strike",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFF00E5FF
    ),
    SONIC_ECHO(
        id = "sonic_echo",
        displayName = "🔊 Sonic Echo",
        shortLabel = "Sonic Echo",
        badge = "🔊 Echo",
        description = "Acoustic neon soundwave rings reverberate outward across the keybed",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFF818CF8
    ),
    CORTEX_SURGE(
        id = "cortex_surge",
        displayName = "🧬 Cortex Surge",
        shortLabel = "Cortex Surge",
        badge = "🧬 Cortex",
        description = "Smart emerald-teal cortex wave cascades instantaneously across adjacent keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF00F59B,
        secondaryHex = 0xFF00D4FF
    ),
    SYNAPTIC_BLOOM(
        id = "synaptic_bloom",
        displayName = "🌺 Synaptic Bloom",
        shortLabel = "Synapse Bloom",
        badge = "🌺 Bloom",
        description = "Rose-gold neural petals expand radially from the pressed key center",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF4D6D,
        secondaryHex = 0xFFFFB703
    ),
    SENTIENT_GLINT(
        id = "sentient_glint",
        displayName = "🤖 Sentient Glint",
        shortLabel = "Sentient",
        badge = "🤖 AI",
        description = "Precision cyber-cyan glint sharpens the pressed key and diagonal corners",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFFFFFFFF
    ),
    MIND_LINK_BEAM(
        id = "mind_link_beam",
        displayName = "🔗 Mind Link Beam",
        shortLabel = "Mind Link",
        badge = "🔗 Link",
        description = "Connects consecutive typed letters with luminous holographic neural threads",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF818CF8,
        secondaryHex = 0xFF00F5D4
    ),
    MATRIX_CODE_BURST(
        id = "matrix_code_burst",
        displayName = "🟩 Matrix Code Burst",
        shortLabel = "Matrix Burst",
        badge = "🟩 Code",
        description = "Phosphor emerald digital glitch sparks flash across the tapped column",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF00FF66,
        secondaryHex = 0xFF70FFBA
    ),
    BIOMETRIC_SCAN(
        id = "biometric_scan",
        displayName = "👁️ Biometric Scan",
        shortLabel = "Bio Scan",
        badge = "👁️ Scan",
        description = "Crisp sapphire scanner reticle sweeps horizontally and vertically on tap",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF3B82F6,
        secondaryHex = 0xFF00F5D4
    ),
    AXIOM_FLASH(
        id = "axiom_flash",
        displayName = "⚛️ Axiom Flash",
        shortLabel = "Axiom",
        badge = "⚛️ Axiom",
        description = "Twin orbital electrons spin cleanly around every pressed keycap",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFF2E93
    ),
    DOPAMINE_DROP(
        id = "dopamine_drop",
        displayName = "💧 Dopamine Drop",
        shortLabel = "Dopamine",
        badge = "💧 Drop",
        description = "Liquid neon droplet ripples gently outward with soft ultraviolet shimmer",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFC084FC,
        secondaryHex = 0xFF00F5D4
    ),

    // --- 🌌 QUANTUM & SPACE TOUCH RESPONSES (19..29) ---
    QUANTUM_GRAVITY_RIPPLE(
        id = "quantum_gravity_ripple",
        displayName = "🌌 Quantum Gravity Ripple",
        shortLabel = "Gravity Ripple",
        badge = "🌌 Quantum",
        description = "Spacetime shockwave bends indigo-cyan light around the tapped keycap",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF7B2FFF,
        secondaryHex = 0xFF00E5FF
    ),
    AURA_SINGULARITY(
        id = "aura_singularity",
        displayName = "🕳️ Aura Singularity",
        shortLabel = "Singularity",
        badge = "🕳️ Void",
        description = "Gravitational ring pulls violet-amber glow inward onto the active key",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF9D4EDD,
        secondaryHex = 0xFFFFB703
    ),
    NEBULA_FLARE(
        id = "nebula_flare",
        displayName = "🌠 Nebula Flare",
        shortLabel = "Nebula Flare",
        badge = "🌠 Nebula",
        description = "Cosmic magenta-cyan stardust cloud erupts upward from every key press",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF38BDF8
    ),
    VOID_PULL(
        id = "void_pull",
        displayName = "🌑 Void Pull",
        shortLabel = "Void Pull",
        badge = "🌑 Pull",
        description = "Dark-violet accretion wave draws energy cleanly toward the key center",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF560BAD,
        secondaryHex = 0xFF00F5D4
    ),
    STARLIGHT_DRIFT(
        id = "starlight_drift",
        displayName = "✨ Starlight Drift",
        shortLabel = "Starlight",
        badge = "✨ Stars",
        description = "Silvery gold starlight motes float softly above pressed keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFACC15,
        secondaryHex = 0xFFE0F2FE
    ),
    NOVA_SPARK(
        id = "nova_spark",
        displayName = "💥 Nova Spark",
        shortLabel = "Nova Spark",
        badge = "💥 Nova",
        description = "Supernova white-orange burst fractures outward across surrounding keycaps",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFF9E00,
        secondaryHex = 0xFFFFFFFF
    ),
    GRAVITY_WELL(
        id = "gravity_well",
        displayName = "🌀 Gravity Well",
        shortLabel = "Gravity Well",
        badge = "🌀 Well",
        description = "Contracting orbital vortex snaps neon energy to the keycap perimeter",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF00B4D8,
        secondaryHex = 0xFF9D4EDD
    ),
    ECLIPSE_HALO(
        id = "eclipse_halo",
        displayName = "🌘 Eclipse Halo",
        shortLabel = "Eclipse",
        badge = "🌘 Eclipse",
        description = "Solar-corona amber rim glows fiercely around an obsidian key center",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFF8800,
        secondaryHex = 0xFFFFE600
    ),
    PULSAR_BEACON(
        id = "pulsar_beacon",
        displayName = "📡 Pulsar Beacon",
        shortLabel = "Pulsar",
        badge = "📡 Pulsar",
        description = "Rapid neutron-star cross beams flash cleanly along row and column axes",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE879F9
    ),
    ORBITAL_DUST(
        id = "orbital_dust",
        displayName = "🪐 Orbital Dust",
        shortLabel = "Orbital Dust",
        badge = "🪐 Orbit",
        description = "Saturn-ring luminous dust sweeps gracefully around typed keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFFACC15
    ),
    WORMHOLE_TRAIL(
        id = "wormhole_trail",
        displayName = "🕳️ Wormhole Trail",
        shortLabel = "Wormhole",
        badge = "🕳️ Warp",
        description = "Hyper-violet warp streak links rapid consecutive key taps in space",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFBC13FE,
        secondaryHex = 0xFF00F0FF
    ),

    // --- ⚡ CYBER & LASER TOUCH RESPONSES (30..38) ---
    PHOTON_LASER_ARC(
        id = "photon_laser_arc",
        displayName = "⚡ Photon Laser Arc",
        shortLabel = "Laser Arc",
        badge = "⚡ Laser",
        description = "High-energy crimson-cyan laser lines slice across row and column",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00F0FF
    ),
    CYBERNETIC_SHOCKWAVE(
        id = "cybernetic_shockwave",
        displayName = "🤖 Cybernetic Shockwave",
        shortLabel = "Cyber Shock",
        badge = "🤖 Wave",
        description = "Neon magenta-aqua cyber ring pulses outward across the keycap matrix",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF2E93,
        secondaryHex = 0xFF00E5FF
    ),
    MAGNET_FLUX(
        id = "magnet_flux",
        displayName = "🧲 Magnet Flux",
        shortLabel = "Magnet Flux",
        badge = "🧲 Flux",
        description = "Magnetic cobalt-cyan field snaps inward onto adjacent keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF2563EB,
        secondaryHex = 0xFF00F5D4
    ),
    CYBER_PULSE(
        id = "cyber_pulse",
        displayName = "💠 Cyber Pulse",
        shortLabel = "Cyber Pulse",
        badge = "💠 Cyber",
        description = "Crisp electric strobe flickers cleanly over the pressed keycap",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF00F0FF,
        secondaryHex = 0xFFBC13FE
    ),
    FLUX_WAVE(
        id = "flux_wave",
        displayName = "🌊 Flux Wave",
        shortLabel = "Flux Wave",
        badge = "🌊 Flux",
        description = "Liquid neon capacitor wave rolls outward from every tapped letter",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F59B,
        secondaryHex = 0xFF00E5FF
    ),
    VOLT_STRIKE(
        id = "volt_strike",
        displayName = "🌩️ Volt Strike",
        shortLabel = "Volt Strike",
        badge = "🌩️ Volt",
        description = "High-voltage electric yellow-white bolt illuminates the active key column",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFFFE600,
        secondaryHex = 0xFF00E5FF
    ),
    GLITCH_OVERDRIVE(
        id = "glitch_overdrive",
        displayName = "👾 Glitch Overdrive",
        shortLabel = "Glitch",
        badge = "👾 Glitch",
        description = "Chromatic RGB pixel jitter flashes sharply around the pressed keycap",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF39FF14
    ),
    RADAR_SWEEP(
        id = "radar_sweep",
        displayName = "📡 Radar Sweep",
        shortLabel = "Radar Sweep",
        badge = "📡 Radar",
        description = "Emerald tactical sonar ping expands smoothly across neighboring keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF39FF14,
        secondaryHex = 0xFF00F5D4
    ),
    HYPER_TRACER(
        id = "hyper_tracer",
        displayName = "🏎️ Hyper Tracer",
        shortLabel = "Tracer",
        badge = "🏎️ Tracer",
        description = "Outrun turbo streak trails fast typing across the QWERTY deck",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFF5E00,
        secondaryHex = 0xFF00F0FF
    ),

    // --- 🔥 PLASMA & CRYO TOUCH RESPONSES (39..47) ---
    SOLAR_FLARE(
        id = "solar_flare",
        displayName = "☀️ Solar Flare",
        shortLabel = "Solar Flare",
        badge = "☀️ Solar",
        description = "Blazing amber corona sparks burst skyward above every tapped key",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF6B00,
        secondaryHex = 0xFFFFE600
    ),
    CRYO_SHARD(
        id = "cryo_shard",
        displayName = "🧊 Cryo Shard",
        shortLabel = "Cryo Shard",
        badge = "🧊 Cryo",
        description = "Sub-zero ice crystals lock frost edges onto surrounding keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFFFFFFFF
    ),
    INFERNO_RING(
        id = "inferno_ring",
        displayName = "🔥 Inferno Ring",
        shortLabel = "Inferno",
        badge = "🔥 Inferno",
        description = "Molten crimson shockwave ring scorches outward from each strike",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFE63946,
        secondaryHex = 0xFFFFB703
    ),
    ARCTIC_GLACIER(
        id = "arctic_glacier",
        displayName = "❄️ Arctic Glacier",
        shortLabel = "Glacier",
        badge = "❄️ Glacier",
        description = "Cool polar cyan prism glaze sweeps cleanly across adjacent keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFE0F2FE
    ),
    PHOENIX_FEATHER(
        id = "phoenix_feather",
        displayName = "🪶 Phoenix Feather",
        shortLabel = "Phoenix",
        badge = "🪶 Phoenix",
        description = "Golden scarlet ash particles drift gently upward on keypress",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF2E93,
        secondaryHex = 0xFFFFD60A
    ),
    THUNDER_SPARK(
        id = "thunder_spark",
        displayName = "⚡ Thunder Spark",
        shortLabel = "Thunder",
        badge = "⚡ Thunder",
        description = "Crackling ice-blue thunder flashes across row and keycap edges",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF60A5FA,
        secondaryHex = 0xFFFFFFFF
    ),
    AURORA_MIST(
        id = "aurora_mist",
        displayName = "🌌 Aurora Mist",
        shortLabel = "Aurora Mist",
        badge = "🌌 Aurora",
        description = "Polar emerald-violet shimmer lights up tapped keys cleanly",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF00F59B,
        secondaryHex = 0xFFA855F7
    ),
    LAVA_CORE(
        id = "lava_core",
        displayName = "🌋 Lava Core",
        shortLabel = "Lava Core",
        badge = "🌋 Lava",
        description = "Glowing obsidian magma rim pulses warmly around active letters",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFFF4500,
        secondaryHex = 0xFFFFB703
    ),
    BIO_TOXIC_GLOW(
        id = "bio_toxic_glow",
        displayName = "☣️ Bio Toxic Glow",
        shortLabel = "Bio Glow",
        badge = "☣️ Toxic",
        description = "Acid-lime plasma trail connects swift key taps in neon green",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF84CC16,
        secondaryHex = 0xFF00F59B
    ),

    // --- 💎 PRISM & CHRONO TOUCH RESPONSES (48..56) ---
    HOLOGRAM_PRISM_BURST(
        id = "hologram_prism_burst",
        displayName = "🌈 Hologram Prism Burst",
        shortLabel = "Hologram",
        badge = "🌈 Holo",
        description = "Iridescent hologram facets glint brightly over pressed keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFFF2A85
    ),
    CHRONO_WARP(
        id = "chrono_warp",
        displayName = "⏳ Chrono Warp",
        shortLabel = "Chrono Warp",
        badge = "⏳ Chrono",
        description = "Golden-cyan time ring orbits swiftly around the tapped letter",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFFD60A,
        secondaryHex = 0xFF00E5FF
    ),
    PRISM_SHATTER(
        id = "prism_shatter",
        displayName = "💎 Prism Shatter",
        shortLabel = "Prism Shatter",
        badge = "💎 Prism",
        description = "Crystalline diamond shards refract spectrum light on adjacent keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFE879F9,
        secondaryHex = 0xFF38BDF8
    ),
    ROYAL_CROWN_GLINT(
        id = "royal_crown_glint",
        displayName = "👑 Royal Crown Glint",
        shortLabel = "Royal Glint",
        badge = "👑 Royal",
        description = "24K gold luxury sparkle illuminates every keycap corner",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFFD700,
        secondaryHex = 0xFFFF9E00
    ),
    ROSE_QUARTZ_SHINE(
        id = "rose_quartz_shine",
        displayName = "🌸 Rose Quartz Shine",
        shortLabel = "Rose Quartz",
        badge = "🌸 Rose",
        description = "Soft rose-pink crystal glow blooms outward in gentle ripples",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF75A0,
        secondaryHex = 0xFFF6C2C2
    ),
    EMERALD_FACET(
        id = "emerald_facet",
        displayName = "✳️ Emerald Facet",
        shortLabel = "Emerald",
        badge = "✳️ Emerald",
        description = "Sharp emerald jewel glint cuts diagonally across pressed keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00F59B,
        secondaryHex = 0xFFFFFFFF
    ),
    SPECTRUM_RIPPLE(
        id = "spectrum_ripple",
        displayName = "🎨 Spectrum Ripple",
        shortLabel = "Spectrum",
        badge = "🎨 Spectrum",
        description = "Full rainbow spectrum wave expands cleanly on every touch",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFFFBE0B
    ),
    TEMPORAL_ECHO(
        id = "temporal_echo",
        displayName = "🕰️ Temporal Echo",
        shortLabel = "Temporal",
        badge = "🕰️ Echo",
        description = "Past 4 keys stay connected in a fading golden-violet time ribbon",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFFB703,
        secondaryHex = 0xFFA855F7
    ),
    CRYSTAL_ORBIT(
        id = "crystal_orbit",
        displayName = "🔮 Crystal Orbit",
        shortLabel = "Crystal Orbit",
        badge = "🔮 Crystal",
        description = "Violet-aqua crystal ring orbits smoothly around each pressed key",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFC084FC,
        secondaryHex = 0xFF22D3EE
    ),

    // --- ✨ 50 EXPANDED PRO AI & PHYSICS TOUCH ENGINES (57..106) ---
    NEURAL_SPARK_CORE(
        id = "neural_spark_core",
        displayName = "🧠 Neural Spark Core",
        shortLabel = "Spark Core",
        badge = "🧠 Core",
        description = "High-speed cyan neural pulse with electric magenta feedback node",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFF2A85
    ),
    CORTEX_BEAM(
        id = "cortex_beam",
        displayName = "🔮 Cortex Beam",
        shortLabel = "Cortex Beam",
        badge = "🔮 Cortex",
        description = "Focused violet-teal synapse beams link adjacent typed keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF7B2FFF,
        secondaryHex = 0xFF00F5D4
    ),
    SYNAPTIC_GLITCH(
        id = "synaptic_glitch",
        displayName = "⚡ Synaptic Glitch",
        shortLabel = "Syn Glitch",
        badge = "⚡ Glitch",
        description = "Cyberpunk neural micro-flicker sparks around pressed keycaps",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00FFAA
    ),
    MINDWAVE_HALO(
        id = "mindwave_halo",
        displayName = "🌊 Mindwave Halo",
        shortLabel = "Mindwave",
        badge = "🌊 Wave",
        description = "Expanding electric sapphire ring syncs across your finger taps",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF2563EB,
        secondaryHex = 0xFF22D3EE
    ),
    DEEP_MATRIX_TAP(
        id = "deep_matrix_tap",
        displayName = "🟢 Deep Matrix Tap",
        shortLabel = "Deep Matrix",
        badge = "🟢 Matrix",
        description = "Digital emerald phosphor burst ripples across neighboring code keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF00FF88,
        secondaryHex = 0xFF00D4FF
    ),
    QUANTUM_SPARK_X(
        id = "quantum_spark_x",
        displayName = "💫 Quantum Spark X",
        shortLabel = "Quantum X",
        badge = "💫 Quark",
        description = "Twin aqua-violet shock rings expand cleanly with soft afterglow",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFC084FC
    ),
    PHOTON_SYNAPSE(
        id = "photon_synapse",
        displayName = "✨ Photon Synapse",
        shortLabel = "Photon Syn",
        badge = "✨ Photon",
        description = "Ultra-crisp white-gold neural flare flashes at peak key travel",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFFD166,
        secondaryHex = 0xFF00E5FF
    ),
    ALPHA_WAVE_PULSE(
        id = "alpha_wave_pulse",
        displayName = "💠 Alpha Wave Pulse",
        shortLabel = "Alpha Pulse",
        badge = "💠 Alpha",
        description = "Precision orbital shimmer activates smoothly on every letter stroke",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFF6366F1
    ),
    BRAIN_BRIDGE(
        id = "brain_bridge",
        displayName = "🔗 Brain Bridge",
        shortLabel = "Brain Bridge",
        badge = "🔗 Link",
        description = "Luminous neon comet filaments connect consecutive fast keystrokes",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF00FFAA,
        secondaryHex = 0xFF7B2FFF
    ),
    ECHO_NODE_MINT(
        id = "echo_node_mint",
        displayName = "🍃 Echo Node Mint",
        shortLabel = "Echo Mint",
        badge = "🍃 Mint",
        description = "Silky mint-ice neural ring fades effortlessly without visual clutter",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF34D399,
        secondaryHex = 0xFF67E8F9
    ),

    SUPERNOVA_BURST(
        id = "supernova_burst",
        displayName = "🌟 Supernova Burst",
        shortLabel = "Supernova",
        badge = "🌟 Nova",
        description = "Golden-cyan stellar shockwave illuminates nearby keycaps",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFFB703,
        secondaryHex = 0xFF00E5FF
    ),
    VOID_GRAVITY(
        id = "void_gravity",
        displayName = "🕳️ Void Gravity",
        shortLabel = "Void Gravity",
        badge = "🕳️ Void",
        description = "Deep indigo gravitational implosion pulls neon light inward",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF8B5CF6,
        secondaryHex = 0xFFEC4899
    ),
    METEOR_DASH(
        id = "meteor_dash",
        displayName = "☄️ Meteor Dash",
        shortLabel = "Meteor Dash",
        badge = "☄️ Meteor",
        description = "Blazing amber-rose meteor trail streaks across swipe and tap keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFF6B00,
        secondaryHex = 0xFFFF2A85
    ),
    ORBITAL_ECLIPSE(
        id = "orbital_eclipse",
        displayName = "🌑 Orbital Eclipse",
        shortLabel = "Orbital Eclipse",
        badge = "🌑 Eclipse",
        description = "Solar corona gold ring orbits around sleek shadowed key edges",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFFD600,
        secondaryHex = 0xFF7B2FFF
    ),
    NEBULA_RIPPLE(
        id = "nebula_ripple",
        displayName = "🌌 Nebula Ripple",
        shortLabel = "Nebula Wave",
        badge = "🌌 Nebula",
        description = "Violet-cyan cosmic gas ripple diffuses smoothly from tap center",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFF06B6D4
    ),
    STARLIGHT_TRACE(
        id = "starlight_trace",
        displayName = "🌠 Starlight Trace",
        shortLabel = "Star Trace",
        badge = "🌠 Star",
        description = "Silver-cyan starlight comet thread follows high-speed typing bursts",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFE0F2FE,
        secondaryHex = 0xFF38BDF8
    ),
    COSMIC_SINGULARITY(
        id = "cosmic_singularity",
        displayName = "🌀 Cosmic Singularity",
        shortLabel = "Cosmic Vortex",
        badge = "🌀 Vortex",
        description = "Concentrated magenta-cyan gravity well snaps crisply on touch",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00F5D4
    ),
    PULSAR_COSMOS(
        id = "pulsar_cosmos",
        displayName = "📡 Pulsar Cosmos",
        shortLabel = "Pulsar Nova",
        badge = "📡 Pulsar",
        description = "Twin rhythmic aqua shockwaves pulse cleanly like a deep-space star",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF3B82F6
    ),
    ASTRAL_DRIFT(
        id = "astral_drift",
        displayName = "✨ Astral Drift",
        shortLabel = "Astral Drift",
        badge = "✨ Astral",
        description = "Weightless aurora dust sparkles float gently around tapped keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFF5EEAD4,
        secondaryHex = 0xFFC084FC
    ),
    QUASAR_RING(
        id = "quasar_ring",
        displayName = "🪐 Quasar Ring",
        shortLabel = "Quasar",
        badge = "🪐 Ring",
        description = "Planetary neon hoop tilts and glows along each key bevel",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFF472B6,
        secondaryHex = 0xFF22D3EE
    ),

    LASER_GRID_X(
        id = "laser_grid_x",
        displayName = "⚡ Laser Grid X",
        shortLabel = "Laser Grid",
        badge = "⚡ Grid",
        description = "Sharp crimson-cyan laser crosshairs lock onto each typed letter",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00E5FF
    ),
    OVERCLOCK_GLITCH(
        id = "overclock_glitch",
        displayName = "💥 Overclock Glitch",
        shortLabel = "Overclock",
        badge = "💥 Turbo",
        description = "Esports RGB micro-glitch slices across keycaps under rapid strokes",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF00FF66,
        secondaryHex = 0xFFFF00E5
    ),
    VOLT_SABER(
        id = "volt_saber",
        displayName = "⚔️ Volt Saber",
        shortLabel = "Volt Saber",
        badge = "⚔️ Saber",
        description = "High-voltage sapphire plasma cross-beam slices row & column",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF2979FF,
        secondaryHex = 0xFF00F5D4
    ),
    HYPER_SCAN_PRO(
        id = "hyper_scan_pro",
        displayName = "📡 Hyper Scan Pro",
        shortLabel = "Hyper Scan",
        badge = "📡 Scan",
        description = "Dual telemetry laser streaks sweep smoothly across active keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF00FF88
    ),
    NEON_KATANA(
        id = "neon_katana",
        displayName = "🗡️ Neon Katana",
        shortLabel = "Katana",
        badge = "🗡️ Slash",
        description = "Razor-sharp neon magenta shock-slash ignites pressed key borders",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFF007F,
        secondaryHex = 0xFF00F0FF
    ),
    TURBO_ARC(
        id = "turbo_arc",
        displayName = "🏎️ Turbo Arc",
        shortLabel = "Turbo Arc",
        badge = "🏎️ Nitro",
        description = "Nitromethane cyan-amber spark ring bursts at racing speed",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00D4FF,
        secondaryHex = 0xFFFF9E00
    ),
    CYBER_CIRCUIT_TAP(
        id = "cyber_circuit_tap",
        displayName = "🔌 Cyber Circuit",
        shortLabel = "Circuit",
        badge = "🔌 PCB",
        description = "Golden motherboard trace signal lights adjacent PCB nodes",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFFFD600,
        secondaryHex = 0xFF00FF88
    ),
    RAILGUN_PULSE(
        id = "railgun_pulse",
        displayName = "🔫 Railgun Pulse",
        shortLabel = "Railgun",
        badge = "🔫 Rail",
        description = "Electromagnetic cobalt shock ring discharges radially outward",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF60A5FA,
        secondaryHex = 0xFFF43F5E
    ),
    RGB_MATRIX_SPIKE(
        id = "rgb_matrix_spike",
        displayName = "🟩 Matrix Spike",
        shortLabel = "Matrix Spike",
        badge = "🟩 Code",
        description = "Terminal neon green pulse flickers cleanly across key legends",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFFA3E635
    ),
    MECHA_BEAM_GOLD(
        id = "mecha_beam_gold",
        displayName = "🛡️ Mecha Beam Gold",
        shortLabel = "Mecha Gold",
        badge = "🛡️ Gold",
        description = "Titanium gold cross-laser highlights precision mechanical presses",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFFFB703,
        secondaryHex = 0xFFFFFFFF
    ),

    SOLAR_FLARE_EMBER(
        id = "solar_flare_ember",
        displayName = "☀️ Solar Ember",
        shortLabel = "Solar Ember",
        badge = "☀️ Solar",
        description = "Sun-core gold embers drift upward from every warm keystroke",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF9E00,
        secondaryHex = 0xFFFF3D00
    ),
    ARCTIC_DIAMOND_ICE(
        id = "arctic_diamond_ice",
        displayName = "🧊 Arctic Diamond",
        shortLabel = "Arctic Ice",
        badge = "🧊 Ice",
        description = "Sub-zero sapphire ice crystals shimmer over frosted keycaps",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFBAE6FD,
        secondaryHex = 0xFF0284C7
    ),
    VOLCANIC_LAVA_POP(
        id = "volcanic_lava_pop",
        displayName = "🌋 Volcanic Lava",
        shortLabel = "Lava Pop",
        badge = "🌋 Lava",
        description = "Molten obsidian crimson sparks rise warmly on each tap",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFEF4444,
        secondaryHex = 0xFFF59E0B
    ),
    BIO_TOXIC_PLASMA(
        id = "bio_toxic_plasma",
        displayName = "☣️ Bio Plasma",
        shortLabel = "Bio Plasma",
        badge = "☣️ Acid",
        description = "Radioactive lime-emerald plasma shockwave pulses softly outward",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFA3E635,
        secondaryHex = 0xFF00E676
    ),
    GLACIER_CRACK(
        id = "glacier_crack",
        displayName = "❄️ Glacier Crack",
        shortLabel = "Glacier Crack",
        badge = "❄️ Frost",
        description = "Crisp white-mint frost fractures flash brightly along key outlines",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFE0FBFC,
        secondaryHex = 0xFF2DD4BF
    ),
    DRAGON_BREATH_SPARK(
        id = "dragon_breath_spark",
        displayName = "🐉 Dragon Breath",
        shortLabel = "Dragon Fire",
        badge = "🐉 Flame",
        description = "Fiery crimson-gold phoenix embers swirl upward during fast typing",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF2A55,
        secondaryHex = 0xFFFFB703
    ),
    THUNDER_BOLT_CLOUD(
        id = "thunder_bolt_cloud",
        displayName = "🌩️ Thunder Cloud",
        shortLabel = "Thunder Cloud",
        badge = "🌩️ Storm",
        description = "Electric storm-blue lightning arcs crackle across row & column",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFFFFFFF
    ),
    AURORA_VEIL(
        id = "aurora_veil",
        displayName = "🌌 Aurora Veil",
        shortLabel = "Aurora Veil",
        badge = "🌌 Mist",
        description = "Polar teal-violet aurora glow washes softly over pressed keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF8B5CF6
    ),
    PHOENIX_ASH(
        id = "phoenix_ash",
        displayName = "🔥 Phoenix Ash",
        shortLabel = "Phoenix Ash",
        badge = "🔥 Ember",
        description = "Rose-amber glowing embers float upward with silky fadeout",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFB7185,
        secondaryHex = 0xFFFBBF24
    ),
    OCEAN_HYDRO_WAVE(
        id = "ocean_hydro_wave",
        displayName = "🌊 Hydro Wave",
        shortLabel = "Hydro Wave",
        badge = "🌊 Hydro",
        description = "Deep aqua water ripple expands cleanly from fingertip impact",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF06B6D4,
        secondaryHex = 0xFF3B82F6
    ),

    PRISM_KALEIDOSCOPE(
        id = "prism_kaleidoscope",
        displayName = "🌈 Prism Spectrum",
        shortLabel = "Prism Spec",
        badge = "🌈 Prism",
        description = "Faceted rainbow crystal glint refracts cleanly around key edges",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00E5FF
    ),
    ROYAL_CROWN_AURA(
        id = "royal_crown_aura",
        displayName = "👑 Royal Aura",
        shortLabel = "Royal Aura",
        badge = "👑 Royal",
        description = "Luxury 24K gold diamond facet sparkles smoothly on tap",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFFD166,
        secondaryHex = 0xFFFF9E00
    ),
    CHRONO_GOLD_DIAL(
        id = "chrono_gold_dial",
        displayName = "⏱️ Chrono Gold",
        shortLabel = "Chrono Gold",
        badge = "⏱️ Dial",
        description = "Precision Swiss watch-hand gold orbit sweeps around the active key",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFBBF24,
        secondaryHex = 0xFF22D3EE
    ),
    EMERALD_PRISM(
        id = "emerald_prism",
        displayName = "💚 Emerald Prism",
        shortLabel = "Emerald Prism",
        badge = "💚 Gem",
        description = "Precious emerald crystal edges refract glowing mint light",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00FF88,
        secondaryHex = 0xFF10B981
    ),
    RUBY_SHARD(
        id = "ruby_shard",
        displayName = "♦️ Ruby Shard",
        shortLabel = "Ruby Shard",
        badge = "♦️ Ruby",
        description = "Crimson ruby prism shards gleam across luxury dark keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFFFFB703
    ),
    SAPPHIRE_HALO(
        id = "sapphire_halo",
        displayName = "🔷 Sapphire Halo",
        shortLabel = "Sapphire",
        badge = "🔷 Gem",
        description = "Royal blue orbital gem halo spins around each tapped letter",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF3B82F6,
        secondaryHex = 0xFF00F5D4
    ),
    ROSE_QUARTZ_PULSE(
        id = "rose_quartz_pulse",
        displayName = "🌸 Rose Quartz",
        shortLabel = "Rose Pulse",
        badge = "🌸 Rose",
        description = "Delicate rose-gold crystal ripple blooms smoothly on every tap",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFF9A8D4,
        secondaryHex = 0xFFFDE047
    ),
    AMETHYST_ORBIT(
        id = "amethyst_orbit",
        displayName = "🍇 Amethyst Orbit",
        shortLabel = "Amethyst",
        badge = "🍇 Violet",
        description = "Lustrous royal purple crystal ring glides around pressed keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFFF472B6
    ),
    PLATINUM_BEVEL(
        id = "platinum_bevel",
        displayName = "🪙 Platinum Bevel",
        shortLabel = "Platinum",
        badge = "🪙 Silver",
        description = "Minimalist brushed-silver diamond glint highlights clean keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFE2E8F0,
        secondaryHex = 0xFF38BDF8
    ),
    INFINITE_MIRROR(
        id = "infinite_mirror",
        displayName = "🪞 Infinite Mirror",
        shortLabel = "Mirror FX",
        badge = "🪞 Mirror",
        description = "Twin neon cyan-gold orbital reflections echo rapid keystrokes",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFFD166
    ),

    // --- 200+ SMOOTH & REFINED TOUCH RESPONSES EXPANSION (107..208) ---
    // AI & Neural Smooth Collection (107..126)
    SERENE_SYNAPSE(
        id = "serene_synapse",
        displayName = "🌊 Serene Synapse",
        shortLabel = "Serene Wave",
        badge = "🌊 Calm",
        description = "Silky teal-sky neural wave glides smoothly across neighboring keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF2DD4BF,
        secondaryHex = 0xFF38BDF8
    ),
    LUMEN_WHISPER(
        id = "lumen_whisper",
        displayName = "✨ Lumen Whisper",
        shortLabel = "Lumen Glow",
        badge = "✨ Soft",
        description = "Gentle warm pearl glow blooms effortlessly on every keystroke",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFDE68A,
        secondaryHex = 0xFF38BDF8
    ),
    VELVET_PULSE(
        id = "velvet_pulse",
        displayName = "🪻 Velvet Pulse",
        shortLabel = "Velvet Pulse",
        badge = "🪻 Smooth",
        description = "Soft lavender-rose neural glow ripples delicately around pressed keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFC084FC,
        secondaryHex = 0xFFF472B6
    ),
    CYAN_DREAM_FLOW(
        id = "cyan_dream_flow",
        displayName = "💠 Cyan Dream Flow",
        shortLabel = "Cyan Flow",
        badge = "💠 Flow",
        description = "Liquid aqua comet trace connects rapid typing with silky smoothness",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF00FFAA
    ),
    MIND_HARMONY(
        id = "mind_harmony",
        displayName = "🔮 Mind Harmony",
        shortLabel = "Harmony",
        badge = "🔮 Zen",
        description = "Balanced indigo-mint halo orbits gently on each tap",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF818CF8,
        secondaryHex = 0xFF34D399
    ),
    SILK_ECHO(
        id = "silk_echo",
        displayName = "🫧 Silk Echo",
        shortLabel = "Silk Echo",
        badge = "🫧 Ripple",
        description = "Clean pastel cyan ripple expands smoothly with zero harsh glare",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF67E8F9,
        secondaryHex = 0xFFA5B4FC
    ),
    IRIS_SYNAPSE(
        id = "iris_synapse",
        displayName = "👁️ Iris Synapse",
        shortLabel = "Iris Glow",
        badge = "👁️ Neural",
        description = "Electric violet-cobalt neural ring illuminates adjacent keys softly",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF6366F1,
        secondaryHex = 0xFF22D3EE
    ),
    AZURE_SPARKLET(
        id = "azure_sparklet",
        displayName = "💎 Azure Sparklet",
        shortLabel = "Azure Spark",
        badge = "💎 Azure",
        description = "Crisp sky-blue spark softens into a serene frosted key border",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE0F2FE
    ),
    NEURAL_BREEZE(
        id = "neural_breeze",
        displayName = "🍃 Neural Breeze",
        shortLabel = "Breeze FX",
        badge = "🍃 Mint",
        description = "Fresh mint-emerald touch halo drifts softly across pressed keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF6EE7B7
    ),
    TWILIGHT_GLIDE(
        id = "twilight_glide",
        displayName = "🌆 Twilight Glide",
        shortLabel = "Twilight",
        badge = "🌆 Glide",
        description = "Dusk rose-indigo trail connects letters in fluid continuous motion",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFB7185,
        secondaryHex = 0xFF6366F1
    ),
    OPAL_STREAM(
        id = "opal_stream",
        displayName = "🦪 Opal Stream",
        shortLabel = "Opal Glow",
        badge = "🦪 Opal",
        description = "Iridescent pearl-aqua sheen shimmers calmly on keypress",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFE0E7FF,
        secondaryHex = 0xFF5EEAD4
    ),
    ZEN_LOTUS_RING(
        id = "zen_lotus_ring",
        displayName = "🪷 Zen Lotus Ring",
        shortLabel = "Zen Lotus",
        badge = "🪷 Calm",
        description = "Blossom-pink lotus shockwave blooms evenly across the keybed",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFF472B6,
        secondaryHex = 0xFFFDE047
    ),
    ORCHID_SYNAPSE(
        id = "orchid_synapse",
        displayName = "🌸 Orchid Synapse",
        shortLabel = "Orchid FX",
        badge = "🌸 Soft",
        description = "Magenta-lavender synaptic glow radiates softly from tapped keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFE879F9,
        secondaryHex = 0xFF818CF8
    ),
    HORIZON_COMET(
        id = "horizon_comet",
        displayName = "🌅 Horizon Comet",
        shortLabel = "Horizon",
        badge = "🌅 Trail",
        description = "Golden-cyan horizon ribbon traces every word you type",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFBBF24,
        secondaryHex = 0xFF22D3EE
    ),
    MOONSTONE_TAP(
        id = "moonstone_tap",
        displayName = "🌙 Moonstone Tap",
        shortLabel = "Moonstone",
        badge = "🌙 Glow",
        description = "Cool silver-ice ring gently orbits tapped keys without glare",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFCBD5E1,
        secondaryHex = 0xFF7DD3FC
    ),
    COBALT_RIPPLE(
        id = "cobalt_ripple",
        displayName = "🔵 Cobalt Ripple",
        shortLabel = "Cobalt",
        badge = "🔵 Wave",
        description = "Deep royal cobalt ring expands smoothly across matte keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF3B82F6,
        secondaryHex = 0xFF00E5FF
    ),
    MINT_VELVET_TAP(
        id = "mint_velvet_tap",
        displayName = "🧊 Mint Velvet",
        shortLabel = "Mint Velvet",
        badge = "🧊 Crisp",
        description = "Frosted seafoam-cyan glow hugs key edges smoothly",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFF5EEAD4,
        secondaryHex = 0xFF0EA5E9
    ),
    AMBER_SYNAPSE_FLOW(
        id = "amber_synapse_flow",
        displayName = "🍯 Amber Synapse",
        shortLabel = "Amber Flow",
        badge = "🍯 Warm",
        description = "Warm honey-amber glow flows gracefully between neighboring letters",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFFDE68A
    ),
    NEON_MIST_PULSE(
        id = "neon_mist_pulse",
        displayName = "🌫️ Neon Mist",
        shortLabel = "Neon Mist",
        badge = "🌫️ Mist",
        description = "Soft dual-tone cyan-violet mist settles calmly on tapped keys",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFFA855F7
    ),
    JADE_HARMONIC(
        id = "jade_harmonic",
        displayName = "💚 Jade Harmonic",
        shortLabel = "Jade Wave",
        badge = "💚 Jade",
        description = "Harmonious emerald-teal orbital ring glides smoothly on keypress",
        category = TouchEffectCategory.AI_NEURAL,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF00FF88,
        secondaryHex = 0xFF14B8A6
    ),

    // Quantum & Space Smooth Collection (127..146)
    NEBULA_SILK(
        id = "nebula_silk",
        displayName = "🌌 Nebula Silk",
        shortLabel = "Nebula Silk",
        badge = "🌌 Silk",
        description = "Deep cosmic plum-cyan nebula ring expands across dark keycaps",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFF00E5FF
    ),
    STARDUST_COMET(
        id = "stardust_comet",
        displayName = "🌠 Stardust Comet",
        shortLabel = "Stardust",
        badge = "🌠 Star",
        description = "Silvery-gold stardust streak links your keystrokes cleanly",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFDE68A,
        secondaryHex = 0xFF60A5FA
    ),
    ECLIPSE_ORBIT_PRO(
        id = "eclipse_orbit_pro",
        displayName = "🌒 Eclipse Orbit",
        shortLabel = "Eclipse Pro",
        badge = "🌒 Orbit",
        description = "Solar gold halo circles gently around dark lunar keycaps",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFFB703,
        secondaryHex = 0xFF818CF8
    ),
    GRAVITY_WELL_SOFT(
        id = "gravity_well_soft",
        displayName = "🕳️ Soft Singularity",
        shortLabel = "Soft Pull",
        badge = "🕳️ Space",
        description = "Velvet indigo implosion ring draws inward smoothly on tap",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF6366F1,
        secondaryHex = 0xFF00F5D4
    ),
    CELESTIAL_RIPPLE(
        id = "celestial_ripple",
        displayName = "✨ Celestial Ripple",
        shortLabel = "Celestial",
        badge = "✨ Sky",
        description = "Starlight sky-blue ripple glides effortlessly over midnight keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFFF472B6
    ),
    GALAXY_RIBBON(
        id = "galaxy_ribbon",
        displayName = "🪐 Galaxy Ribbon",
        shortLabel = "Galaxy",
        badge = "🪐 Ribbon",
        description = "Vibrant violet-aqua galaxy ribbon flows smoothly while typing",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFC026D3,
        secondaryHex = 0xFF22D3EE
    ),
    SOLAR_RING_GOLD(
        id = "solar_ring_gold",
        displayName = "☀️ Solar Ring",
        shortLabel = "Solar Ring",
        badge = "☀️ Gold",
        description = "Warm champagne-gold ring radiates smoothly from tapped keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFBBF24,
        secondaryHex = 0xFFFF7A00
    ),
    LUNAR_FROST_HALO(
        id = "lunar_frost_halo",
        displayName = "🌕 Lunar Frost",
        shortLabel = "Lunar Ice",
        badge = "🌕 Frost",
        description = "Moonlit icy crystal glow softens across adjacent keycaps",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFE2E8F0,
        secondaryHex = 0xFF38BDF8
    ),
    ANDROMEDA_GLOW(
        id = "andromeda_glow",
        displayName = "🌠 Andromeda Glow",
        shortLabel = "Andromeda",
        badge = "🌠 Glow",
        description = "Cosmic magenta-cyan orbital spark glides gently on each stroke",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFEC4899,
        secondaryHex = 0xFF00E5FF
    ),
    AETHER_IMPLODE(
        id = "aether_implode",
        displayName = "🌀 Aether Vortex",
        shortLabel = "Aether",
        badge = "🌀 Vortex",
        description = "Smooth aqua-violet gravity ring converges softly on keypress",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF2DD4BF,
        secondaryHex = 0xFF8B5CF6
    ),
    METEOR_BREEZE(
        id = "meteor_breeze",
        displayName = "☄️ Meteor Breeze",
        shortLabel = "Meteor",
        badge = "☄️ Smooth",
        description = "Soft tangerine-violet meteor arc follows fast typing seamlessly",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFB923C,
        secondaryHex = 0xFFA855F7
    ),
    ORION_SPARK(
        id = "orion_spark",
        displayName = "⭐ Orion Spark",
        shortLabel = "Orion",
        badge = "⭐ Star",
        description = "Refined diamond starlight glint twinkles softly on key edges",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF93C5FD,
        secondaryHex = 0xFFFDE047
    ),
    COSMIC_TIDE(
        id = "cosmic_tide",
        displayName = "🌊 Cosmic Tide",
        shortLabel = "Cosmic Tide",
        badge = "🌊 Tide",
        description = "Oceanic star-teal wave ripples cleanly across the whole deck",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF2563EB
    ),
    VOID_PEARL(
        id = "void_pearl",
        displayName = "🖤 Void Pearl",
        shortLabel = "Void Pearl",
        badge = "🖤 Stealth",
        description = "Ultra-clean stealth pearl-cyan implosion ring for dark keyboards",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFFE2E8F0,
        secondaryHex = 0xFF0EA5E9
    ),
    SATURN_ORBIT(
        id = "saturn_orbit",
        displayName = "🪐 Saturn Orbit",
        shortLabel = "Saturn",
        badge = "🪐 Ring",
        description = "Warm amber-rose planetary ring revolves around tapped keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFF472B6
    ),
    NOVA_BLOSSOM(
        id = "nova_blossom",
        displayName = "🌸 Nova Blossom",
        shortLabel = "Nova Pink",
        badge = "🌸 Nova",
        description = "Rose-gold stellar shockwave blooms with silky soft edges",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF85B3,
        secondaryHex = 0xFFFFD166
    ),
    QUASAR_TAIL(
        id = "quasar_tail",
        displayName = "💫 Quasar Tail",
        shortLabel = "Quasar Tail",
        badge = "💫 Tail",
        description = "Bright turquoise-lime comet ribbon links rapid key presses",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFA3E635
    ),
    SUPERNOVA_SOFT(
        id = "supernova_soft",
        displayName = "🌟 Supernova Silk",
        shortLabel = "Supernova Silk",
        badge = "🌟 Silk",
        description = "Radiant coral-gold expansion wave softens gently after impact",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF6B6B,
        secondaryHex = 0xFFFBBF24
    ),
    ASTRO_SYNAPSE(
        id = "astro_synapse",
        displayName = "🛰️ Astro Synapse",
        shortLabel = "Astro",
        badge = "🛰️ Orbit",
        description = "Electric sky-indigo neural cluster lights nearby keys evenly",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFF6366F1
    ),
    STARFALL_GLOW(
        id = "starfall_glow",
        displayName = "✨ Starfall Glow",
        shortLabel = "Starfall",
        badge = "✨ Fall",
        description = "Soft twilight gold-violet sparks drift calmly across tapped keys",
        category = TouchEffectCategory.QUANTUM_SPACE,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFDE047,
        secondaryHex = 0xFFA855F7
    ),

    // Cyber & Laser Smooth Collection (147..166)
    CYBER_SILK_BEAM(
        id = "cyber_silk_beam",
        displayName = "⚡ Cyber Silk Cross",
        shortLabel = "Silk Cross",
        badge = "⚡ Beam",
        description = "Refined cyan laser crosshairs illuminate row and column smoothly",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFBAE6FD
    ),
    LASER_MINT_AXIS(
        id = "laser_mint_axis",
        displayName = "🔋 Mint Laser Axis",
        shortLabel = "Mint Axis",
        badge = "🔋 Axis",
        description = "Emerald-mint crosshair beam glides softly along pressed row/column",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF00FF88,
        secondaryHex = 0xFF2DD4BF
    ),
    VIOLET_TRACE_LINE(
        id = "violet_trace_line",
        displayName = "🟣 Violet Tracer",
        shortLabel = "Violet Trace",
        badge = "🟣 Trace",
        description = "Smooth neon orchid comet ribbon follows swift cyber typing",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFD946EF,
        secondaryHex = 0xFF38BDF8
    ),
    SYNTH_WAVE_RING(
        id = "synth_wave_ring",
        displayName = "🌆 Synthwave Ring",
        shortLabel = "Synth Ring",
        badge = "🌆 Synth",
        description = "Outrun pink-cyan neon shockwave pulses smoothly across keycaps",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00F0FF
    ),
    STEALTH_TRACER(
        id = "stealth_tracer",
        displayName = "🕶️ Stealth Tracer",
        shortLabel = "Stealth FX",
        badge = "🕶️ Clean",
        description = "Low-glare titanium-cyan glow accents only the active pressed key",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFF94A3B8
    ),
    PHOTON_CROSS_GOLD(
        id = "photon_cross_gold",
        displayName = "✨ Photon Gold Cross",
        shortLabel = "Gold Cross",
        badge = "✨ Gold",
        description = "Luxury 24K gold laser axis highlights row & column cleanly",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFFFD166,
        secondaryHex = 0xFFFF9E00
    ),
    NEON_KATANA_BLUE(
        id = "neon_katana_blue",
        displayName = "🗡️ Katana Azure",
        shortLabel = "Katana Blue",
        badge = "🗡️ Blade",
        description = "Sharp cobalt-ice trail slices cleanly across rapid keystrokes",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF00D4FF,
        secondaryHex = 0xFF2563EB
    ),
    CIRCUIT_PULSE_TEAL(
        id = "circuit_pulse_teal",
        displayName = "🔌 Circuit Teal",
        shortLabel = "Circuit Teal",
        badge = "🔌 PCB",
        description = "Microchip teal synapse arcs smoothly across neighboring key nodes",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF14B8A6,
        secondaryHex = 0xFF67E8F9
    ),
    ARC_REACTOR_HALO(
        id = "arc_reactor_halo",
        displayName = "💠 Arc Reactor",
        shortLabel = "Arc Halo",
        badge = "💠 Core",
        description = "Clean glowing ice-blue energy orbit spins steadily around taps",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE0FBFC
    ),
    MAGENTA_GRID_CROSS(
        id = "magenta_grid_cross",
        displayName = "🟪 Magenta Axis",
        shortLabel = "Pink Axis",
        badge = "🟪 Laser",
        description = "Soft hot-pink cyber axis illuminates row & column cleanly",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFEC4899,
        secondaryHex = 0xFFF9A8D4
    ),
    HYPER_FLOW_LIME(
        id = "hyper_flow_lime",
        displayName = "⚡ Hyper Lime Flow",
        shortLabel = "Hyper Lime",
        badge = "⚡ Lime",
        description = "Clean neon lime-cyan glow pulses evenly on every key tap",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFF4ADE80,
        secondaryHex = 0xFF00E5FF
    ),
    CYBER_PRISM_EDGE(
        id = "cyber_prism_edge",
        displayName = "🔷 Cyber Prism",
        shortLabel = "Cyber Prism",
        badge = "🔷 Edge",
        description = "Crisp holographic cyan glint sparkles smoothly along beveled keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00F0FF,
        secondaryHex = 0xFFA855F7
    ),
    TURBO_VECTOR_TRAIL(
        id = "turbo_vector_trail",
        displayName = "🏎️ Turbo Vector",
        shortLabel = "Turbo Line",
        badge = "🏎️ Fast",
        description = "Sleek crimson-cyan vector tail links fast typing smoothly",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFF00E5FF
    ),
    QUANTUM_CROSS_VIOLET(
        id = "quantum_cross_violet",
        displayName = "💜 Violet Cross",
        shortLabel = "Violet Cross",
        badge = "💜 Axis",
        description = "Amethyst-violet laser beams cross cleanly at the tapped key",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFF00F5D4
    ),
    CYBER_WAVE_CLEAN(
        id = "cyber_wave_clean",
        displayName = "📡 Cyber Wave",
        shortLabel = "Cyber Wave",
        badge = "📡 Wave",
        description = "Radar-clean aqua shockwave sweeps outward with balanced fade",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF38BDF8
    ),
    MATRIX_SILK_TAP(
        id = "matrix_silk_tap",
        displayName = "🟩 Matrix Silk",
        shortLabel = "Matrix Silk",
        badge = "🟩 Code",
        description = "Smooth emerald digital pulse highlights keys without harsh flicker",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFFA7F3D0
    ),
    CHRONO_CYBER_RING(
        id = "chrono_cyber_ring",
        displayName = "⏱️ Cyber Chrono",
        shortLabel = "Cyber Ring",
        badge = "⏱️ Tech",
        description = "Precision electric blue orbital dot tracks your typing cadence",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF0EA5E9,
        secondaryHex = 0xFF00FFAA
    ),
    NEON_SHIELD_IMPLODE(
        id = "neon_shield_implode",
        displayName = "🛡️ Neon Shield",
        shortLabel = "Neon Shield",
        badge = "🛡️ Focus",
        description = "Focused cyan-amber energy ring converges cleanly onto pressed keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFFFBBF24
    ),
    TITANIUM_BEAM(
        id = "titanium_beam",
        displayName = "🩶 Titanium Beam",
        shortLabel = "Titanium",
        badge = "🩶 Pro",
        description = "Brushed silver-cyan laser axis pairs cleanly with dark keycaps",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFFCBD5E1,
        secondaryHex = 0xFF38BDF8
    ),
    VAPOR_SYNTH_TAIL(
        id = "vapor_synth_tail",
        displayName = "🌴 Vaporwave Tail",
        shortLabel = "Vapor Tail",
        badge = "🌴 Retro",
        description = "Pastel sunset pink-teal vapor trail flows smoothly across keys",
        category = TouchEffectCategory.CYBER_LASER,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFFFF7EB3,
        secondaryHex = 0xFF2DD4BF
    ),

    // Plasma, Fire/Flame & Elemental Smooth Collection (167..188)
    CRIMSON_FLAME_DRIFT(
        id = "crimson_flame_drift",
        displayName = "🔥 Crimson Flame",
        shortLabel = "Crimson Fire",
        badge = "🔥 Flame",
        description = "Smooth ruby-amber flames drift upward gracefully on every keypress",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFDC2626,
        secondaryHex = 0xFFF59E0B
    ),
    BLUE_TORCH_FLAME(
        id = "blue_torch_flame",
        displayName = "🩵 Blue Plasma Flame",
        shortLabel = "Blue Flame",
        badge = "🩵 Fire",
        description = "Clean cobalt-cyan plasma flames rise smoothly above tapped letters",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF3B82F6
    ),
    VIOLET_EMBER_FLAME(
        id = "violet_ember_flame",
        displayName = "🟣 Violet Mystic Fire",
        shortLabel = "Violet Fire",
        badge = "🟣 Flame",
        description = "Enchanted orchid-magenta embers float gently with zero harsh flicker",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFFF472B6
    ),
    GOLDEN_PHOENIX_FLAME(
        id = "golden_phoenix_flame",
        displayName = "🦅 Golden Phoenix Fire",
        shortLabel = "Gold Flame",
        badge = "🦅 Fire",
        description = "Warm liquid-gold embers ascend smoothly from glowing keycaps",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFFB703,
        secondaryHex = 0xFFFF5E00
    ),
    EMERALD_DRAGON_FLAME(
        id = "emerald_dragon_flame",
        displayName = "🐉 Emerald Dragon Fire",
        shortLabel = "Jade Fire",
        badge = "🐉 Flame",
        description = "Mystic emerald-teal dragon sparks rise gently from tapped keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFF00FF88,
        secondaryHex = 0xFF00E5FF
    ),
    ROSE_CANDLE_GLOW(
        id = "rose_candle_glow",
        displayName = "🕯️ Rose Candle Glow",
        shortLabel = "Rose Flame",
        badge = "🕯️ Warm",
        description = "Soft rose-coral candlelight embers rise calmly on keystrokes",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFB7185,
        secondaryHex = 0xFFFDE68A
    ),
    GLACIER_CRYSTAL_MIST(
        id = "glacier_crystal_mist",
        displayName = "❄️ Glacier Crystal",
        shortLabel = "Glacier Mist",
        badge = "❄️ Ice",
        description = "Crisp arctic ice facets chill pressed keys and close neighbors",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFBAE6FD,
        secondaryHex = 0xFF0EA5E9
    ),
    AURORA_EMERALD_WAVE(
        id = "aurora_emerald_wave",
        displayName = "🌌 Aurora Emerald",
        shortLabel = "Aurora Green",
        badge = "🌌 Wave",
        description = "Northern lights emerald-cyan wave ripples smoothly across keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF34D399,
        secondaryHex = 0xFF38BDF8
    ),
    TANGERINE_SPARK_GLOW(
        id = "tangerine_spark_glow",
        displayName = "🍊 Tangerine Ember",
        shortLabel = "Citrus Fire",
        badge = "🍊 Glow",
        description = "Warm sunset orange-gold embers drift upward with silky motion",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFFF7A00,
        secondaryHex = 0xFFFDE047
    ),
    FROST_SAPPHIRE_VEIL(
        id = "frost_sapphire_veil",
        displayName = "💎 Sapphire Frost",
        shortLabel = "Blue Frost",
        badge = "💎 Ice",
        description = "Deep sapphire ice crystal shimmer coats adjacent keys gently",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFF60A5FA,
        secondaryHex = 0xFFE0F2FE
    ),
    CORAL_SUNSET_RIPPLE(
        id = "coral_sunset_ripple",
        displayName = "🌺 Coral Sunset",
        shortLabel = "Coral Wave",
        badge = "🌺 Warm",
        description = "Tropical coral-amber shockwave ripples evenly across the deck",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFFF6B6B,
        secondaryHex = 0xFFFF9E00
    ),
    SNOWFLAKE_HALO(
        id = "snowflake_halo",
        displayName = "🌨️ Snowflake Halo",
        shortLabel = "Snowflake",
        badge = "🌨️ Chill",
        description = "Pure white-aqua frost border sparkles cleanly on winter keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFF1F5F9,
        secondaryHex = 0xFF67E8F9
    ),
    AMBER_SOLAR_FLARE(
        id = "amber_solar_flare",
        displayName = "☀️ Amber Solar Fire",
        shortLabel = "Solar Fire",
        badge = "☀️ Ember",
        description = "Radiant solar amber-crimson flames rise gracefully per tap",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFEF4444
    ),
    AQUA_SPRING_RIPPLE(
        id = "aqua_spring_ripple",
        displayName = "💧 Aqua Spring",
        shortLabel = "Aqua Drop",
        badge = "💧 Water",
        description = "Crystal-clear water drop ring expands smoothly from tapped keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF22D3EE,
        secondaryHex = 0xFF5EEAD4
    ),
    MAGMA_RUBY_CORE(
        id = "magma_ruby_core",
        displayName = "🌋 Magma Ruby",
        shortLabel = "Ruby Core",
        badge = "🌋 Lava",
        description = "Smoldering ruby-gold embers float smoothly above pressed keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFE11D48,
        secondaryHex = 0xFFFF9E00
    ),
    MINT_ICE_CRYSTAL(
        id = "mint_ice_crystal",
        displayName = "🧊 Mint Ice Crystal",
        shortLabel = "Mint Ice",
        badge = "🧊 Frost",
        description = "Refreshing mint-turquoise frost edges light adjacent keys gently",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFA7F3D0,
        secondaryHex = 0xFF2DD4BF
    ),
    LIGHTNING_SILK_ARC(
        id = "lightning_silk_arc",
        displayName = "🌩️ Storm Silk Arc",
        shortLabel = "Storm Arc",
        badge = "🌩️ Volt",
        description = "Smooth electric sky-cyan cross beam echoes thunder strikes",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_CROSS,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE0E7FF
    ),
    SPRING_PETAL_EMBER(
        id = "spring_petal_ember",
        displayName = "🌸 Sakura Sparks",
        shortLabel = "Sakura FX",
        badge = "🌸 Drift",
        description = "Delicate cherry-blossom pink sparks float upward smoothly",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFF9A8D4,
        secondaryHex = 0xFFFDA4AF
    ),
    OCEAN_PEARL_WAVE(
        id = "ocean_pearl_wave",
        displayName = "🐚 Ocean Pearl",
        shortLabel = "Pearl Wave",
        badge = "🐚 Ocean",
        description = "Serene seafoam-cobalt ring ripples smoothly across dark keys",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF5EEAD4,
        secondaryHex = 0xFF3B82F6
    ),
    COPPER_FORGE_SPARK(
        id = "copper_forge_spark",
        displayName = "⚒️ Copper Forge",
        shortLabel = "Copper",
        badge = "⚒️ Forge",
        description = "Warm molten bronze sparks rise evenly from tactile keystrokes",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.RISING_EMBER,
        primaryHex = 0xFFD97706,
        secondaryHex = 0xFFFDE68A
    ),
    WHITE_STAR_FROST(
        id = "white_star_frost",
        displayName = "🤍 Pure Ice Sheen",
        shortLabel = "Pure Ice",
        badge = "🤍 Frost",
        description = "Minimalist frosted silver-white crystal halo for clean keyboards",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFF8FAFC,
        secondaryHex = 0xFF94A3B8
    ),
    TEAL_PHOENIX_TRAIL(
        id = "teal_phoenix_trail",
        displayName = "🦚 Peacock Flame",
        shortLabel = "Peacock",
        badge = "🦚 Trail",
        description = "Iridescent teal-emerald comet streak flows smoothly while typing",
        category = TouchEffectCategory.PLASMA_ELEMENTAL,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF14B8A6,
        secondaryHex = 0xFF38BDF8
    ),

    // Prism, Luxury Gems & Chrono Smooth Collection (189..208)
    CHAMPAGNE_DIAMOND(
        id = "champagne_diamond",
        displayName = "🥂 Champagne Glint",
        shortLabel = "Champagne",
        badge = "🥂 Luxe",
        description = "Soft ivory-gold diamond glint shimmers on luxury dark keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFDE68A,
        secondaryHex = 0xFFF59E0B
    ),
    AQUAMARINE_PRISM(
        id = "aquamarine_prism",
        displayName = "🩵 Aquamarine Prism",
        shortLabel = "Aquamarine",
        badge = "🩵 Gem",
        description = "Clear aquamarine crystal glint illuminates key corners softly",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF67E8F9,
        secondaryHex = 0xFF2DD4BF
    ),
    ROYAL_TOURMALINE(
        id = "royal_tourmaline",
        displayName = "💖 Tourmaline Orbit",
        shortLabel = "Tourmaline",
        badge = "💖 Gem",
        description = "Watermelon pink-mint crystal ring glides gently around keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFF472B6,
        secondaryHex = 0xFF34D399
    ),
    OBSIDIAN_CROWN(
        id = "obsidian_crown",
        displayName = "👑 Obsidian Crown",
        shortLabel = "Crown Gold",
        badge = "👑 Royal",
        description = "Regal gold-platinum halo gleams smoothly on matte obsidian keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFFD166,
        secondaryHex = 0xFFE2E8F0
    ),
    PEARL_SILK_RIPPLE(
        id = "pearl_silk_ripple",
        displayName = "🤍 Pearl Ripple",
        shortLabel = "Pearl Ring",
        badge = "🤍 Pearl",
        description = "Soft iridescent mother-of-pearl ring expands gracefully on tap",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFF1F5F9,
        secondaryHex = 0xFFF9A8D4
    ),
    TOPAZ_SPARKLE(
        id = "topaz_sparkle",
        displayName = "🔶 Mystic Topaz",
        shortLabel = "Topaz FX",
        badge = "🔶 Gem",
        description = "Honey-cyan mystic topaz glint sparkles evenly along key rims",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFBBF24,
        secondaryHex = 0xFF22D3EE
    ),
    CRYSTAL_PENDULUM(
        id = "crystal_pendulum",
        displayName = "🕰️ Crystal Pendulum",
        shortLabel = "Pendulum",
        badge = "🕰️ Chrono",
        description = "Smooth cyan-violet chrono orbit keeps rhythm with every word",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFC084FC
    ),
    GARNET_SILK_WAVE(
        id = "garnet_silk_wave",
        displayName = "♦️ Garnet Wave",
        shortLabel = "Garnet",
        badge = "♦️ Ruby",
        description = "Deep velvet garnet ripple radiates cleanly across tapped keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFFE11D48,
        secondaryHex = 0xFFFDA4AF
    ),
    JADEITE_HALO(
        id = "jadeite_halo",
        displayName = "🟢 Jadeite Halo",
        shortLabel = "Jadeite",
        badge = "🟢 Luxe",
        description = "Imperial jade orbital gem glow highlights pressed letters",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFFFDE68A
    ),
    MORGANITE_BLUSH(
        id = "morganite_blush",
        displayName = "🌷 Morganite Blush",
        shortLabel = "Morganite",
        badge = "🌷 Blush",
        description = "Soft peach-pink crystal glow cushions every keystroke gently",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFFECDD3,
        secondaryHex = 0xFFF472B6
    ),
    TANZANITE_COMET(
        id = "tanzanite_comet",
        displayName = "🔮 Tanzanite Trail",
        shortLabel = "Tanzanite",
        badge = "🔮 Gem",
        description = "Indigo-violet gemstone ribbon links fast taps smoothly",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.COMET_STREAK,
        primaryHex = 0xFF818CF8,
        secondaryHex = 0xFFD946EF
    ),
    DIAMOND_DEW_FROST(
        id = "diamond_dew_frost",
        displayName = "💧 Diamond Dew",
        shortLabel = "Dew Frost",
        badge = "💧 Pure",
        description = "Clear morning-dew crystal shimmer softly outlines nearby keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.FROST_CRYSTAL,
        primaryHex = 0xFFE0F2FE,
        secondaryHex = 0xFF7DD3FC
    ),
    CHRONO_AMETHYST_PULSE(
        id = "chrono_amethyst_pulse",
        displayName = "💜 Chrono Amethyst",
        shortLabel = "Amethyst FX",
        badge = "💜 Ring",
        description = "Lustrous amethyst-gold ring converges smoothly on every tap",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.GRAVITY_IMPLOSION,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFFFFD166
    ),
    PRISM_AURORA_GLINT(
        id = "prism_aurora_glint",
        displayName = "🌈 Prism Aurora",
        shortLabel = "Prism Aura",
        badge = "🌈 Glint",
        description = "Refined mint-magenta diamond sparkle accents pressed keycaps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFEC4899
    ),
    VELVET_ONYX_EDGE(
        id = "velvet_onyx_edge",
        displayName = "🖤 Velvet Onyx",
        shortLabel = "Onyx Edge",
        badge = "🖤 Minimal",
        description = "Ultra-subtle silver-slate highlight for distraction-free typing",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.GLITCH_PULSE,
        primaryHex = 0xFFCBD5E1,
        secondaryHex = 0xFF64748B
    ),
    SOLSTICE_CHRONO_ORB(
        id = "solstice_chrono_orb",
        displayName = "🌞 Solstice Orb",
        shortLabel = "Solstice",
        badge = "🌞 Orbit",
        description = "Warm sunset gold-coral orbital glow spins gently around taps",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFFFF9E00,
        secondaryHex = 0xFFFB7185
    ),
    CELADON_RIPPLE(
        id = "celadon_ripple",
        displayName = "🍃 Celadon Ripple",
        shortLabel = "Celadon",
        badge = "🍃 Calm",
        description = "Pale ceramic jade shockwave blooms smoothly across dark keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.RADIAL_SHOCKWAVE,
        primaryHex = 0xFF6EE7B7,
        secondaryHex = 0xFF93C5FD
    ),
    RUBELLITE_SYNAPSE(
        id = "rubellite_synapse",
        displayName = "🌺 Rubellite Glow",
        shortLabel = "Rubellite",
        badge = "🌺 Gem",
        description = "Crimson-orchid crystal glow spreads gently to adjacent keys",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.NEURAL_SYNAPSE,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFFE879F9
    ),
    AURIC_BEVEL_GLINT(
        id = "auric_bevel_glint",
        displayName = "✨ Auric Bevel",
        shortLabel = "Auric Gold",
        badge = "✨ Bevel",
        description = "Fine gold-ivory diamond glint graces beveled corners cleanly",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.PRISM_SHATTER,
        primaryHex = 0xFFFFD166,
        secondaryHex = 0xFFFFFBEB
    ),
    SERENITY_MIRROR_ORBIT(
        id = "serenity_mirror_orbit",
        displayName = "🪞 Serenity Mirror",
        shortLabel = "Serenity",
        badge = "🪞 Calm",
        description = "Calm icy-cyan and soft lavender twin orbit completes 200+ FX",
        category = TouchEffectCategory.PRISM_CHRONO,
        visualStyle = TouchEffectVisualStyle.CHRONO_ORBIT,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFFC4B5FD
    ),

    // --- ✨ 70 VIP SPECIAL EFFECTS PACK (7 Categories × 10 Unique Effects, Zero Ads) ---

    // 1. Fire & Flame (10)
    VIP_SE_INFERNO_PLUME(
        id = "vip_se_inferno_plume",
        displayName = "Inferno Plume",
        shortLabel = "Inferno Plume",
        badge = "VIP",
        description = "Roaring orange flame plumes flare upward from the exact touch point across the row.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF5722,
        secondaryHex = 0xFFFFAB00,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CRIMSON_BLAZE(
        id = "vip_se_crimson_blaze",
        displayName = "Crimson Blaze",
        shortLabel = "Crimson Blaze",
        badge = "VIP",
        description = "Intense scarlet flame tongues surge higher across adjacent keys with rapid flicker.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF1744,
        secondaryHex = 0xFFFF9100,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_EMBER_FOUNTAIN(
        id = "vip_se_ember_fountain",
        displayName = "Ember Fountain",
        shortLabel = "Ember Fountain",
        badge = "VIP",
        description = "Glowing charcoal sparks erupt upward in graceful gravity arcs over the keyboard.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF7043,
        secondaryHex = 0xFFFFD54F,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_PHOENIX_SPARKS(
        id = "vip_se_phoenix_sparks",
        displayName = "Phoenix Sparks",
        shortLabel = "Phoenix Sparks",
        badge = "VIP",
        description = "Rose-gold phoenix embers scatter high and shimmer with silky feathered trails.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF4081,
        secondaryHex = 0xFFFFCA28,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_MAGMA_RING(
        id = "vip_se_magma_ring",
        displayName = "Magma Ring",
        shortLabel = "Magma Ring",
        badge = "VIP",
        description = "Cracked molten shock rings expand outward from the touched key and cool gracefully.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF3D00,
        secondaryHex = 0xFFFFB300,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_OBSIDIAN_LAVA(
        id = "vip_se_obsidian_lava",
        displayName = "Obsidian Lava",
        shortLabel = "Obsidian Lava",
        badge = "VIP",
        description = "Deep volcanic magma waves pulse wider with intense ruby-orange rim heat.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFD50000,
        secondaryHex = 0xFFFF6D00,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_DRAGON_BREATH(
        id = "vip_se_dragon_breath",
        displayName = "Dragon Breath",
        shortLabel = "Dragon Breath",
        badge = "VIP",
        description = "Wide sweeping torrent of golden dragon fire rushes left and right across keys.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF6D00,
        secondaryHex = 0xFFFFEA00,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_HELLFIRE_WAVE(
        id = "vip_se_hellfire_wave",
        displayName = "Hellfire Wave",
        shortLabel = "Hellfire Wave",
        badge = "VIP",
        description = "Rolling horizontal inferno ribbons sweep the full keyboard width on every tap.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFE65100,
        secondaryHex = 0xFFFF5252,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_SOLAR_CORONA(
        id = "vip_se_solar_corona",
        displayName = "Solar Corona",
        shortLabel = "Solar Corona",
        badge = "VIP",
        description = "Radiant solar flare rays burst symmetrically around the pressed keycap.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFFB300,
        secondaryHex = 0xFFFFF59D,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_AMBER_FLARE(
        id = "vip_se_amber_flare",
        displayName = "Amber Flare",
        shortLabel = "Amber Flare",
        badge = "VIP",
        description = "Warm golden corona petals bloom briskly with soft shimmering ember motes.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.EMBER_GLOW,
        primaryHex = 0xFFFF9100,
        secondaryHex = 0xFFFFE082,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 2. Lightning & Thunder (10)
    VIP_SE_ZEUS_BOLT(
        id = "vip_se_zeus_bolt",
        displayName = "Zeus Bolt",
        shortLabel = "Zeus Bolt",
        badge = "VIP",
        description = "Jagged high-voltage cyan lightning forks radiate outward from your touch point.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF40C4FF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_AZURE_STRIKE(
        id = "vip_se_azure_strike",
        displayName = "Azure Strike",
        shortLabel = "Azure Strike",
        badge = "VIP",
        description = "Crisp sapphire storm bolts snap diagonally across nearby rows with flash cores.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF2979FF,
        secondaryHex = 0xFF00E5FF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CROSS_ARC(
        id = "vip_se_cross_arc",
        displayName = "Cross Arc",
        shortLabel = "Cross Arc",
        badge = "VIP",
        description = "Live electric arcs crackle down the full row and column through the pressed key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00F0FF,
        secondaryHex = 0xFF84FFFF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_HYPER_VOLTAGE(
        id = "vip_se_hyper_voltage",
        displayName = "Hyper Voltage",
        shortLabel = "Hyper Voltage",
        badge = "VIP",
        description = "Twin violet-cyan plasma arcs snap rapidly across horizontal and vertical axes.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFFD500F9,
        secondaryHex = 0xFF00E5FF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_TESLA_RING(
        id = "vip_se_tesla_ring",
        displayName = "Tesla Ring",
        shortLabel = "Tesla Ring",
        badge = "VIP",
        description = "Crackling serrated electricity rings ripple outward around the touched key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF18FFFF,
        secondaryHex = 0xFF7C4DFF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_VIOLET_COIL(
        id = "vip_se_violet_coil",
        displayName = "Violet Coil",
        shortLabel = "Violet Coil",
        badge = "VIP",
        description = "Charged indigo Tesla rings pulse cleanly across multiple key columns.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF7C4DFF,
        secondaryHex = 0xFFE040FB,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_STORM_FLASH(
        id = "vip_se_storm_flash",
        displayName = "Storm Flash",
        shortLabel = "Storm Flash",
        badge = "VIP",
        description = "Dramatic atmospheric thunder sheet flash accompanied by branching sky bolts.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF80D8FF,
        secondaryHex = 0xFF448AFF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_MONSOON_SURGE(
        id = "vip_se_monsoon_surge",
        displayName = "Monsoon Surge",
        shortLabel = "Monsoon Surge",
        badge = "VIP",
        description = "Rolling blue thunder wash sweeps wide while crisp sparks dance on impact.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00B0FF,
        secondaryHex = 0xFFB3E5FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CHAIN_SPARK(
        id = "vip_se_chain_spark",
        displayName = "Chain Spark",
        shortLabel = "Chain Spark",
        badge = "VIP",
        description = "Chained zig-zag electric micro-sparks leap horizontally from node to node.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFFFFEA00,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_GOLD_THUNDER(
        id = "vip_se_gold_thunder",
        displayName = "Gold Thunder",
        shortLabel = "Gold Thunder",
        badge = "VIP",
        description = "Royal amber chain lightning streaks sharply across the full keyboard width.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFFFFD600,
        secondaryHex = 0xFFFFAB00,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 3. Aurora & Cosmic (10)
    VIP_SE_AURORA_RIBBON(
        id = "vip_se_aurora_ribbon",
        displayName = "Aurora Ribbon",
        shortLabel = "Aurora Ribbon",
        badge = "VIP",
        description = "Silky northern lights ribbon waves glide smoothly across the full keyboard.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFF8B5CF6,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_BOREALIS_SILK(
        id = "vip_se_borealis_silk",
        displayName = "Borealis Silk",
        shortLabel = "Borealis Silk",
        badge = "VIP",
        description = "Luminous emerald-to-violet aurora curtains sweep gracefully from your tap.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF8B5CF6,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_NEBULA_SWIRL(
        id = "vip_se_nebula_swirl",
        displayName = "Nebula Swirl",
        shortLabel = "Nebula Swirl",
        badge = "VIP",
        description = "Deep space violet and magenta spiral arms curl outward around the key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF8B5CF6,
        secondaryHex = 0xFFEC4899,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_COSMIC_SPIRAL(
        id = "vip_se_cosmic_spiral",
        displayName = "Cosmic Spiral",
        shortLabel = "Cosmic Spiral",
        badge = "VIP",
        description = "Multi-arm galaxy vortex spins smoothly with bright stardust nodes.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF6366F1,
        secondaryHex = 0xFF22D3EE,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_METEOR_STREAK(
        id = "vip_se_meteor_streak",
        displayName = "Meteor Streak",
        shortLabel = "Meteor Streak",
        badge = "VIP",
        description = "Diagonal shooting stars blaze across the keyboard through your touch point.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFFC084FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_COMET_SHOWER(
        id = "vip_se_comet_shower",
        displayName = "Comet Shower",
        shortLabel = "Comet Shower",
        badge = "VIP",
        description = "Cascading icy comets streak rapidly across keys leaving luminous dust tails.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE879F9,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_GRAVITY_WELL(
        id = "vip_se_gravity_well",
        displayName = "Gravity Well",
        shortLabel = "Gravity Well",
        badge = "VIP",
        description = "Concentrated orbital rings pull inward toward the pressed key with cosmic pull.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_EVENT_HORIZON(
        id = "vip_se_event_horizon",
        displayName = "Event Horizon",
        shortLabel = "Event Horizon",
        badge = "VIP",
        description = "Tight glowing singularity rings collapse softly into a crisp photon rim.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF4F46E5,
        secondaryHex = 0xFFF43F5E,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_STARBURST_NOVA(
        id = "vip_se_starburst_nova",
        displayName = "Starburst Nova",
        shortLabel = "Starburst Nova",
        badge = "VIP",
        description = "Four-point diamond star flares burst radially with sparkling halo rings.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFFFDE047,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_SUPERNOVA_HALO(
        id = "vip_se_supernova_halo",
        displayName = "Supernova Halo",
        shortLabel = "Supernova Halo",
        badge = "VIP",
        description = "Expanding stellar halo explodes into twinkling starlight across all rows.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFFE879F9,
        secondaryHex = 0xFF67E8F9,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 4. Liquid Glass (10)
    VIP_SE_CRYSTAL_REFRACT(
        id = "vip_se_crystal_refract",
        displayName = "Crystal Refract",
        shortLabel = "Crystal Refract",
        badge = "VIP",
        description = "Liquid glass key depression with crisp glossy diagonal light refraction.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFFE0F2FE,
        secondaryHex = 0xFF7DD3FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_DIAMOND_LENS(
        id = "vip_se_diamond_lens",
        displayName = "Diamond Lens",
        shortLabel = "Diamond Lens",
        badge = "VIP",
        description = "Refractive faceted glass specular band glints cleanly across neighboring keys.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFFF8FAFC,
        secondaryHex = 0xFF818CF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_MERCURY_RIPPLE(
        id = "vip_se_mercury_ripple",
        displayName = "Mercury Ripple",
        shortLabel = "Mercury Ripple",
        badge = "VIP",
        description = "Thick glossy liquid-metal waves swell outward with soft mirror highlights.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFFCBD5E1,
        secondaryHex = 0xFF94A3B8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CHROME_LIQUID(
        id = "vip_se_chrome_liquid",
        displayName = "Chrome Liquid",
        shortLabel = "Chrome Liquid",
        badge = "VIP",
        description = "Fluid icy-silver mercury rings gleam brightly as they expand from the key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFFE2E8F0,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CAUSTIC_PRISM(
        id = "vip_se_caustic_prism",
        displayName = "Caustic Prism",
        shortLabel = "Caustic Prism",
        badge = "VIP",
        description = "Holographic rainbow glass caustic sweep glides across the pressed area.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.HOLO_PRISM,
        primaryHex = 0xFF67E8F9,
        secondaryHex = 0xFFF472B6,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_OPAL_SHEEN(
        id = "vip_se_opal_sheen",
        displayName = "Opal Sheen",
        shortLabel = "Opal Sheen",
        badge = "VIP",
        description = "Soft iridescent pearl-glass reflection flows smoothly across adjacent keys.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.HOLO_PRISM,
        primaryHex = 0xFFFBCFE8,
        secondaryHex = 0xFFA5F3FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_JELLY_WAVE(
        id = "vip_se_jelly_wave",
        displayName = "Jelly Wave",
        shortLabel = "Jelly Wave",
        badge = "VIP",
        description = "Soft elastic jelly squash-and-stretch sends wobbly translucent ripples outward.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.JELLY_FLEX,
        primaryHex = 0xFFF472B6,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_VELVET_GEL(
        id = "vip_se_velvet_gel",
        displayName = "Velvet Gel",
        shortLabel = "Velvet Gel",
        badge = "VIP",
        description = "Plush lavender gel cushion flexes smoothly with glossy spring rebound rings.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.JELLY_FLEX,
        primaryHex = 0xFFC084FC,
        secondaryHex = 0xFFF9A8D4,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_AQUA_SPLASH(
        id = "vip_se_aqua_splash",
        displayName = "Aqua Splash",
        shortLabel = "Aqua Splash",
        badge = "VIP",
        description = "Clear water droplets splash outward in arcs with crisp expanding surface rings.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFA5F3FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_FROST_DROPLET(
        id = "vip_se_frost_droplet",
        displayName = "Frost Droplet",
        shortLabel = "Frost Droplet",
        badge = "VIP",
        description = "Glacial glass beads radiate outward leaving subtle frosted water halos.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFFE0F2FE,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 5. Energy & Plasma (10)
    VIP_SE_PLASMA_VORTEX(
        id = "vip_se_plasma_vortex",
        displayName = "Plasma Vortex",
        shortLabel = "Plasma Vortex",
        badge = "VIP",
        description = "Twisting electric-pink plasma ribbons spiral outward across the keyboard.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.INK_BLOOM,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF7B2FFF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_MAGENTA_CORE(
        id = "vip_se_magenta_core",
        displayName = "Magenta Core",
        shortLabel = "Magenta Core",
        badge = "VIP",
        description = "High-energy neon magenta vortex flares sharply with luminous gold arcs.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.INK_BLOOM,
        primaryHex = 0xFFEC4899,
        secondaryHex = 0xFF00E5FF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_HEX_SHIELD(
        id = "vip_se_hex_shield",
        displayName = "Hex Shield",
        shortLabel = "Hex Shield",
        badge = "VIP",
        description = "Expanding futuristic hexagonal energy grid pulses outward from your finger.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF3B82F6,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_AEGIS_PULSE(
        id = "vip_se_aegis_pulse",
        displayName = "Aegis Pulse",
        shortLabel = "Aegis Pulse",
        badge = "VIP",
        description = "Multi-layer neon honeycomb barrier rings flare across nearby rows cleanly.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF8B5CF6,
        secondaryHex = 0xFF00F5D4,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_BEAM_SWEEP(
        id = "vip_se_beam_sweep",
        displayName = "Beam Sweep",
        shortLabel = "Beam Sweep",
        badge = "VIP",
        description = "Focused laser energy beam sweeps horizontally across the full keyboard width.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.HOLO_PRISM,
        primaryHex = 0xFFFF2A85,
        secondaryHex = 0xFF00E5FF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_PRISM_LASER(
        id = "vip_se_prism_laser",
        displayName = "Prism Laser",
        shortLabel = "Prism Laser",
        badge = "VIP",
        description = "Razor-thin spectrum beams slice left and right from the exact press spot.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.HOLO_PRISM,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFD946EF,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_ORBIT_ATOM(
        id = "vip_se_orbit_atom",
        displayName = "Orbit Atom",
        shortLabel = "Orbit Atom",
        badge = "VIP",
        description = "Elliptical electron orbits spin smoothly around the pressed keycap core.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.MAGNETIC_ORBIT,
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFC084FC,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_QUANTUM_RING(
        id = "vip_se_quantum_ring",
        displayName = "Quantum Ring",
        shortLabel = "Quantum Ring",
        badge = "VIP",
        description = "Synchronized cyan and lime atomic rings whirl swiftly with bright nodes.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.MAGNETIC_ORBIT,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFA855F7,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_SHOCK_PULSE(
        id = "vip_se_shock_pulse",
        displayName = "Shock Pulse",
        shortLabel = "Shock Pulse",
        badge = "VIP",
        description = "Thick concentric sonic energy rings radiate evenly across the keybed.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_KINETIC_BLAST(
        id = "vip_se_kinetic_blast",
        displayName = "Kinetic Blast",
        shortLabel = "Kinetic Blast",
        badge = "VIP",
        description = "Punchy multi-ring shockwave bursts outward with crisp radial energy dashes.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFFFF5E7E,
        secondaryHex = 0xFFFACC15,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 6. Nature & Elements (10)
    VIP_SE_SAKURA_DRIFT(
        id = "vip_se_sakura_drift",
        displayName = "Sakura Drift",
        shortLabel = "Sakura Drift",
        badge = "VIP",
        description = "Delicate cherry blossom petals float gently away from the tapped key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.INK_BLOOM,
        primaryHex = 0xFFF9A8D4,
        secondaryHex = 0xFFF472B6,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_BLOSSOM_BREEZE(
        id = "vip_se_blossom_breeze",
        displayName = "Blossom Breeze",
        shortLabel = "Blossom Breeze",
        badge = "VIP",
        description = "Soft pastel petals sweep sideways on a spring breeze across the rows.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.INK_BLOOM,
        primaryHex = 0xFFFBCFE8,
        secondaryHex = 0xFFFB7185,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_FROST_SHATTER(
        id = "vip_se_frost_shatter",
        displayName = "Frost Shatter",
        shortLabel = "Frost Shatter",
        badge = "VIP",
        description = "Sharp crystalline ice shards burst outward from the pressed key and melt.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFF67E8F9,
        secondaryHex = 0xFFE0F2FE,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_GLACIER_BLOOM(
        id = "vip_se_glacier_bloom",
        displayName = "Glacier Bloom",
        shortLabel = "Glacier Bloom",
        badge = "VIP",
        description = "Geometric snowflake frost branches expand cleanly across neighboring keys.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFFA5F3FC,
        secondaryHex = 0xFF0EA5E9,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_OCEAN_CREST(
        id = "vip_se_ocean_crest",
        displayName = "Ocean Crest",
        shortLabel = "Ocean Crest",
        badge = "VIP",
        description = "Rolling teal ocean wave crests glide smoothly across the keyboard width.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF06B6D4,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CORAL_TIDE(
        id = "vip_se_coral_tide",
        displayName = "Coral Tide",
        shortLabel = "Coral Tide",
        badge = "VIP",
        description = "Layered seafoam wave ribbons wash gently outward with sunlit spray.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF14B8A6,
        secondaryHex = 0xFF67E8F9,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_RAINDROP_RING(
        id = "vip_se_raindrop_ring",
        displayName = "Raindrop Ring",
        shortLabel = "Raindrop Ring",
        badge = "VIP",
        description = "Calm concentric pond ripples shimmer outward like rain on dark glass.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFF7DD3FC,
        secondaryHex = 0xFF60A5FA,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_MIST_POND(
        id = "vip_se_mist_pond",
        displayName = "Mist Pond",
        shortLabel = "Mist Pond",
        badge = "VIP",
        description = "Soft emerald-aqua water rings linger peacefully and dissolve cleanly.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.LIQUID_GLASS_PRESS,
        primaryHex = 0xFF34D399,
        secondaryHex = 0xFF67E8F9,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_EMERALD_LEAF(
        id = "vip_se_emerald_leaf",
        displayName = "Emerald Leaf",
        shortLabel = "Emerald Leaf",
        badge = "VIP",
        description = "Glowing emerald leaves swirl gracefully outward from the touch location.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.MAGNETIC_ORBIT,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF84CC16,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_JADE_WIND(
        id = "vip_se_jade_wind",
        displayName = "Jade Wind",
        shortLabel = "Jade Wind",
        badge = "VIP",
        description = "Crisp jade foliage currents curl softly across keys on each tap.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.MAGNETIC_ORBIT,
        primaryHex = 0xFF34D399,
        secondaryHex = 0xFF2DD4BF,
        isVipEffect = true,
        isSpecialEffect = true
    ),

    // 7. Gaming & Cyber (10)
    VIP_SE_MATRIX_BURST(
        id = "vip_se_matrix_burst",
        displayName = "Matrix Burst",
        shortLabel = "Matrix Burst",
        badge = "VIP",
        description = "Vertical streams of neon green digital bars cascade down from your touch.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.PIXEL_BURST,
        primaryHex = 0xFF00E676,
        secondaryHex = 0xFF69F0AE,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CODE_CASCADE(
        id = "vip_se_code_cascade",
        displayName = "Code Cascade",
        shortLabel = "Code Cascade",
        badge = "VIP",
        description = "Dual-tone emerald and cyan digital rain drops streak across columns.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.PIXEL_BURST,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF06B6D4,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_PIXEL_EXPLOSION(
        id = "vip_se_pixel_explosion",
        displayName = "Pixel Explosion",
        shortLabel = "Pixel Explosion",
        badge = "VIP",
        description = "Crisp retro arcade pixel cubes blast outward and vanish with clean snap.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.PIXEL_BURST,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFFFACC15,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_ARCADE_VOXEL(
        id = "vip_se_arcade_voxel",
        displayName = "Arcade Voxel",
        shortLabel = "Arcade Voxel",
        badge = "VIP",
        description = "Vibrant neon square voxels ricochet energetically across adjacent keys.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.PIXEL_BURST,
        primaryHex = 0xFFA855F7,
        secondaryHex = 0xFFFACC15,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_GLITCH_SLICE(
        id = "vip_se_glitch_slice",
        displayName = "Glitch Slice",
        shortLabel = "Glitch Slice",
        badge = "VIP",
        description = "Chromatic RGB scanline bars glitch horizontally across the active row.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00F0FF,
        secondaryHex = 0xFFFF006E,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CHRONO_ERROR(
        id = "vip_se_chrono_error",
        displayName = "Chrono Error",
        shortLabel = "Chrono Error",
        badge = "VIP",
        description = "High-contrast cyberpunk slice bars jitter across the full width briefly.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF7B2FFF,
        secondaryHex = 0xFF00F5D4,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_RADAR_SWEEP(
        id = "vip_se_radar_sweep",
        displayName = "Radar Sweep",
        shortLabel = "Radar Sweep",
        badge = "VIP",
        description = "Tactical glowing sonar arc sweeps 360 degrees around the touched key.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF34D399,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_SONAR_GRID(
        id = "vip_se_sonar_grid",
        displayName = "Sonar Grid",
        shortLabel = "Sonar Grid",
        badge = "VIP",
        description = "Precision cyan tactical radar beam pings outward over subtle range rings.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.AURORA_RIPPLE,
        primaryHex = 0xFF06B6D4,
        secondaryHex = 0xFF38BDF8,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CROSSHAIR_LOCK(
        id = "vip_se_crosshair_lock",
        displayName = "Crosshair Lock",
        shortLabel = "Crosshair Lock",
        badge = "VIP",
        description = "Snappy esports reticle brackets lock onto your tap with quick radial ticks.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFFF43F5E,
        secondaryHex = 0xFFFACC15,
        isVipEffect = true,
        isSpecialEffect = true
    ),
    VIP_SE_CYBER_TARGET(
        id = "vip_se_cyber_target",
        displayName = "Cyber Target",
        shortLabel = "Cyber Target",
        badge = "VIP",
        description = "Futuristic cyan HUD targeting rings snap tightly around the key touch point.",
        category = TouchEffectCategory.SPECIAL_EFFECTS,
        visualStyle = TouchEffectVisualStyle.ELECTRIC_TRACE,
        primaryHex = 0xFF00F5D4,
        secondaryHex = 0xFF6366F1,
        isVipEffect = true,
        isSpecialEffect = true
    );

    companion object {
        val activeEffects: List<TouchTypingEffect>
            get() = entries
                .filter { it != NONE && !it.isSpecialEffect }
                .distinctBy { Triple(it.visualStyle, it.primaryHex, it.secondaryHex) }

        val specialEffects: List<TouchTypingEffect>
            get() = entries.filter { it.isSpecialEffect }

        fun byCategory(category: TouchEffectCategory): List<TouchTypingEffect> {
            return when (category) {
                TouchEffectCategory.ALL -> activeEffects
                TouchEffectCategory.SPECIAL_EFFECTS -> specialEffects
                else -> activeEffects.filter { it.category == category }
            }
        }

        fun fromSavedName(name: String?): TouchTypingEffect {
            if (name.isNullOrBlank()) return TOUCH_SHOCKWAVE_RING
            return entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) || it.id.equals(name, ignoreCase = true)
            } ?: TOUCH_SHOCKWAVE_RING
        }
    }
}

/**
 * Classic Black (ONLY permanently FREE default) + 20 Next-Gen Ambient Physics RGB Animations.
 * All 20 Ambient Physics Animations are marked VIP (free during the 7-day new-device trial,
 * or unlocked via VIP pass / Firebase `/admin_config/freeThemeIds` / `globalAllFree` / device overrides).
 */
enum class RgbEffect(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val isVipEffect: Boolean = true
) {
    NORMAL_DEFAULT(
        id = "normal_default",
        displayName = "Normal / Classic Black",
        shortLabel = "Classic Black",
        description = "Pure matte-black keys with zero RGB lights — 100% FREE forever & battery friendly",
        isVipEffect = false
    ),
    LIGHTNING_ARC(
        id = "lightning_arc",
        displayName = "⚡ Lightning Arc Chain",
        shortLabel = "Lightning Arc",
        description = "High-voltage electric cyan lightning arcs branching across the key matrix"
    ),
    LIQUID_MERCURY(
        id = "liquid_mercury",
        displayName = "🌊 Liquid Mercury Shockwave",
        shortLabel = "Liquid Mercury",
        description = "Fluid chrome-neon ripples undulating across keys like molten liquid metal"
    ),
    COMET_TRAIL(
        id = "comet_trail",
        displayName = "☄️ Comet Trail",
        shortLabel = "Comet Trail",
        description = "Blazing shooting-star comets streaking diagonally with glowing stardust tails"
    ),
    NEON_LAVA_ORBS(
        id = "neon_lava_orbs",
        displayName = "🌋 Neon Lava Orbs",
        shortLabel = "Lava Orbs",
        description = "Buoyant glowing plasma blobs merging and drifting smoothly like a lava lamp"
    ),
    PHOENIX_EMBER(
        id = "phoenix_ember",
        displayName = "🔥 Phoenix Ember Sparks",
        shortLabel = "Phoenix Ember",
        description = "Rising golden-crimson embers floating upward across dark volcanic keys"
    ),
    DIAMOND_PRISM(
        id = "diamond_prism",
        displayName = "💎 Diamond Prism",
        shortLabel = "Diamond Prism",
        description = "Refracted crystalline rainbow light facets glinting sharply across every key"
    ),
    BLACK_HOLE_GRAVITY(
        id = "black_hole_gravity",
        displayName = "🕳️ Black Hole Gravity",
        shortLabel = "Black Hole",
        description = "Accretion-disk spiral pulling violet-gold energy inward toward a dark singularity"
    ),
    DNA_HELIX(
        id = "dna_helix",
        displayName = "🧬 DNA Helix",
        shortLabel = "DNA Helix",
        description = "Twin intertwined cyan and magenta sine-wave strands pulsing across rows"
    ),
    SUB_ZERO_FROST(
        id = "sub_zero_frost",
        displayName = "❄️ Sub-Zero Frost",
        shortLabel = "Sub-Zero Frost",
        description = "Shimmering arctic glacial waves and crystalline frost glimmers"
    ),
    CYBER_BASS_EQ(
        id = "cyber_bass_eq",
        displayName = "🎵 Cyber Bass Equalizer",
        shortLabel = "Bass EQ",
        description = "Rhythmic multi-band neon equalizer bars bouncing upward from the bottom row"
    ),
    LASER_SPIDER_WEB(
        id = "laser_spider_web",
        displayName = "🕸️ Laser Spider-Web",
        shortLabel = "Laser Web",
        description = "Radial neon laser filaments weaving outward from center in cyber-grid pulses"
    ),
    PLASMA_REACTOR(
        id = "plasma_reactor",
        displayName = "⚛️ Plasma Reactor",
        shortLabel = "Plasma Reactor",
        description = "High-energy fusion core rings expanding and pulsing with electric harmonics"
    ),
    SAKURA_DRIFT(
        id = "sakura_drift",
        displayName = "🌸 Sakura Drift",
        shortLabel = "Sakura Drift",
        description = "Soft neon cherry-blossom petals drifting diagonally in moonlit breeze"
    ),
    NEON_CYBER_SNAKE(
        id = "neon_cyber_snake",
        displayName = "🐍 Neon Cyber Snake",
        shortLabel = "Cyber Snake",
        description = "Luminous arcade light-snake weaving smoothly row by row across the entire deck"
    ),
    CYBERPUNK_FIREWORKS(
        id = "cyberpunk_fireworks",
        displayName = "🎆 Cyberpunk Fireworks",
        shortLabel = "Fireworks",
        description = "Periodic multi-color neon firework bursts blooming in radiant stardust rings"
    ),
    QUANTUM_VORTEX(
        id = "quantum_vortex",
        displayName = "🌀 Quantum Vortex",
        shortLabel = "Quantum Vortex",
        description = "Swirling holographic wormhole spiral warping spectrum energy across every key"
    ),
    HEARTBEAT_ECG(
        id = "heartbeat_ecg",
        displayName = "💓 Heartbeat ECG",
        shortLabel = "Heartbeat ECG",
        description = "Neon rose-cyan ECG pulse wave sweeping left to right with twin heartbeat spikes"
    ),
    MATRIX_RAIN(
        id = "matrix_rain",
        displayName = "💚 Matrix Waterfall",
        shortLabel = "Matrix Fall",
        description = "Digital emerald phosphor streams cascading vertically down key columns"
    ),
    AURORA_FLOW(
        id = "aurora_flow",
        displayName = "🌌 Aurora Ribbon",
        shortLabel = "Aurora Ribbon",
        description = "Northern lights silk ribbons undulating fluidly across the keyboard deck"
    ),
    KATANA_SLASH(
        id = "katana_slash",
        displayName = "⚔️ Katana Slash",
        shortLabel = "Katana Slash",
        description = "Razor-sharp neon blade arcs slicing diagonally with trailing afterglow"
    );

    fun next(): RgbEffect {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        val ambientPhysicsEffects: List<RgbEffect>
            get() = entries.filter { it != NORMAL_DEFAULT }

        /** Clean migration mapper so previously saved effect names never break. */
        fun fromSavedName(name: String?): RgbEffect {
            if (name.isNullOrBlank()) return NORMAL_DEFAULT
            entries.firstOrNull {
                it.name.equals(name, ignoreCase = true) || it.id.equals(name, ignoreCase = true)
            }?.let { return it }
            return when (name.uppercase()) {
                "TOUCH_SPARK" -> NORMAL_DEFAULT
                "RAINBOW_WAVE" -> AURORA_FLOW
                "REACTIVE_RIPPLE" -> LIQUID_MERCURY
                "AI_PLASMA_VORTEX" -> QUANTUM_VORTEX
                "CYBER_BREATHING" -> PLASMA_REACTOR
                "FIREFLY_SPARKS" -> PHOENIX_EMBER
                "STARLIGHT" -> CYBERPUNK_FIREWORKS
                "NEON_HEARTBEAT" -> HEARTBEAT_ECG
                "STATIC_NEON" -> DIAMOND_PRISM
                else -> NORMAL_DEFAULT
            }
        }
    }
}

enum class RgbPalette(
    val displayName: String,
    val colors: List<Color>,
    val isFullSpectrum: Boolean = false
) {
    VICE_CITY_NEON(
        displayName = "Vice City Sunset",
        colors = listOf(
            Color(0xFFFF2A85),
            Color(0xFFFF9E00),
            Color(0xFF00F5D4),
            Color(0xFFB5179E)
        )
    ),
    SPECTRUM_PRISM(
        displayName = "Spectrum Prism",
        colors = listOf(
            Color(0xFFFF2E93),
            Color(0xFF9D4EDD),
            Color(0xFF00E5FF),
            Color(0xFF00F59B),
            Color(0xFFFFD60A),
            Color(0xFFFF5E00)
        ),
        isFullSpectrum = true
    ),
    CYBERPUNK(
        displayName = "Cyberpunk 2077",
        colors = listOf(
            Color(0xFFFF2A85),
            Color(0xFF00F0FF),
            Color(0xFFFFE600),
            Color(0xFFBC13FE)
        )
    ),
    VAPORWAVE(
        displayName = "Vaporwave Sunset",
        colors = listOf(
            Color(0xFF9D4EDD),
            Color(0xFFFF4D6D),
            Color(0xFF00F5D4),
            Color(0xFF560BAD)
        )
    ),
    EMERALD_MATRIX(
        displayName = "Emerald Matrix",
        colors = listOf(
            Color(0xFF00FF66),
            Color(0xFF00D68F),
            Color(0xFF70FFBA),
            Color(0xFF008F4C)
        )
    ),
    SOLAR_FLARE(
        displayName = "Solar Flare",
        colors = listOf(
            Color(0xFFFF5E00),
            Color(0xFFFFB703),
            Color(0xFFE63946),
            Color(0xFFFF8800)
        )
    ),
    ARCTIC_FROST(
        displayName = "Arctic Frost",
        colors = listOf(
            Color(0xFF38BDF8),
            Color(0xFFE0F2FE),
            Color(0xFF3B82F6),
            Color(0xFF22D3EE)
        )
    );

    fun next(): RgbPalette {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class KeycapStyle(
    val displayName: String,
    val description: String
) {
    PUDDING(
        displayName = "Pudding Skirt",
        description = "Opaque matte top with luminous glowing perimeter halo"
    ),
    FLOATING_GLOW(
        displayName = "Floating Glow",
        description = "Obsidian keycaps rimmed with razor-thin RGB underglow"
    ),
    NEON_WIREFRAME(
        displayName = "Neon Wireframe",
        description = "Ultra-dark hollow chassis with crisp glowing outlines"
    ),
    SOLID_MECH(
        displayName = "Solid Sculpted",
        description = "Matte PBT mechanical profile with illuminated top legends"
    )
}

enum class SoundCategory(val displayName: String) {
    ALL("All (50)"),
    MECHANICAL("Mechanical & Computer"),
    GAMING("Gaming & Cyber"),
    PREMIUM("Premium & Stylish"),
    SOFT("Soft & Natural"),
    SPECIAL("Special & Creative")
}

enum class SwitchSoundProfile(
    val id: String,
    val displayName: String,
    val actuationLabel: String,
    val description: String,
    val accentHex: Long,
    val category: SoundCategory
) {
    SILENT(
        id = "silent",
        displayName = "Mute / Off",
        actuationLabel = "0 dB · Sound Off",
        description = "All keyboard typing sounds disabled",
        accentHex = 0xFF8B95B5,
        category = SoundCategory.ALL
    ),

    // Mechanical & Computer (1-10)
    MECHANICAL_BLUE(
        id = "mechanical_blue",
        displayName = "Mechanical Blue",
        actuationLabel = "60g · Clicky Switch",
        description = "Crisp tactile clickbar snap with classic blue-switch feedback",
        accentHex = 0xFF38BDF8,
        category = SoundCategory.MECHANICAL
    ),
    MECHANICAL_RED(
        id = "mechanical_red",
        displayName = "Mechanical Red",
        actuationLabel = "45g · Smooth Linear",
        description = "Clean linear keystroke with warm rounded bottom-out thump",
        accentHex = 0xFFFB7185,
        category = SoundCategory.MECHANICAL
    ),
    MECHANICAL_BROWN(
        id = "mechanical_brown",
        displayName = "Mechanical Brown",
        actuationLabel = "55g · Balanced Tactile",
        description = "Comfortable daily tactile bump with refined mid-tone body",
        accentHex = 0xFFF59E0B,
        category = SoundCategory.MECHANICAL
    ),
    CLASSIC_DESKTOP(
        id = "classic_desktop",
        displayName = "Classic Desktop",
        actuationLabel = "Full-Size · PC Deck",
        description = "Authentic desktop keyboard resonance with balanced key travel",
        accentHex = 0xFF60A5FA,
        category = SoundCategory.MECHANICAL
    ),
    GAMING_MECHANICAL(
        id = "gaming_mechanical",
        displayName = "Gaming Mechanical",
        actuationLabel = "50g · Fast Actuation",
        description = "Punchy competitive mechanical switch built for rapid combos",
        accentHex = 0xFF00E5FF,
        category = SoundCategory.MECHANICAL
    ),
    LAPTOP_PREMIUM(
        id = "laptop_premium",
        displayName = "Laptop Premium",
        actuationLabel = "Low-Travel · Scissor",
        description = "Tight aluminum ultrabook scissor-key snap with minimal decay",
        accentHex = 0xFFCBD5E1,
        category = SoundCategory.MECHANICAL
    ),
    SOFT_MECHANICAL(
        id = "soft_mechanical",
        displayName = "Soft Mechanical",
        actuationLabel = "42g · Dampened",
        description = "Cushioned silicone-dampened mechanical key for quiet focus",
        accentHex = 0xFF6EE7B7,
        category = SoundCategory.MECHANICAL
    ),
    RETRO_KEYBOARD(
        id = "retro_keyboard",
        displayName = "Retro Keyboard",
        actuationLabel = "Vintage · Heavy Clack",
        description = "Warm nostalgic beige-chassis keycap resonance and spring body",
        accentHex = 0xFFD97706,
        category = SoundCategory.MECHANICAL
    ),
    TYPEWRITER_CLASSIC(
        id = "typewriter_classic",
        displayName = "Typewriter Classic",
        actuationLabel = "Steel · Key Lever",
        description = "Distinct mechanical lever strike with crisp metallic return",
        accentHex = 0xFFEAB308,
        category = SoundCategory.MECHANICAL
    ),
    LOW_PROFILE_SWITCH(
        id = "low_profile_switch",
        displayName = "Low Profile Switch",
        actuationLabel = "Slim · Short Stroke",
        description = "Crisp low-profile mechanical tap tuned for sleek speed",
        accentHex = 0xFF93C5FD,
        category = SoundCategory.MECHANICAL
    ),

    // Gaming & Cyber (11-20)
    CYBER_PULSE(
        id = "cyber_pulse",
        displayName = "Cyber Pulse",
        actuationLabel = "Cyber · Optical",
        description = "Clean optical switch click with tight futuristic body decay",
        accentHex = 0xFF00F0FF,
        category = SoundCategory.GAMING
    ),
    NEON_GAMING(
        id = "neon_gaming",
        displayName = "Neon Gaming",
        actuationLabel = "Esports · Crisp",
        description = "Sharp bright tournament keycap hit with snappy top-out",
        accentHex = 0xFFFF2E93,
        category = SoundCategory.GAMING
    ),
    RGB_CLICK(
        id = "rgb_click",
        displayName = "RGB Click",
        actuationLabel = "Bright · Tactile",
        description = "Lively illuminated-deck mechanical click for energetic typing",
        accentHex = 0xFFA855F7,
        category = SoundCategory.GAMING
    ),
    QUANTUM_TAP(
        id = "quantum_tap",
        displayName = "Quantum Tap",
        actuationLabel = "Focused · Resonant",
        description = "Tight harmonic micro-tap engineered for crisp precision",
        accentHex = 0xFF22D3EE,
        category = SoundCategory.GAMING
    ),
    DIGITAL_STRIKE(
        id = "digital_strike",
        displayName = "Digital Strike",
        actuationLabel = "Zero-Lag · Sharp",
        description = "Ultra-short crisp key strike ideal for high-WPM typing",
        accentHex = 0xFF38BDF8,
        category = SoundCategory.GAMING
    ),
    PLASMA_SWITCH(
        id = "plasma_switch",
        displayName = "Plasma Switch",
        actuationLabel = "Hybrid · Deep Snap",
        description = "Layered low-mid chassis punch paired with crisp stem attack",
        accentHex = 0xFFC084FC,
        category = SoundCategory.GAMING
    ),
    ARCADE_CLICK(
        id = "arcade_click",
        displayName = "Arcade Click",
        actuationLabel = "Microswitch · Snap",
        description = "Tactile cabinet microswitch feel balanced for mobile typing",
        accentHex = 0xFFFACC15,
        category = SoundCategory.GAMING
    ),
    CYBERPUNK_TYPE(
        id = "cyberpunk_type",
        displayName = "Cyberpunk Type",
        actuationLabel = "Synth · Heavy",
        description = "Dark industrial keybed thump capped with sharp optical click",
        accentHex = 0xFFF43F5E,
        category = SoundCategory.GAMING
    ),
    PIXEL_GAMING(
        id = "pixel_gaming",
        displayName = "Pixel Gaming",
        actuationLabel = "Compact · Snappy",
        description = "Light fast micro-switch tap suited for rapid handheld play",
        accentHex = 0xFF4ADE80,
        category = SoundCategory.GAMING
    ),
    HYPER_SPEED(
        id = "hyper_speed",
        displayName = "Hyper Speed",
        actuationLabel = "Ultra-Fast · Short",
        description = "Instant featherweight switch click with rapid decay",
        accentHex = 0xFFFB923C,
        category = SoundCategory.GAMING
    ),

    // Premium & Stylish (21-30)
    CRYSTAL_TAP(
        id = "crystal_tap",
        displayName = "Crystal Tap",
        actuationLabel = "Refined · Clear",
        description = "Clean high-clarity crystalline keycap tap with gentle tail",
        accentHex = 0xFF7DD3FC,
        category = SoundCategory.PREMIUM
    ),
    GLASS_TOUCH(
        id = "glass_touch",
        displayName = "Glass Touch",
        actuationLabel = "Sleek · Minimal",
        description = "Crisp tempered-glass tap tuned light for airy typing",
        accentHex = 0xFFE0F2FE,
        category = SoundCategory.PREMIUM
    ),
    LUXURY_CLICK(
        id = "luxury_click",
        displayName = "Luxury Click",
        actuationLabel = "Weighted · Refined",
        description = "Poised precision switch with balanced woody-metallic warmth",
        accentHex = 0xFFFFD166,
        category = SoundCategory.PREMIUM
    ),
    TITANIUM_TAP(
        id = "titanium_tap",
        displayName = "Titanium Tap",
        actuationLabel = "Machined · Crisp",
        description = "Tight machined-metal chassis knock with clean precision snap",
        accentHex = 0xFF94A3B8,
        category = SoundCategory.PREMIUM
    ),
    VELVET_TOUCH(
        id = "velvet_touch",
        displayName = "Velvet Touch",
        actuationLabel = "Plush · Warm",
        description = "Silky soft-matte keystroke with warm cushioned low-end",
        accentHex = 0xFFC4B5FD,
        category = SoundCategory.PREMIUM
    ),
    DIAMOND_CLICK(
        id = "diamond_click",
        displayName = "Diamond Click",
        actuationLabel = "Faceted · Bright",
        description = "Ultra-crisp sparkling upper transient with refined light body",
        accentHex = 0xFFE879F9,
        category = SoundCategory.PREMIUM
    ),
    LIQUID_TAP(
        id = "liquid_tap",
        displayName = "Liquid Tap",
        actuationLabel = "Fluid · Rounded",
        description = "Smooth rounded acoustic drop tap tuned for calm typing",
        accentHex = 0xFF2DD4BF,
        category = SoundCategory.PREMIUM
    ),
    MAGNETIC_CLICK(
        id = "magnetic_click",
        displayName = "Magnetic Click",
        actuationLabel = "Hall-Effect · Snap",
        description = "Tight magnetic-detent click with controlled snappy bottom-out",
        accentHex = 0xFF60A5FA,
        category = SoundCategory.PREMIUM
    ),
    HOLO_TOUCH(
        id = "holo_touch",
        displayName = "Holo Touch",
        actuationLabel = "Airy · Polished",
        description = "Delicate resonant glass-ceramic tap with sleek finish",
        accentHex = 0xFF67E8F9,
        category = SoundCategory.PREMIUM
    ),
    SAPPHIRE_TAP(
        id = "sapphire_tap",
        displayName = "Sapphire Tap",
        actuationLabel = "Crisp · Executive",
        description = "Clean jewel-hard switch tap balancing brightness and warmth",
        accentHex = 0xFF818CF8,
        category = SoundCategory.PREMIUM
    ),

    // Soft & Natural (31-40)
    SOFT_MEMBRANE(
        id = "soft_membrane",
        displayName = "Soft Membrane",
        actuationLabel = "Gentle · Cushioned",
        description = "Relaxed low-volume membrane keypress built for long chats",
        accentHex = 0xFF86EFAC,
        category = SoundCategory.SOFT
    ),
    SILENT_LAPTOP(
        id = "silent_laptop",
        displayName = "Silent Laptop",
        actuationLabel = "Whisper · Slim",
        description = "Discreet featherlight laptop key tick for quiet environments",
        accentHex = 0xFFCBD5E1,
        category = SoundCategory.SOFT
    ),
    GENTLE_TAP(
        id = "gentle_tap",
        displayName = "Gentle Tap",
        actuationLabel = "Soft · Balanced",
        description = "Subtle warm fingertip tap with zero harshness",
        accentHex = 0xFFA7F3D0,
        category = SoundCategory.SOFT
    ),
    CLASSIC_OFFICE(
        id = "classic_office",
        displayName = "Classic Office",
        actuationLabel = "Everyday · Neutral",
        description = "Familiar office keyboard sound calibrated for daily comfort",
        accentHex = 0xFF93C5FD,
        category = SoundCategory.SOFT
    ),
    RUBBER_DOME(
        id = "rubber_dome",
        displayName = "Rubber Dome",
        actuationLabel = "Muted · Tactile",
        description = "Soft silicone dome press with cozy rounded low-mid body",
        accentHex = 0xFFFDE68A,
        category = SoundCategory.SOFT
    ),
    COMPACT_KEYBOARD(
        id = "compact_keyboard",
        displayName = "Compact Keyboard",
        actuationLabel = "Tight · Portable",
        description = "Clean compact wireless keyboard tap with neat decay",
        accentHex = 0xFF7DD3FC,
        category = SoundCategory.SOFT
    ),
    MINIMAL_TOUCH(
        id = "minimal_touch",
        displayName = "Minimal Touch",
        actuationLabel = "Ultra-Subtle · Clean",
        description = "Barely-there tactile micro-tap for effortless flow",
        accentHex = 0xFFE2E8F0,
        category = SoundCategory.SOFT
    ),
    SMOOTH_TYPING(
        id = "smooth_typing",
        displayName = "Smooth Typing",
        actuationLabel = "Silky · Fluid",
        description = "Even, mellow keypress texture designed to prevent fatigue",
        accentHex = 0xFF5EEAD4,
        category = SoundCategory.SOFT
    ),
    QUIET_STUDIO(
        id = "quiet_studio",
        displayName = "Quiet Studio",
        actuationLabel = "Low-dB · Matte",
        description = "Soft studio-muted desk mat keystroke ideal at night",
        accentHex = 0xFFA5B4FC,
        category = SoundCategory.SOFT
    ),
    NATURAL_KEY(
        id = "natural_key",
        displayName = "Natural Key",
        actuationLabel = "Organic · Easy",
        description = "Balanced natural keyboard acoustics without artificial bite",
        accentHex = 0xFF6EE7B7,
        category = SoundCategory.SOFT
    ),

    // Special & Creative (41-50)
    THUNDER_CLICK(
        id = "thunder_click",
        displayName = "Thunder Click",
        actuationLabel = "Bold · Deep Body",
        description = "Deep resonant housing thump topped with crisp switch crack",
        accentHex = 0xFFF59E0B,
        category = SoundCategory.SPECIAL
    ),
    DEEP_BASS_SWITCH(
        id = "deep_bass_switch",
        displayName = "Deep Bass Switch",
        actuationLabel = "Thock · Warm Low",
        description = "Rich low-tuned gasket-mount thock with smooth muted attack",
        accentHex = 0xFF8B5CF6,
        category = SoundCategory.SPECIAL
    ),
    RETRO_ARCADE_PRO(
        id = "retro_arcade_pro",
        displayName = "Retro Arcade Pro",
        actuationLabel = "Tactile · Vintage",
        description = "Crisp classic cabinet button snap refined for fast typing",
        accentHex = 0xFFFB7185,
        category = SoundCategory.SPECIAL
    ),
    SCIFI_CONSOLE(
        id = "scifi_console",
        displayName = "Sci-Fi Console",
        actuationLabel = "Command · Crisp",
        description = "Tactile futuristic deck switch with clean harmonic cavity",
        accentHex = 0xFF22D3EE,
        category = SoundCategory.SPECIAL
    ),
    TURBO_MECHANICAL(
        id = "turbo_mechanical",
        displayName = "Turbo Mechanical",
        actuationLabel = "Rapid · Punchy",
        description = "High-energy tight mechanical click tuned for blazing speed",
        accentHex = 0xFFEF4444,
        category = SoundCategory.SPECIAL
    ),
    RAINBOW_PULSE(
        id = "rainbow_pulse",
        displayName = "Rainbow Pulse",
        actuationLabel = "Vibrant · Crisp",
        description = "Balanced bright-warm acoustic snap crafted for colorful rigs",
        accentHex = 0xFFF472B6,
        category = SoundCategory.SPECIAL
    ),
    ELECTRO_SWITCH(
        id = "electro_switch",
        displayName = "Electro Switch",
        actuationLabel = "Capacitive · Tight",
        description = "Distinct electro-tactile impulse with crisp mid-range focus",
        accentHex = 0xFF00E5FF,
        category = SoundCategory.SPECIAL
    ),
    FUTURE_TECH(
        id = "future_tech",
        displayName = "Future Tech",
        actuationLabel = "Sleek · Precision",
        description = "Polished next-gen tactile tap with crystalline mechanical snap",
        accentHex = 0xFF34D399,
        category = SoundCategory.SPECIAL
    ),
    PRO_GAMER_CLICK(
        id = "pro_gamer_click",
        displayName = "Pro Gamer Click",
        actuationLabel = "Tournament · Sharp",
        description = "Crisp zero-mush esports switch tailored for rapid precision",
        accentHex = 0xFFFF2A85,
        category = SoundCategory.SPECIAL
    ),
    ZARA_SIGNATURE(
        id = "zara_signature",
        displayName = "Zara Signature",
        actuationLabel = "Custom · Flagship",
        description = "Signature balanced thock-and-snap engineered for Zara Keyboard",
        accentHex = 0xFF00F5D4,
        category = SoundCategory.SPECIAL
    );

    val normalAssetPath: String get() = "sounds/${id}_normal.wav"
    val spaceAssetPath: String get() = "sounds/${id}_space.wav"
    val enterAssetPath: String get() = "sounds/${id}_enter.wav"
    val modifierAssetPath: String get() = "sounds/${id}_mod.wav"

    companion object {
        val DEFAULT_PROFILE: SwitchSoundProfile = SILENT
        val DEFAULT_ENABLED_PROFILE: SwitchSoundProfile = MECHANICAL_BROWN

        val playableEntries: List<SwitchSoundProfile>
            get() = entries.filter { it != SILENT }

        fun fromSavedName(raw: String?): SwitchSoundProfile {
            if (raw.isNullOrBlank()) return DEFAULT_PROFILE
            return entries.firstOrNull { it.name == raw || it.id.equals(raw, ignoreCase = true) }
                ?: DEFAULT_PROFILE
        }
    }
}

enum class KeyboardHeightPreset(
    val displayName: String,
    val rowHeightDp: Int
) {
    COMPACT("Compact", 40),
    STANDARD("Standard", 45),
    TALL("Tall", 50)
}

enum class KeyboardLanguage(
    val localeTag: String,
    val displayName: String,
    val shortBadge: String,
    val spacebarLabel: String
) {
    ENGLISH(
        localeTag = "en_US",
        displayName = "English (QWERTY)",
        shortBadge = "EN",
        spacebarLabel = "ENGLISH · Zara Keyboard"
    ),
    BENGALI(
        localeTag = "bn_BD",
        displayName = "বাংলা (Bengali)",
        shortBadge = "বাং",
        spacebarLabel = "বাংলা · Zara Keyboard"
    );

    fun toggle(): KeyboardLanguage = when (this) {
        ENGLISH -> BENGALI
        BENGALI -> ENGLISH
    }

    companion object {
        fun fromLocale(locale: String?): KeyboardLanguage {
            return if (locale != null && locale.lowercase().startsWith("bn")) {
                BENGALI
            } else {
                ENGLISH
            }
        }
    }
}

enum class EmojiSkinTone(
    val id: String,
    val label: String,
    val modifier: String,
    val sampleHand: String
) {
    DEFAULT("default", "Default", "", "\uD83D\uDC4B"),
    LIGHT("light", "Light", "\uD83C\uDFFB", "\uD83D\uDC4B\uD83C\uDFFB"),
    MEDIUM_LIGHT("medium_light", "Med-Light", "\uD83C\uDFFC", "\uD83D\uDC4B\uD83C\uDFFC"),
    MEDIUM("medium", "Medium", "\uD83C\uDFFD", "\uD83D\uDC4B\uD83C\uDFFD"),
    MEDIUM_DARK("medium_dark", "Med-Dark", "\uD83C\uDFFE", "\uD83D\uDC4B\uD83C\uDFFE"),
    DARK("dark", "Dark", "\uD83C\uDFFF", "\uD83D\uDC4B\uD83C\uDFFF");

    companion object {
        fun fromSavedName(raw: String?): EmojiSkinTone {
            if (raw.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.name == raw || it.id == raw } ?: DEFAULT
        }
    }
}

@Immutable
data class KeyboardSettings(
    val language: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val activeLanguageId: String = LanguageCatalog.ENGLISH_ID,
    val enabledLanguageIds: List<String> = listOf(LanguageCatalog.ENGLISH_ID),
    val effect: RgbEffect = RgbEffect.NORMAL_DEFAULT,
    val touchEffect: TouchTypingEffect = TouchTypingEffect.TOUCH_SHOCKWAVE_RING,
    val palette: RgbPalette = RgbPalette.VICE_CITY_NEON,
    val keycapStyle: KeycapStyle = KeycapStyle.PUDDING,
    val switchSound: SwitchSoundProfile = SwitchSoundProfile.DEFAULT_PROFILE,
    val soundVolumePercent: Float = 75f,
    val muteSoundOnDelete: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val glowIntensity: Float = 0.90f,
    val keyCornerRadiusDp: Float = 6f,
    val showKeyBorders: Boolean = true,
    val illuminatedLegends: Boolean = true,
    val chassisAura: Boolean = true,
    val hapticEnabled: Boolean = false,
    val hapticStrength: Float = 0.45f,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.STANDARD,
    val showNumberRow: Boolean = false,
    val showToolbar: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val smartSuggestionsEnabled: Boolean = true,
    val personalLearningEnabled: Boolean = true,
    val englishFontId: String = "en_normal",
    val bengaliFontId: String = "bn_normal",
    val emojiSkinTone: EmojiSkinTone = EmojiSkinTone.DEFAULT,
    val showEmojiRecents: Boolean = true,
    val showEmojiFrequent: Boolean = true,
    val voiceAutoPunctuation: Boolean = true,
    val voiceContinuousLockEnabled: Boolean = true
)

@Immutable
data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)
