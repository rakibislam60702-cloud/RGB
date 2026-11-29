package com.example.engine

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.KeyboardSettings
import java.util.concurrent.ConcurrentHashMap

/**
 * Clean Unicode Stylish Font transformer (`Aa`) for English characters.
 * Bengali, Hindi, numbers, punctuation, and emojis pass through untouched so native scripts stay pure.
 */
enum class StylishFontStyle(
    val id: String,
    val label: String,
    val preview: String
) {
    NORMAL("normal", "Normal", "Aa"),
    BOLD("bold", "𝐁𝐨𝐥𝐝", "𝐀𝐚"),
    ITALIC("italic", "𝐼𝑡𝑎𝑙𝑖𝑐", "𝐴𝑎"),
    BOLD_ITALIC("bold_italic", "𝑩𝒐𝒍𝒅 𝑰𝒕𝒂𝒍𝒊𝒄", "𝑨𝒂"),
    SCRIPT("script", "𝓢𝓬𝓻𝓲𝓹𝓽", "𝓐𝓪"),
    DOUBLE_STRUCK("double_struck", "𝔻𝕠𝕦𝕓𝕝𝕖", "𝔸𝕒"),
    MONOSPACE("monospace", "𝙼𝚘𝚗𝚘", "𝙰𝚊"),
    CIRCLED("circled", "Ⓒⓘⓡⓒⓛⓔ", "Ⓐⓐ"),
    BOLD_SANS("bold_sans", "𝗦𝗮𝗻𝘀 𝗕𝗼𝗹𝗱", "𝗔𝗮"),
    SANS_ITALIC("sans_italic", "𝘚𝘢𝘯𝘴 𝘐𝘵𝘢𝘭𝘪𝘤", "𝘈𝘢"),
    SANS_BOLD_ITALIC("sans_bold_italic", "𝙎𝙖𝙣𝙨 𝘽𝙤𝙡𝙙", "𝘼𝙖"),
    FRAKTUR("fraktur", "𝔉𝔯𝔞𝔨𝔱𝔲𝔯", "𝔄𝔞"),
    BOLD_FRAKTUR("bold_fraktur", "𝕲𝖔𝖙𝖍𝖎𝖈", "𝕬𝖆"),
    SMALL_CAPS("small_caps", "Sᴍᴀʟʟ Cᴀᴘs", "Aᴀ"),
    FULLWIDTH("fullwidth", "Ｆｕｌｌｗｉｄｔｈ", "Ａａ"),
    DARK_CIRCLED("dark_circled", "🅓🅐🅡🅚", "🅐🅐"),
    SQUARED("squared", "🅂🅀🅄🄰🅁🄴", "🄰🄰"),
    NEGATIVE_SQUARED("neg_squared", "🅱🅻🅾🅲🅺", "🅰🅰"),
    PARENTHESIZED("parenthesized", "⒫⒜⒭⒠⒩", "⒜⒝"),
    UNDERLINE("underline", "U̲n̲d̲e̲r̲l̲i̲n̲e̲", "A̲a̲"),
    DOUBLE_UNDERLINE("double_underline", "D̳o̳u̳b̳l̳e̳", "A̳a̳"),
    STRIKETHROUGH("strikethrough", "S̶t̶r̶i̶k̶e̶", "A̶a̶"),
    SLASHED("slashed", "S̸l̸a̸s̸h̸", "A̸a̸")
}

enum class FontLanguageMode {
    ENGLISH,
    BENGALI
}

@Immutable
data class KeyboardFontOption(
    val id: String,
    val languageMode: FontLanguageMode,
    val label: String,
    val previewSample: String,
    val categoryBadge: String,
    @FontRes val fontResId: Int? = null,
    val isBoldWeight: Boolean = false,
    val skewX: Float = 0f,
    val letterSpacingEm: Float = 0f,
    val unicodeStyle: StylishFontStyle = StylishFontStyle.NORMAL,
    val prefix: String = "",
    val suffix: String = ""
)

object StylishFontEngine {

    private val scriptUpper = arrayOf(
        "𝓐", "𝓑", "𝓒", "𝓓", "𝓔", "𝓕", "𝓖", "𝓗", "𝓘", "𝓙", "𝓚", "𝓛", "𝓜",
        "𝓝", "𝓞", "𝓟", "𝓠", "𝓡", "𝓢", "𝓣", "𝓤", "𝓥", "𝓦", "𝓧", "𝓨", "𝓩"
    )
    private val scriptLower = arrayOf(
        "𝓪", "𝓫", "𝓬", "𝓭", "𝓮", "𝓯", "𝓰", "𝓱", "𝓲", "𝓳", "𝓴", "𝓵", "𝓶",
        "𝓷", "𝓸", "𝓹", "𝓺", "𝓻", "𝓼", "𝓽", "𝓾", "𝓿", "𝔀", "𝔁", "𝔂", "𝔃"
    )
    private val doubleUpper = arrayOf(
        "𝔸", "𝔹", "ℂ", "𝔻", "𝔼", "𝔽", "𝔾", "ℍ", "𝕀", "𝕁", "𝕂", "𝕃", "𝕄",
        "ℕ", "𝕆", "ℙ", "ℚ", "ℝ", "𝕊", "𝕋", "𝕌", "𝕍", "𝕎", "𝕏", "𝕐", "ℤ"
    )
    private val doubleLower = arrayOf(
        "𝕒", "𝕓", "𝕔", "𝕕", "𝕖", "𝕗", "𝕘", "𝕙", "𝕚", "𝕛", "𝕜", "𝕝", "𝕞",
        "𝕟", "𝕠", "𝕡", "𝕢", "𝕣", "𝕤", "𝕥", "𝕦", "𝕧", "𝕨", "𝕩", "𝕪", "𝕫"
    )
    private val frakturUpper = arrayOf(
        "𝔄", "𝔅", "ℭ", "𝔇", "𝔈", "𝔉", "𝔊", "ℌ", "ℑ", "𝔍", "𝔎", "𝔏", "𝔐",
        "𝔑", "𝔒", "𝔓", "𝔔", "ℜ", "𝔖", "𝔗", "𝔘", "𝔙", "𝔚", "𝔛", "𝔜", "ℨ"
    )
    private val smallCapsLower = arrayOf(
        "ᴀ", "ʙ", "ᴄ", "ᴅ", "ᴇ", "ꜰ", "ɢ", "ʜ", "ɪ", "ᴊ", "ᴋ", "ʟ", "ᴍ",
        "ɴ", "ᴏ", "ᴘ", "ǫ", "ʀ", "s", "ᴛ", "ᴜ", "ᴠ", "ᴡ", "x", "ʏ", "ᴢ"
    )

    val ENGLISH_FONTS: List<KeyboardFontOption> = listOf(
        KeyboardFontOption("en_normal", FontLanguageMode.ENGLISH, "Normal Classic", "Aa Classic", "Default", R.font.plus_jakarta_sans),
        KeyboardFontOption("en_jakarta_bold", FontLanguageMode.ENGLISH, "Jakarta Bold", "Modern Pro", "Geometric", R.font.plus_jakarta_sans, isBoldWeight = true),
        KeyboardFontOption("en_space_grotesk", FontLanguageMode.ENGLISH, "Space Tech", "Cyber Deck", "Tech", R.font.space_grotesk),
        KeyboardFontOption("en_space_bold", FontLanguageMode.ENGLISH, "Space Heavy", "Future Key", "Tech", R.font.space_grotesk, isBoldWeight = true, letterSpacingEm = 0.04f),
        KeyboardFontOption("en_orbitron", FontLanguageMode.ENGLISH, "Orbitron Neon", "PRO RGB", "Futuristic", R.font.orbitron, isBoldWeight = true, letterSpacingEm = 0.05f),
        KeyboardFontOption("en_audiowide", FontLanguageMode.ENGLISH, "Audiowide", "Gamer Vibe", "Display", R.font.audiowide, letterSpacingEm = 0.04f),
        KeyboardFontOption("en_bebas", FontLanguageMode.ENGLISH, "Bebas Poster", "ULTRA BOLD", "Display", R.font.bebas_neue, isBoldWeight = true, letterSpacingEm = 0.06f),
        KeyboardFontOption("en_righteous", FontLanguageMode.ENGLISH, "Righteous", "Neon Pop", "Retro", R.font.righteous),
        KeyboardFontOption("en_cinzel", FontLanguageMode.ENGLISH, "Cinzel Royal", "Luxury Gold", "Serif", R.font.cinzel, isBoldWeight = true, letterSpacingEm = 0.05f),
        KeyboardFontOption("en_playfair", FontLanguageMode.ENGLISH, "Playfair Editorial", "Royal Serif", "Serif", R.font.playfair_display),
        KeyboardFontOption("en_playfair_italic", FontLanguageMode.ENGLISH, "Playfair Italic", "Soft Vogue", "Calligraphic", R.font.playfair_display, skewX = -0.22f),
        KeyboardFontOption("en_dancing", FontLanguageMode.ENGLISH, "Dancing Script", "Sweet Note", "Script", R.font.dancing_script),
        KeyboardFontOption("en_pacifico", FontLanguageMode.ENGLISH, "Pacifico Brush", "Ocean Wave", "Calligraphic", R.font.pacifico),
        KeyboardFontOption("en_lobster", FontLanguageMode.ENGLISH, "Lobster Retro", "Studio Vibe", "Calligraphic", R.font.lobster),
        KeyboardFontOption("en_caveat", FontLanguageMode.ENGLISH, "Caveat Hand", "Handwritten", "Hand", R.font.caveat, isBoldWeight = true),
        KeyboardFontOption("en_fredoka", FontLanguageMode.ENGLISH, "Fredoka Bubble", "Cute Round", "Rounded", R.font.fredoka, isBoldWeight = true),
        KeyboardFontOption("en_comfortaa", FontLanguageMode.ENGLISH, "Comfortaa Soft", "Airy Clean", "Rounded", R.font.comfortaa),
        KeyboardFontOption("en_jetbrains", FontLanguageMode.ENGLISH, "JetBrains Mono", "code_rgb()", "Mono", R.font.jetbrains_mono),
        KeyboardFontOption("en_jetbrains_bold", FontLanguageMode.ENGLISH, "Code Terminal", "VIP_KEY", "Mono", R.font.jetbrains_mono, isBoldWeight = true, letterSpacingEm = 0.03f),
        KeyboardFontOption("en_unicode_bold", FontLanguageMode.ENGLISH, "Serif Bold", "𝐁𝐨𝐥𝐝 𝐒𝐭𝐲𝐥𝐞", "Unicode", unicodeStyle = StylishFontStyle.BOLD),
        KeyboardFontOption("en_unicode_italic", FontLanguageMode.ENGLISH, "Serif Italic", "𝐼𝑡𝑎𝑙𝑖𝑐 𝐹𝑙𝑜𝑤", "Unicode", unicodeStyle = StylishFontStyle.ITALIC),
        KeyboardFontOption("en_unicode_bold_italic", FontLanguageMode.ENGLISH, "Bold Italic", "𝑩𝒐𝒍𝒅 𝑰𝒕𝒂𝒍𝒊𝒄", "Unicode", unicodeStyle = StylishFontStyle.BOLD_ITALIC),
        KeyboardFontOption("en_unicode_script", FontLanguageMode.ENGLISH, "Royal Script", "𝓢𝓬𝓻𝓲𝓹𝓽 𝓐𝓻𝓽", "Unicode", unicodeStyle = StylishFontStyle.SCRIPT),
        KeyboardFontOption("en_unicode_double", FontLanguageMode.ENGLISH, "Double Struck", "𝔻𝕠𝕦𝕓𝕝𝕖 𝔸𝕒", "Unicode", unicodeStyle = StylishFontStyle.DOUBLE_STRUCK),
        KeyboardFontOption("en_unicode_mono", FontLanguageMode.ENGLISH, "Typewriter", "𝙼𝚘𝚗𝚘 𝚃𝚢𝚙𝚎", "Unicode", unicodeStyle = StylishFontStyle.MONOSPACE),
        KeyboardFontOption("en_unicode_bold_sans", FontLanguageMode.ENGLISH, "Sans Bold", "𝗦𝗮𝗻𝘀 𝗕𝗼𝗹𝗱", "Unicode", unicodeStyle = StylishFontStyle.BOLD_SANS),
        KeyboardFontOption("en_unicode_sans_italic", FontLanguageMode.ENGLISH, "Sans Slant", "𝘚𝘢𝘯𝘴 𝘐𝘵𝘢𝘭𝘪𝘤", "Unicode", unicodeStyle = StylishFontStyle.SANS_ITALIC),
        KeyboardFontOption("en_unicode_sans_bi", FontLanguageMode.ENGLISH, "Turbo Italic", "𝙎𝙖𝙣𝙨 𝘽𝙤𝙡𝙙", "Unicode", unicodeStyle = StylishFontStyle.SANS_BOLD_ITALIC),
        KeyboardFontOption("en_unicode_fraktur", FontLanguageMode.ENGLISH, "Old Fraktur", "𝔉𝔯𝔞𝔨𝔱𝔲𝔯", "Unicode", unicodeStyle = StylishFontStyle.FRAKTUR),
        KeyboardFontOption("en_unicode_gothic", FontLanguageMode.ENGLISH, "Dark Gothic", "𝕲𝖔𝖙𝖍𝖎𝖈 𝕬𝖆", "Unicode", unicodeStyle = StylishFontStyle.BOLD_FRAKTUR),
        KeyboardFontOption("en_unicode_small_caps", FontLanguageMode.ENGLISH, "Small Caps", "Sᴍᴀʟʟ Cᴀᴘs", "Unicode", unicodeStyle = StylishFontStyle.SMALL_CAPS),
        KeyboardFontOption("en_unicode_fullwidth", FontLanguageMode.ENGLISH, "Vaporwave", "Ｆｕｌｌｗｉｄｔｈ", "Unicode", unicodeStyle = StylishFontStyle.FULLWIDTH),
        KeyboardFontOption("en_unicode_circled", FontLanguageMode.ENGLISH, "Bubble Circle", "Ⓒⓘⓡⓒⓛⓔ", "Unicode", unicodeStyle = StylishFontStyle.CIRCLED),
        KeyboardFontOption("en_unicode_dark_circled", FontLanguageMode.ENGLISH, "Dark Bubble", "🅓🅐🅡🅚 🅐🅐", "Unicode", unicodeStyle = StylishFontStyle.DARK_CIRCLED),
        KeyboardFontOption("en_unicode_squared", FontLanguageMode.ENGLISH, "Square Box", "🅂🅀🅄🄰🅁🄴", "Unicode", unicodeStyle = StylishFontStyle.SQUARED),
        KeyboardFontOption("en_unicode_underline", FontLanguageMode.ENGLISH, "Underline Ink", "U̲n̲d̲e̲r̲l̲i̲n̲e̲", "Unicode", unicodeStyle = StylishFontStyle.UNDERLINE)
    )

    val BENGALI_FONTS: List<KeyboardFontOption> = listOf(
        KeyboardFontOption("bn_normal", FontLanguageMode.BENGALI, "সাধারণ বাংলা", "আমার সোনার বাংলা", "Default", R.font.noto_sans_bengali),
        KeyboardFontOption("bn_noto_bold", FontLanguageMode.BENGALI, "বোল্ড ক্লাসিক", "উজ্জ্বল বাংলা টেক্সট", "Bold", R.font.noto_sans_bengali, isBoldWeight = true),
        KeyboardFontOption("bn_noto_italic", FontLanguageMode.BENGALI, "বাঁকা শৈলী", "নন্দিত বাংলা ছন্দ", "Slant", R.font.noto_sans_bengali, skewX = -0.22f),
        KeyboardFontOption("bn_hind_clean", FontLanguageMode.BENGALI, "হিন্দ শিলিগুড়ি", "সুরম্য আধুনিক বাংলা", "Modern", R.font.hind_siliguri),
        KeyboardFontOption("bn_hind_bold", FontLanguageMode.BENGALI, "শিলিগুড়ি হেভি", "দৃঢ় স্পষ্ট অক্ষর", "Display", R.font.hind_siliguri, isBoldWeight = true),
        KeyboardFontOption("bn_hind_wide", FontLanguageMode.BENGALI, "প্রশস্ত জ্যামিতিক", "সাদা কালো জাদু", "Geometric", R.font.hind_siliguri, letterSpacingEm = 0.08f),
        KeyboardFontOption("bn_baloo_soft", FontLanguageMode.BENGALI, "বালু রাউন্ড", "মিষ্টি গোল অক্ষর", "Rounded", R.font.baloo_da_2),
        KeyboardFontOption("bn_baloo_bold", FontLanguageMode.BENGALI, "বালু পপ বোল্ড", "রঙিন উৎসব লেখা", "Bold Display", R.font.baloo_da_2, isBoldWeight = true),
        KeyboardFontOption("bn_baloo_slant", FontLanguageMode.BENGALI, "বালু ফ্লো", "সাবলীল বাঁকা লেখা", "Flow", R.font.baloo_da_2, isBoldWeight = true, skewX = -0.20f),
        KeyboardFontOption("bn_galada_calligraphy", FontLanguageMode.BENGALI, "গালাদা ক্যালিগ্রাফি", "ভালোবাসার কাব্য", "Calligraphic", R.font.galada),
        KeyboardFontOption("bn_galada_gold", FontLanguageMode.BENGALI, "রয়েল গালাদা", "মনের মাধুরী", "Expressive", R.font.galada, isBoldWeight = true, letterSpacingEm = 0.03f),
        KeyboardFontOption("bn_galada_italic", FontLanguageMode.BENGALI, "স্বপ্নীল তুলি", "নীরব কবিতার সুর", "Brush", R.font.galada, skewX = -0.18f),
        KeyboardFontOption("bn_atma_hand", FontLanguageMode.BENGALI, "আত্মা হ্যান্ডরাইটিং", "হাতের লেখার মায়া", "Handwritten", R.font.atma),
        KeyboardFontOption("bn_atma_bold", FontLanguageMode.BENGALI, "আত্মা স্টোরি", "রঙিন গল্পের খাতা", "Playful", R.font.atma, isBoldWeight = true),
        KeyboardFontOption("bn_atma_slant", FontLanguageMode.BENGALI, "আত্মা স্কেচ", "মুক্ত মনের চিঠি", "Handwritten", R.font.atma, skewX = -0.20f),
        KeyboardFontOption("bn_tiro_editorial", FontLanguageMode.BENGALI, "তিরো সাহিত্য", "সাহিত্যিক শৈলী", "Serif", R.font.tiro_bangla),
        KeyboardFontOption("bn_tiro_italic", FontLanguageMode.BENGALI, "তিরো কাব্য ইটালিক", "কবিতার ছন্দময় পঙক্তি", "Serif Italic", R.font.tiro_bangla, skewX = -0.22f),
        KeyboardFontOption("bn_tiro_bold", FontLanguageMode.BENGALI, "তিরো বোল্ড শিরোনাম", "গৌরবময় ইতিহাস", "Serif Bold", R.font.tiro_bangla, isBoldWeight = true),
        KeyboardFontOption("bn_serif_classic", FontLanguageMode.BENGALI, "নোটো সেরিফ", "ঐতিহ্যবাহী বাংলা", "Classic Serif", R.font.noto_serif_bengali),
        KeyboardFontOption("bn_serif_heavy", FontLanguageMode.BENGALI, "সেরিফ মহারাজ", "রাজকীয় আমেজ", "Royal Serif", R.font.noto_serif_bengali, isBoldWeight = true),
        KeyboardFontOption("bn_serif_slant", FontLanguageMode.BENGALI, "সেরিফ ক্যালিগ্রাফ", "চিরন্তন সুরের ভাঁজ", "Calligraphic", R.font.noto_serif_bengali, isBoldWeight = true, skewX = -0.20f),
        KeyboardFontOption("bn_mina_clean", FontLanguageMode.BENGALI, "মিনা মিনিমাল", "পরিচ্ছন্ন সহজ পাঠ", "Minimal", R.font.mina),
        KeyboardFontOption("bn_mina_bold", FontLanguageMode.BENGALI, "মিনা স্টুডিও বোল্ড", "স্মার্ট টাইপোগ্রাফি", "Geometric", R.font.mina, isBoldWeight = true),
        KeyboardFontOption("bn_anek_modern", FontLanguageMode.BENGALI, "অনেক বাংলা প্রো", "ডিজিটাল ফ্ল্যাগশিপ", "Modern Pro", R.font.anek_bangla),
        KeyboardFontOption("bn_anek_bold", FontLanguageMode.BENGALI, "অনেক ডিসপ্লে", "ঝকঝকে হেডলাইন", "Bold Display", R.font.anek_bangla, isBoldWeight = true, letterSpacingEm = 0.04f),
        KeyboardFontOption("bn_anek_wide", FontLanguageMode.BENGALI, "অনেক স্পেসড", "প্রিমিয়াম বিরতি", "Wide", R.font.anek_bangla, letterSpacingEm = 0.10f),
        KeyboardFontOption("bn_quote_galada", FontLanguageMode.BENGALI, "❝ কাব্য উদ্ধৃতি ❞", "ভালোবাসা চিরন্তন", "Caption", R.font.galada, prefix = "❝ ", suffix = " ❞"),
        KeyboardFontOption("bn_flower_atma", FontLanguageMode.BENGALI, "✿ পুষ্প মায়া ✿", "সুন্দর সকাল হোক", "Caption", R.font.atma, prefix = "✿ ", suffix = " ✿"),
        KeyboardFontOption("bn_sparkle_baloo", FontLanguageMode.BENGALI, "✨ তারকা উজ্জ্বল ✨", "স্বপ্ন ছুঁয়ে দাও", "Caption", R.font.baloo_da_2, isBoldWeight = true, prefix = "✨ ", suffix = " ✨"),
        KeyboardFontOption("bn_royal_serif_frame", FontLanguageMode.BENGALI, "༺ রাজকীয় বাংলা ༻", "গর্বের মাতৃভাষা", "Royal", R.font.noto_serif_bengali, isBoldWeight = true, prefix = "༺ ", suffix = " ༻"),
        KeyboardFontOption("bn_star_hind", FontLanguageMode.BENGALI, "✦ নক্ষত্র ধারা ✦", "নতুন দিনের আলো", "Caption", R.font.hind_siliguri, isBoldWeight = true, prefix = "✦ ", suffix = " ✦"),
        KeyboardFontOption("bn_bracket_anek", FontLanguageMode.BENGALI, "【 আধুনিক ফ্রেম 】", "প্রো আরজিবি স্টাইল", "Modern", R.font.anek_bangla, isBoldWeight = true, prefix = "【 ", suffix = " 】"),
        KeyboardFontOption("bn_heart_tiro", FontLanguageMode.BENGALI, "ღ হৃদয় ছোঁয়া ღ", "মনের গভীর কথা", "Poetic", R.font.tiro_bangla, skewX = -0.18f, prefix = "ღ ", suffix = " ღ"),
        KeyboardFontOption("bn_diamond_mina", FontLanguageMode.BENGALI, "❖ হীরক দ্যুতি ❖", "সৃজনশীল লেখালেখি", "Caption", R.font.mina, isBoldWeight = true, prefix = "❖ ", suffix = " ❖")
    )

    private val allFontsById: Map<String, KeyboardFontOption> =
        (ENGLISH_FONTS + BENGALI_FONTS).associateBy { it.id }

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val composeFontFamilyCache = ConcurrentHashMap<Int, FontFamily>()

    fun fontsForLanguage(activeLanguageId: String): List<KeyboardFontOption> {
        return if (activeLanguageId == "bn") BENGALI_FONTS else ENGLISH_FONTS
    }

    fun defaultFontIdForLanguage(activeLanguageId: String): String {
        return if (activeLanguageId == "bn") "bn_normal" else "en_normal"
    }

    fun activeFontId(
        settings: KeyboardSettings,
        activeLanguageId: String = settings.activeLanguageId
    ): String {
        val raw = if (activeLanguageId == "bn") settings.bengaliFontId else settings.englishFontId
        val found = allFontsById[raw]
        val expectedMode = if (activeLanguageId == "bn") FontLanguageMode.BENGALI else FontLanguageMode.ENGLISH
        return if (found != null && found.languageMode == expectedMode) {
            found.id
        } else {
            defaultFontIdForLanguage(activeLanguageId)
        }
    }

    fun findFontById(id: String?): KeyboardFontOption {
        if (id.isNullOrBlank()) return ENGLISH_FONTS.first()
        return allFontsById[id] ?: ENGLISH_FONTS.first()
    }

    fun isDefaultFont(id: String?): Boolean {
        return id.isNullOrBlank() || id == "en_normal" || id == "bn_normal"
    }

    fun transformKeyOutput(key: String, fontId: String): String {
        if (key.isEmpty()) return key
        val option = findFontById(fontId)
        if (option.unicodeStyle == StylishFontStyle.NORMAL) return key
        return transform(key, option.unicodeStyle)
    }

    fun decoratePhraseIfNeeded(phrase: String, fontId: String): String {
        if (phrase.isBlank()) return phrase
        val option = findFontById(fontId)
        val core = if (option.unicodeStyle != StylishFontStyle.NORMAL) {
            transform(phrase, option.unicodeStyle)
        } else {
            phrase
        }
        return if (option.prefix.isNotEmpty() || option.suffix.isNotEmpty()) {
            "${option.prefix}$core${option.suffix}"
        } else {
            core
        }
    }

    fun resolveTypeface(context: Context, fontId: String, fallback: Typeface): Typeface {
        val option = findFontById(fontId)
        val cacheKey = "${option.id}_${fallback.hashCode()}"
        typefaceCache[cacheKey]?.let { return it }

        val resolved = runCatching {
            val base = option.fontResId?.let { resId ->
                ResourcesCompat.getFont(context, resId)
            } ?: fallback
            val style = when {
                option.isBoldWeight && option.skewX < -0.1f -> Typeface.BOLD_ITALIC
                option.isBoldWeight -> Typeface.BOLD
                option.skewX < -0.1f -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            if (style == Typeface.NORMAL) base else Typeface.create(base, style)
        }.getOrElse { fallback }

        typefaceCache[cacheKey] = resolved
        return resolved
    }

    fun resolveComposeFontFamily(option: KeyboardFontOption): FontFamily {
        val resId = option.fontResId ?: return FontFamily.Default
        composeFontFamilyCache[resId]?.let { return it }
        val family = runCatching {
            FontFamily(Font(resId))
        }.getOrElse { FontFamily.Default }
        composeFontFamilyCache[resId] = family
        return family
    }

    fun transform(input: String, style: StylishFontStyle): String {
        if (style == StylishFontStyle.NORMAL || input.isEmpty()) return input
        val sb = StringBuilder(input.length * 2)
        for (ch in input) {
            sb.append(transformChar(ch, style))
        }
        return sb.toString()
    }

    private fun transformChar(ch: Char, style: StylishFontStyle): String {
        val mark = when (style) {
            StylishFontStyle.UNDERLINE -> "\u0332"
            StylishFontStyle.DOUBLE_UNDERLINE -> "\u0333"
            StylishFontStyle.STRIKETHROUGH -> "\u0336"
            StylishFontStyle.SLASHED -> "\u0338"
            else -> null
        }
        if (mark != null) {
            val isAsciiAlphaNum = (ch in 'A'..'Z') || (ch in 'a'..'z') || (ch in '0'..'9')
            return if (isAsciiAlphaNum) "$ch$mark" else ch.toString()
        }

        val isUpper = ch in 'A'..'Z'
        val isLower = ch in 'a'..'z'
        if (!isUpper && !isLower) return ch.toString()
        val idx = if (isUpper) ch - 'A' else ch - 'a'

        return when (style) {
            StylishFontStyle.NORMAL -> ch.toString()
            StylishFontStyle.BOLD -> {
                val base = if (isUpper) 0x1D400 else 0x1D41A
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.ITALIC -> {
                if (!isUpper && ch == 'h') return "ℎ"
                val base = if (isUpper) 0x1D434 else 0x1D44E
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.BOLD_ITALIC -> {
                val base = if (isUpper) 0x1D468 else 0x1D482
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.SCRIPT -> if (isUpper) scriptUpper[idx] else scriptLower[idx]
            StylishFontStyle.DOUBLE_STRUCK -> if (isUpper) doubleUpper[idx] else doubleLower[idx]
            StylishFontStyle.MONOSPACE -> {
                val base = if (isUpper) 0x1D670 else 0x1D68A
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.CIRCLED -> {
                val base = if (isUpper) 0x24B6 else 0x24D0
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.BOLD_SANS -> {
                val base = if (isUpper) 0x1D5D4 else 0x1D5EE
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.SANS_ITALIC -> {
                val base = if (isUpper) 0x1D608 else 0x1D622
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.SANS_BOLD_ITALIC -> {
                val base = if (isUpper) 0x1D63C else 0x1D656
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.FRAKTUR -> {
                if (isUpper) frakturUpper[idx]
                else String(Character.toChars(0x1D51E + idx))
            }
            StylishFontStyle.BOLD_FRAKTUR -> {
                val base = if (isUpper) 0x1D56C else 0x1D586
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.SMALL_CAPS -> {
                if (isUpper) ch.toString() else smallCapsLower[idx]
            }
            StylishFontStyle.FULLWIDTH -> {
                val base = if (isUpper) 0xFF21 else 0xFF41
                String(Character.toChars(base + idx))
            }
            StylishFontStyle.DARK_CIRCLED -> {
                String(Character.toChars(0x1F150 + idx))
            }
            StylishFontStyle.SQUARED -> {
                String(Character.toChars(0x1F130 + idx))
            }
            StylishFontStyle.NEGATIVE_SQUARED -> {
                String(Character.toChars(0x1F170 + idx))
            }
            StylishFontStyle.PARENTHESIZED -> {
                if (isUpper) String(Character.toChars(0x1F110 + idx))
                else String(Character.toChars(0x249C + idx))
            }
            StylishFontStyle.UNDERLINE,
            StylishFontStyle.DOUBLE_UNDERLINE,
            StylishFontStyle.STRIKETHROUGH,
            StylishFontStyle.SLASHED -> ch.toString()
        }
    }
}
