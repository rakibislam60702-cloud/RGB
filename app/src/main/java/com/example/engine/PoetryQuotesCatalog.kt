package com.example.engine

/**
 * Curated Bilingual (Bengali & English) Poetry, Rhymes & Quotes catalog
 * for Zara Keyboard's Feather Poetry & Quotes panel.
 *
 * Strictly additive: keeps BanglaRomanShayariCatalog (1,000 entries) and ShayariVault intact.
 */
data class BilingualPoetryEntry(
    val id: String,
    val bengaliText: String,
    val englishText: String
) {
    fun textForEnglish(isEnglish: Boolean): String = if (isEnglish) englishText else bengaliText
}

data class PoetryQuotesCategory(
    val id: String,
    val emoji: String,
    val englishTitle: String,
    val bengaliTitle: String,
    val accentHex: Int,
    val items: List<BilingualPoetryEntry>
)

object PoetryQuotesCatalog {

    val categories: List<PoetryQuotesCategory> = listOf(
        PoetryQuotesCategory(
            id = "bengali_rhymes",
            emoji = "🌙",
            englishTitle = "Bengali Rhymes",
            bengaliTitle = "বাংলা ছড়া",
            accentHex = 0xFF00E5FF.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "rhyme_01",
                    bengaliText = "আয় চাঁদ মামা আয়, রুপোলি ডানায় ভেসে;\nরাতের আকাশ হাসে আজ মিষ্টি আলোর বেশে।",
                    englishText = "Drift along on silver wings across the midnight sky,\nMoonbeams weave a quiet song while gentle breezes sigh."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_02",
                    bengaliText = "টাপুর টুপুর বৃষ্টি নামে সবুজ পাতার গায়,\nমন হারানোর সুর ভেসে যায় মেঘলা বিকেল বেলায়।",
                    englishText = "Pit-a-pat the raindrops dance upon the emerald leaves,\nDrifting melodies of dusk that cloudy weather weaves."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_03",
                    bengaliText = "ভোরের পাখি ডাকে সুরে সোনালি আলোয় মেতে,\nনতুন দিনের স্বপ্ন গড়ি শিশির ভেজা পথে।",
                    englishText = "Morning songbirds lift their tune into the golden light,\nDewdrops line a quiet road where fresh dreams take their flight."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_04",
                    bengaliText = "ছোট্ট নদীর বাঁকে বাঁকে কাগজের নৌকা ভাসে,\nমেঘের ভেলায় উড়ে চলে শৈশব ফিরে আসে।",
                    englishText = "Paper boats sail down the bend where quiet waters gleam,\nDrifting past the willow shore inside a childhood dream."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_05",
                    bengaliText = "ফুলের বনে প্রজাপতি রঙিন ডানা মেলে,\nহালকা হাওয়ায় দোলে পাতা মনের দুয়ার খুলে।",
                    englishText = "Painted butterflies awake among the garden blooms,\nSoftly dancing on the breeze to chase away the glooms."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_06",
                    bengaliText = "জোনাক জ্বলে ঝোপে ঝাড়ে তারার মতো সেজে,\nমিষ্টি ঘুমের ছড়া ভেসে আসে রাতের মাঝে।",
                    englishText = "Fireflies glow like fallen stars along the twilight lane,\nWhispering a soothing rhyme through shadows soft and plain."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_07",
                    bengaliText = "মেঘের দেশে ঘুড়ি ওড়ে নীল আকাশের তলে,\nহাসি খুশি ছন্দ জাগে মনের প্রতি পলে।",
                    englishText = "Colorful kites climb through the clouds beneath an open blue,\nEvery beat brings sunny verse and cheerful moments new."
                ),
                BilingualPoetryEntry(
                    id = "rhyme_08",
                    bengaliText = "নৌকা বাঁধা ঘাটের ধারে, বাতাস ছোঁয় পাল,\nভালোবাসার ছোট্ট ছড়ায় কাটুক সারা কাল।",
                    englishText = "Anchored softly by the pier with sails that catch the breeze,\nGentle rhymes bring warm delight and put the mind at ease."
                )
            )
        ),
        PoetryQuotesCategory(
            id = "love_friendship",
            emoji = "💞",
            englishTitle = "Love & Friendship Quotes",
            bengaliTitle = "ভালোবাসা ও বন্ধুত্ব",
            accentHex = 0xFFEC4899.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "lf_01",
                    bengaliText = "সত্যিকারের ভালোবাসা ও বন্ধুত্ব শব্দ ছাড়াই মনের কথা বুঝে নেয়।",
                    englishText = "True love and real friendship understand the heart even in complete silence."
                ),
                BilingualPoetryEntry(
                    id = "lf_02",
                    bengaliText = "হাজার মানুষের ভিড়েও যে তোমাকে আলাদা করে খোঁজে, সে-ই তোমার প্রকৃত আপন।",
                    englishText = "The one who still searches for you in a crowded room is the soul you keep forever."
                ),
                BilingualPoetryEntry(
                    id = "lf_03",
                    bengaliText = "ভালো বন্ধু হলো অন্ধকার রাতের সেই বাতিঘর, যে কখনো পথ হারাতে দেয় না।",
                    englishText = "A loyal friend is a steady lighthouse in the darkest night, guiding you safely home."
                ),
                BilingualPoetryEntry(
                    id = "lf_04",
                    bengaliText = "সময়ের সাথে অনেক কিছু বদলায়, কিন্তু হৃদয়ের খাঁটি সম্পর্ক কখনো ম্লান হয় না।",
                    englishText = "Seasons change and years move on, yet genuine bonds never lose their warmth."
                ),
                BilingualPoetryEntry(
                    id = "lf_05",
                    bengaliText = "যার পাশে থাকলে চুপ থাকাটাও আরামদায়ক লাগে, সেই সম্পর্কই সবচেয়ে সুন্দর।",
                    englishText = "The finest connection is the one where sitting side by side in silence feels effortless."
                ),
                BilingualPoetryEntry(
                    id = "lf_06",
                    bengaliText = "বন্ধুত্ব মানে শুধু হাসির ভাগ নয়, কঠিন দিনে হাত শক্ত করে ধরে রাখা।",
                    englishText = "Friendship is not only sharing laughter—it is holding on tightly during hard days."
                ),
                BilingualPoetryEntry(
                    id = "lf_07",
                    bengaliText = "ভালোবাসা যত্ন চায়, সময় চায়, আর একটুখানি ভরসার আশ্রয় চায়।",
                    englishText = "Love asks for gentle care, honest time, and a safe place to belong."
                ),
                BilingualPoetryEntry(
                    id = "lf_08",
                    bengaliText = "দূরত্ব কখনো মন আলাদা করতে পারে না, যদি টানটা ভেতর থেকে সত্যি হয়।",
                    englishText = "Distance can never separate two hearts that stay connected by honest care."
                )
            )
        ),
        PoetryQuotesCategory(
            id = "romantic_poetry",
            emoji = "🌹",
            englishTitle = "Romantic Poetry",
            bengaliTitle = "রোমান্টিক কবিতা",
            accentHex = 0xFFFF2E63.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "rom_01",
                    bengaliText = "তোমার চোখের নীরব ভাষায় লেখা আছে আমার সব কবিতা,\nতুমি পাশে থাকলেই পূর্ণ হয় প্রতিটি সন্ধ্যা আর সকালবেলা।",
                    englishText = "Every poem I keep is written inside your quiet gaze;\nWith you beside me, dawn and dusk become my brightest days."
                ),
                BilingualPoetryEntry(
                    id = "rom_02",
                    bengaliText = "বৃষ্টিভেজা শহরের মতোই শান্ত তোমার উপস্থিতি,\nতোমার হাসির আড়ালে লুকিয়ে থাকে আমার সমস্ত প্রশান্তি।",
                    englishText = "Your presence falls like gentle rain across a quiet street;\nInside your smile I find the calm that makes my world complete."
                ),
                BilingualPoetryEntry(
                    id = "rom_03",
                    bengaliText = "হাত ধরে হাঁটলে পথ ছোট হয়ে আসে,\nতোমার নামে প্রতিটি স্পন্দন নতুন করে বাঁচে।",
                    englishText = "When our fingers interlace, the longest mile feels near,\nEvery heartbeat speaks your name softly in my ear."
                ),
                BilingualPoetryEntry(
                    id = "rom_04",
                    bengaliText = "চাঁদের আলোয় নয়, আমি মুগ্ধ হই তোমার কথায়,\nহাজার তারাও ম্লান হয়ে যায় তোমার একটু ছোঁয়ায়।",
                    englishText = "It is not the silver moon that steals my breath at night,\nOne gentle word from you outshines a thousand stars in flight."
                ),
                BilingualPoetryEntry(
                    id = "rom_05",
                    bengaliText = "চিঠির ভাঁজে জমে থাকা না বলা অনুভূতি তুমি,\nআমার প্রতিদিনের প্রার্থনায় থাকা সবচেয়ে সুন্দর তুমি।",
                    englishText = "You are the folded letter held close against my chest,\nThe quiet wish behind each day that gives my spirit rest."
                ),
                BilingualPoetryEntry(
                    id = "rom_06",
                    bengaliText = "তোমাকে ভেবে কাটানো মুহূর্তগুলোই সময়ের সেরা দান,\nভালোবাসার এই নীরব সুরে বাঁধা দুটি প্রাণ।",
                    englishText = "The quiet moments spent with you are time's most precious art,\nTwo melodies that interweave within a single heart."
                ),
                BilingualPoetryEntry(
                    id = "rom_07",
                    bengaliText = "সন্ধ্যা নামলে আকাশ জুড়ে রঙের মেলা বসে,\nতেমনি তুমি রঙিন করেছো আমার জীবন ভালোবেসে।",
                    englishText = "As evening paints the open sky in hues of amber gold,\nYour love colors every page of stories yet untold."
                ),
                BilingualPoetryEntry(
                    id = "rom_08",
                    bengaliText = "শব্দের শেষেও থেকে যায় তোমার গন্ধমাখা টান,\nতুমিই আমার নীরব গানের সবচেয়ে প্রিয় তান।",
                    englishText = "Even after words grow still, your warmth remains in view,\nEvery silent verse I write returns back home to you."
                )
            )
        ),
        PoetryQuotesCategory(
            id = "sad_poetry",
            emoji = "🥀",
            englishTitle = "Sad Poetry",
            bengaliTitle = "বিরহের কবিতা",
            accentHex = 0xFF8B5CF6.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "sad_01",
                    bengaliText = "সবাই চলে যাওয়ার পর যে নীরবতা পড়ে থাকে,\nসেই শূন্যতাই রাতের গভীরে স্মৃতির দরজা ডাকে।",
                    englishText = "After all the footsteps fade into the evening air,\nSilence knocks on memory's door to find no one is there."
                ),
                BilingualPoetryEntry(
                    id = "sad_02",
                    bengaliText = "হাসির পেছনে লুকিয়ে রাখা ব্যথা কেউ পড়ে না,\nভিজে যাওয়া বালিশগুলো কখনো অভিযোগ করে না।",
                    englishText = "Nobody reads the hidden ache behind a practiced smile,\nAnd quiet pillows keep our tears in silence all the while."
                ),
                BilingualPoetryEntry(
                    id = "sad_03",
                    bengaliText = "যাকে নিয়ে হাজার গল্প লেখার কথা ছিল একদিন,\nসে-ই আজ সবচেয়ে নীরব অধ্যায়ের নাম।",
                    englishText = "The one I meant to write about across a thousand pages,\nBecame the quiet chapter where the ink no longer ages."
                ),
                BilingualPoetryEntry(
                    id = "sad_04",
                    bengaliText = "বৃষ্টি থামলেও মেঘের মন ভারী থেকে যায়,\nকিছু বিদায় কোনোদিনই পুরোপুরি সয়ে যায় না।",
                    englishText = "Even when the rain stops falling, heavy clouds stay near;\nSome goodbyes echo long after footsteps disappear."
                ),
                BilingualPoetryEntry(
                    id = "sad_05",
                    bengaliText = "ভুল বোঝাবুঝির দেয়ালে হারিয়ে গেল চেনা ডাক,\nদূরত্ব আজ বলে দেয়, কিছু স্বপ্ন অপূর্ণই থাক।",
                    englishText = "Walls of silent distance hid the voice I used to know;\nSome promises grow faint like footprints fading in the snow."
                ),
                BilingualPoetryEntry(
                    id = "sad_06",
                    bengaliText = "সময় সব ক্ষত সারায়—কথাটা শুনতে সহজ,\nঅথচ স্মৃতির পাতায় এখনো জমে আছে পুরনো স্রোত।",
                    englishText = "They say that time heals every wound and gently makes things right,\nYet memories still wake the heart in quiet hours of night."
                ),
                BilingualPoetryEntry(
                    id = "sad_07",
                    bengaliText = "চোখের কোণে জমে থাকা মেঘ ঝরতে পারেনি আজও,\nনা বলা কথা বুকের ভেতর কবিতা হয়ে বাজে রোজ।",
                    englishText = "Unshed clouds remain behind the corners of my eyes,\nTurning every unspoken thought to verses full of sighs."
                ),
                BilingualPoetryEntry(
                    id = "sad_08",
                    bengaliText = "প্রিয় মানুষের বদলে যাওয়া মেনে নেওয়া সবচেয়ে কঠিন,\nতবুও নীরবে এগিয়ে চলতে হয় দিনের পর দিন।",
                    englishText = "Watching someone once so close grow distant day by day,\nTeaches the heart to carry grace while slowly walking away."
                )
            )
        ),
        PoetryQuotesCategory(
            id = "motivational_lines",
            emoji = "🔥",
            englishTitle = "Motivational Lines",
            bengaliTitle = "অনুপ্রেরণার বাণী",
            accentHex = 0xFFF59E0B.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "mot_01",
                    bengaliText = "আজকের ছোট ছোট পরিশ্রমই আগামী দিনের বড় সাফল্যের ভিত্তি গড়ে দেয়।",
                    englishText = "Small, consistent steps today build the strongest foundation for tomorrow's success."
                ),
                BilingualPoetryEntry(
                    id = "mot_02",
                    bengaliText = "অন্যদের সাথে তুলনা নয়, গতকালের নিজের চেয়ে আজ একটু ভালো হওয়াই আসল জয়।",
                    englishText = "Real growth is not comparing with others—it is outgrowing who you were yesterday."
                ),
                BilingualPoetryEntry(
                    id = "mot_03",
                    bengaliText = "কঠিন সময় তোমাকে ভাঙতে নয়, ভেতরের লুকানো শক্তি চেনাতে আসে।",
                    englishText = "Hard seasons do not come to break you; they reveal how resilient you truly are."
                ),
                BilingualPoetryEntry(
                    id = "mot_04",
                    bengaliText = "স্বপ্ন যত বড়, ধৈর্য আর নীরব অধ্যবসায়ও ততটাই দৃঢ় হওয়া চাই।",
                    englishText = "The bigger the dream, the steadier your patience and quiet discipline must be."
                ),
                BilingualPoetryEntry(
                    id = "mot_05",
                    bengaliText = "ব্যর্থতা পথের শেষ নয়; এটি নতুন করে আরও বুদ্ধিমান হয়ে শুরু করার সুযোগ।",
                    englishText = "A setback is never the end—it is simply a smarter starting line."
                ),
                BilingualPoetryEntry(
                    id = "mot_06",
                    bengaliText = "কথা কম বলে নিজের কাজ দিয়ে উত্তর দাও, সফলতা নিজেই শব্দ করবে।",
                    englishText = "Speak less and let your steady craft make all the noise when results arrive."
                ),
                BilingualPoetryEntry(
                    id = "mot_07",
                    bengaliText = "প্রতিদিন শুরু করার সাহস থাকলে, কোনো বাধাই চিরস্থায়ী হতে পারে না।",
                    englishText = "When you refuse to stop trying, no obstacle can remain permanent."
                ),
                BilingualPoetryEntry(
                    id = "mot_08",
                    bengaliText = "নিজের ওপর বিশ্বাস রাখো—দীর্ঘ রাতের পরই সবচেয়ে উজ্জ্বল ভোর আসে।",
                    englishText = "Keep trusting your effort; the brightest sunrise always follows the longest night."
                )
            )
        ),
        PoetryQuotesCategory(
            id = "short_status",
            emoji = "✨",
            englishTitle = "Short Status",
            bengaliTitle = "ছোট স্ট্যাটাস",
            accentHex = 0xFF38BDF8.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "st_01",
                    bengaliText = "শান্ত মন, স্পষ্ট লক্ষ্য, নীরব অগ্রগতি। ✨",
                    englishText = "Calm mind, clear goals, quiet progress. ✨"
                ),
                BilingualPoetryEntry(
                    id = "st_02",
                    bengaliText = "কম কথা, খাঁটি মন, আর নিজের সাথে শান্তি।",
                    englishText = "Fewer words, genuine energy, peaceful heart."
                ),
                BilingualPoetryEntry(
                    id = "st_03",
                    bengaliText = "নিজের গল্প নিজেই লিখছি, তাড়াহুড়ো ছাড়াই। 🖋️",
                    englishText = "Writing my own story, one steady chapter at a time. 🖋️"
                ),
                BilingualPoetryEntry(
                    id = "st_04",
                    bengaliText = "ভালোবাসা ও কৃতজ্ঞতা নিয়ে প্রতিদিনের নতুন শুরু।",
                    englishText = "Grateful heart, fresh mornings, brighter perspective."
                ),
                BilingualPoetryEntry(
                    id = "st_05",
                    bengaliText = "আলো ভেতরে থাকলে অন্ধকার ভয় পায় না।",
                    englishText = "Carry your own light wherever the road takes you."
                ),
                BilingualPoetryEntry(
                    id = "st_06",
                    bengaliText = "সাদাসিধে জীবন, গভীর চিন্তা।",
                    englishText = "Simple living, deep thinking."
                ),
                BilingualPoetryEntry(
                    id = "st_07",
                    bengaliText = "সময় সব ঠিক করে দেয়, শুধু ধৈর্য ধরে অপেক্ষা।",
                    englishText = "Trust the timing of your next chapter."
                ),
                BilingualPoetryEntry(
                    id = "st_08",
                    bengaliText = "নিজের ছন্দে, নিজের পথে। 🚀",
                    englishText = "Moving at my own pace, on my own path. 🚀"
                )
            )
        ),
        PoetryQuotesCategory(
            id = "attitude_quotes",
            emoji = "👑",
            englishTitle = "Attitude Quotes",
            bengaliTitle = "অ্যাটিটিউড উক্তি",
            accentHex = 0xFF10B981.toInt(),
            items = listOf(
                BilingualPoetryEntry(
                    id = "att_01",
                    bengaliText = "আমি কারও অনুকরণ করি না—নিজের মান, নিজের পথ নিজেই তৈরি করি।",
                    englishText = "I don't compete to fit into anyone's mold; I set my own standard."
                ),
                BilingualPoetryEntry(
                    id = "att_02",
                    bengaliText = "নীরবতা মানে দুর্বলতা নয়; কখনো কখনো চুপ থাকাই সবচেয়ে শক্তিশালী উত্তর।",
                    englishText = "Silence is not weakness—sometimes staying calm is the strongest reply."
                ),
                BilingualPoetryEntry(
                    id = "att_03",
                    bengaliText = "সম্মান পেলে সম্মান দিই, আর অকারণ নাটক থেকে সবসময় দূরে থাকি।",
                    englishText = "Respect is mutual, and my peace is non-negotiable."
                ),
                BilingualPoetryEntry(
                    id = "att_04",
                    bengaliText = "আমার মূল্য বুঝতে না পারলে ক্ষতি আমার নয়, দৃষ্টিভঙ্গির অভাব তোমার।",
                    englishText = "My value stays unchanged, whether everyone sees it clearly or not."
                ),
                BilingualPoetryEntry(
                    id = "att_05",
                    bengaliText = "সস্তা প্রশংসার চেয়ে নীরব আত্মসম্মান আমার কাছে অনেক দামি।",
                    englishText = "Quiet self-respect means far more to me than loud applause."
                ),
                BilingualPoetryEntry(
                    id = "att_06",
                    bengaliText = "পতন দেখে বিচার করো না—উঠে দাঁড়ানোর ধরণটাই আসল পরিচয়।",
                    englishText = "Never judge by a temporary fall; watch how effortlessly I rise."
                ),
                BilingualPoetryEntry(
                    id = "att_07",
                    bengaliText = "যারা পেছনে কথা বলে, তারা সবসময় পেছনেই থাকে।",
                    englishText = "Focus forward—people talking behind you are already behind you."
                ),
                BilingualPoetryEntry(
                    id = "att_08",
                    bengaliText = "মনটা নরম হতে পারে, কিন্তু আত্মমর্যাদা পাথরের চেয়েও দৃঢ়।",
                    englishText = "Kindness in the heart, steel in the standards."
                )
            )
        )
    )
}
