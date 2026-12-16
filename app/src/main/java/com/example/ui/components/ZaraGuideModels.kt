package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PermDeviceInformation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonViolet

enum class ZaraGuidePage(
    val stepIndex: Int,
    val badgeTitleEn: String,
    val badgeTitleBn: String
) {
    INTRO(0, "Welcome", "স্বাগতম"),
    SETUP(1, "Keyboard Setup", "কীবোর্ড সেটআপ"),
    FEATURES(2, "Feature Guide", "ফিচার গাইড"),
    COMPLETE(3, "Ready", "প্রস্তুত")
}

enum class ZaraFeatureAreaId {
    KEYBOARD,
    THEMES,
    PHOTOS,
    LANGUAGE,
    EFFECTS,
    FEEL,
    SETTINGS,
    DEVICE_INFO
}

data class ZaraFeatureGuideItem(
    val area: ZaraFeatureAreaId,
    val englishTitle: String,
    val bengaliTitle: String,
    val englishSummary: String,
    val bengaliSummary: String,
    val icon: ImageVector,
    val accentColor: Color,
    val highlightChip: String
)

object ZaraFeatureGuideCatalog {
    val items: List<ZaraFeatureGuideItem> = listOf(
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.KEYBOARD,
            englishTitle = "Keyboard",
            bengaliTitle = "স্মার্ট কীবোর্ড",
            englishSummary = "Live typing deck with smart Bengali & English next-word suggestions, voice mic, clipboard/screenshot bar, emoji, stickers, and the Feather Poetry & Quotes panel.",
            bengaliSummary = "বাংলা ও ইংলিশ অটো-সাজেশন, ভয়েস টাইপিং, ক্লিপবোর্ড/স্ক্রিনশট বার, ইমোজি, স্টিকার ও পালকের কবিতা প্যানেল।",
            icon = Icons.Filled.Keyboard,
            accentColor = NeonCyan,
            highlightChip = "Live Typing"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.THEMES,
            englishTitle = "Themes",
            bengaliTitle = "লাক্সারি থিম",
            englishSummary = "Switch between Neon Cyberwave, Gold VIP, Classic Black, curated Combo Themes, and downloadable designer keyboard packs with custom key borders.",
            bengaliSummary = "নিয়ন সাইবার, গোল্ড VIP, ক্লাসিক ব্ল্যাক ও কম্বো থিম—সাথে কী-বর্ডার চালু বা বন্ধ করার সুবিধা।",
            icon = Icons.Filled.Palette,
            accentColor = NeonMagenta,
            highlightChip = "Designer Packs"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.PHOTOS,
            englishTitle = "Photos",
            bengaliTitle = "নিজের ছবি ও ব্যানার",
            englishSummary = "Use any photo from your gallery via Android Photo Picker or curated HD banners, with interactive crop and brightness dimming controls.",
            bengaliSummary = "ফোনের গ্যালারি থেকে নিজের ছবি বা HD ব্যানার যোগ করে ক্রপ ও ব্রাইটনেস নিয়ন্ত্রণ করুন।",
            icon = Icons.Filled.PhotoLibrary,
            accentColor = NeonPink,
            highlightChip = "Photo Picker"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.LANGUAGE,
            englishTitle = "Language",
            bengaliTitle = "ভাষা ও বাংলিশ",
            englishSummary = "Type in English (QWERTY), বাংলা, or phonetic Banglish (EN→বাংলা) with offline dictionaries, spacebar cursor control, and instant globe switching.",
            bengaliSummary = "ইংলিশ, বাংলা ও বাংলিশ (যেমন: ami → আমি) টাইপিং এবং 🌐 বাটনে মুহূর্তেই ভাষা পরিবর্তন।",
            icon = Icons.Filled.Translate,
            accentColor = NeonViolet,
            highlightChip = "EN • বাংলা • বাংলিশ"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.EFFECTS,
            englishTitle = "Effects",
            bengaliTitle = "RGB ও টাচ ইফেক্ট",
            englishSummary = "Combine Touch FX bursts with glowing RGB ambient wave and neon palettes to illuminate every keystroke cleanly.",
            bengaliSummary = "প্রতিটি কী চাপলে রঙিন টাচ স্পার্ক ও অ্যাম্বিয়েন্ট RGB লাইটিং প্যালেট উপভোগ করুন।",
            icon = Icons.Filled.AutoAwesome,
            accentColor = NeonCyan,
            highlightChip = "Touch FX + RGB"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.FEEL,
            englishTitle = "Feel",
            bengaliTitle = "সাউন্ড ও কীবোর্ড ফিল",
            englishSummary = "Pick Soft Modern or mechanical switch sound profiles, adjust volume and haptic vibration, and customize height presets, number row, and auto-caps.",
            bengaliSummary = "মেকানিক্যাল বা সফট সুইচ সাউন্ড, ভাইব্রেশন, কীবোর্ডের উচ্চতা ও নাম্বার রো নিজের মতো সাজান।",
            icon = Icons.Filled.Tune,
            accentColor = NeonAmber,
            highlightChip = "Sound & Height"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.SETTINGS,
            englishTitle = "Settings",
            bengaliTitle = "সেটিংস ও ক্লাউড সিঙ্ক",
            englishSummary = "Change app UI language (বাংলা / English / हिन्दी), manage smart learning, backup preferences with Google Cloud Sync, or replay this guide anytime.",
            bengaliSummary = "অ্যাপের ভাষা বদলান, পার্সোনাল লার্নিং নিয়ন্ত্রণ করুন ও যেকোনো সময় গাইড আবার দেখুন।",
            icon = Icons.Filled.Settings,
            accentColor = NeonEmerald,
            highlightChip = "Preferences"
        ),
        ZaraFeatureGuideItem(
            area = ZaraFeatureAreaId.DEVICE_INFO,
            englishTitle = "Device Info",
            bengaliTitle = "ডিভাইস ও VIP তথ্য",
            englishSummary = "Inspect your Android device details, unique RK Device ID, cloud sync status, VIP activation state, and installed Zara Keyboard version.",
            bengaliSummary = "ডিভাইসের তথ্য, RK Device ID, ক্লাউড সিঙ্ক স্ট্যাটাস এবং VIP লাইসেন্সের অবস্থা দেখুন।",
            icon = Icons.Filled.PermDeviceInformation,
            accentColor = NeonViolet,
            highlightChip = "System & ID"
        )
    )
}
