package com.example.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class PremiumStickerCategory(
    val id: String,
    val title: String,
    val shortTitle: String,
    val badge: String,
    val expectedCount: Int
) {
    FUNNY_HAPPY(
        id = "funny_happy",
        title = "Funny & Happy",
        shortTitle = "Funny",
        badge = "😂",
        expectedCount = 10
    ),
    LOVE_ROMANTIC(
        id = "love_romantic",
        title = "Love & Romantic",
        shortTitle = "Love",
        badge = "❤️",
        expectedCount = 8
    ),
    ANGRY_ATTITUDE(
        id = "angry_attitude",
        title = "Angry & Attitude",
        shortTitle = "Attitude",
        badge = "😤",
        expectedCount = 8
    ),
    SAD_EMOTIONAL(
        id = "sad_emotional",
        title = "Sad & Emotional",
        shortTitle = "Sad",
        badge = "🥺",
        expectedCount = 8
    ),
    OMG_SURPRISE(
        id = "omg_surprise",
        title = "OMG & Surprise",
        shortTitle = "OMG",
        badge = "😱",
        expectedCount = 8
    ),
    FASHION_SPECIAL(
        id = "fashion_special",
        title = "Fashion & Special",
        shortTitle = "Fashion",
        badge = "✨",
        expectedCount = 8
    ),
    SCHOOL_STUDY(
        id = "school_study",
        title = "School & Study",
        shortTitle = "School",
        badge = "🎒",
        expectedCount = 10
    ),
    DAILY_LIFE(
        id = "daily_life",
        title = "Daily Life",
        shortTitle = "Daily",
        badge = "☕",
        expectedCount = 10
    ),
    FRIENDSHIP_FUN(
        id = "friendship_fun",
        title = "Friendship & Fun",
        shortTitle = "Friends",
        badge = "🤝",
        expectedCount = 8
    )
}

enum class StickerGalleryFilter {
    ALL,
    RECENT,
    FAVORITES,
    FUNNY_HAPPY,
    LOVE_ROMANTIC,
    ANGRY_ATTITUDE,
    SAD_EMOTIONAL,
    OMG_SURPRISE,
    FASHION_SPECIAL,
    SCHOOL_STUDY,
    DAILY_LIFE,
    FRIENDSHIP_FUN,
    RGB_TEXT
}

data class PremiumStickerItem(
    val number: Int,
    val id: String,
    val fileName: String,
    val assetPath: String,
    val title: String,
    val category: PremiumStickerCategory,
    val tags: List<String>,
    val outfitDescription: String,
    val accentHex: String
)

object PremiumStickerCatalog {

    private fun item(
        number: Int,
        title: String,
        category: PremiumStickerCategory,
        tags: List<String>,
        outfitDescription: String,
        accentHex: String
    ): PremiumStickerItem {
        val padded = number.toString().padStart(3, '0')
        val fileName = "sticker-$padded.png"
        return PremiumStickerItem(
            number = number,
            id = "sticker_$padded",
            fileName = fileName,
            assetPath = "stickers/$fileName",
            title = title,
            category = category,
            tags = tags,
            outfitDescription = outfitDescription,
            accentHex = accentHex
        )
    }

    val allStickers: List<PremiumStickerItem> = listOf(
        // 1..10: FUNNY & HAPPY (10)
        item(1, "Big Clap Laugh", PremiumStickerCategory.FUNNY_HAPPY, listOf("laugh", "clap", "haha", "happy", "joy", "funny"), "Bright yellow hoodie", "#FFD60A"),
        item(2, "Giggling Peekaboo", PremiumStickerCategory.FUNNY_HAPPY, listOf("giggle", "hehe", "shy", "cute", "smile", "funny"), "Sky blue sweater", "#38BDF8"),
        item(3, "Happy Victory Dance", PremiumStickerCategory.FUNNY_HAPPY, listOf("dance", "celebrate", "cheer", "party", "happy"), "Mint green jacket", "#00F5D4"),
        item(4, "Double Thumbs Up", PremiumStickerCategory.FUNNY_HAPPY, listOf("thumbs up", "ok", "yes", "nice", "good", "approved"), "Coral orange tee", "#FF6D00"),
        item(5, "Silly Tongue Wink", PremiumStickerCategory.FUNNY_HAPPY, listOf("wink", "tongue", "tease", "playful", "silly"), "Purple striped hoodie", "#C084FC"),
        item(6, "Laughing Tears", PremiumStickerCategory.FUNNY_HAPPY, listOf("rofl", "lol", "tears", "haha", "laughing", "funny"), "Pastel teal hoodie", "#2DD4BF"),
        item(7, "Party Confetti Cheer", PremiumStickerCategory.FUNNY_HAPPY, listOf("party", "confetti", "birthday", "congrats", "celebrate"), "Party cone hat & vest", "#F472B6"),
        item(8, "Cute Wave Hello", PremiumStickerCategory.FUNNY_HAPPY, listOf("hi", "hello", "hey", "wave", "greeting"), "Cobalt blue sweatshirt", "#60A5FA"),
        item(9, "Dizzy Happy Swirl", PremiumStickerCategory.FUNNY_HAPPY, listOf("dizzy", "crazy", "silly", "fun", "whoa"), "Peach hoodie", "#FB923C"),
        item(10, "Cheeky Peace Sign", PremiumStickerCategory.FUNNY_HAPPY, listOf("peace", "victory", "cool", "cute", "smile"), "Lavender cardigan", "#A78BFA"),

        // 11..18: LOVE & ROMANTIC (8)
        item(11, "Heart Eyes Crush", PremiumStickerCategory.LOVE_ROMANTIC, listOf("heart", "love", "crush", "adore", "romantic"), "Warm red knit sweater", "#FF2A85"),
        item(12, "Blowing Flying Kiss", PremiumStickerCategory.LOVE_ROMANTIC, listOf("kiss", "muah", "love", "sweet", "romantic"), "Soft pink sweater", "#FF74B8"),
        item(13, "Hugging Big Heart", PremiumStickerCategory.LOVE_ROMANTIC, listOf("hug", "heart", "care", "warm", "love"), "Cream cozy knit", "#FB7185"),
        item(14, "Shy Blush Smile", PremiumStickerCategory.LOVE_ROMANTIC, listOf("shy", "blush", "uwu", "cute", "love"), "Rose pink hoodie", "#F43F5E"),
        item(15, "Hugging Teddy Bear", PremiumStickerCategory.LOVE_ROMANTIC, listOf("teddy", "cuddle", "hug", "sweet", "cute"), "Soft lilac pajamas", "#C084FC"),
        item(16, "Cute Finger Heart", PremiumStickerCategory.LOVE_ROMANTIC, listOf("finger heart", "saranghae", "love", "wink"), "Burgundy bomber jacket", "#E11D48"),
        item(17, "Holding Red Rose", PremiumStickerCategory.LOVE_ROMANTIC, listOf("rose", "flower", "date", "romantic", "gift"), "Crisp white collared sweater", "#FF4D6D"),
        item(18, "Dreamy Love Gaze", PremiumStickerCategory.LOVE_ROMANTIC, listOf("dreamy", "miss you", "love", "sparkle", "sweet"), "Dusty rose cardigan", "#EC4899"),

        // 19..26: ANGRY & ATTITUDE (8)
        item(19, "Angry Cheek Pout", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("angry", "pout", "hmph", "grumpy", "mad"), "Crimson hoodie", "#EF4444"),
        item(20, "Folded Arms Sass", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("sass", "attitude", "nope", "boss", "mood"), "Charcoal leather jacket", "#F97316"),
        item(21, "Steam From Ears", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("furious", "rage", "steam", "fire", "mad"), "Bright red sweatshirt", "#DC2626"),
        item(22, "Hands On Hips Bossy", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("bossy", "scold", "listen", "attitude"), "Maroon varsity jacket", "#FB923C"),
        item(23, "Cool Boss Sunglasses", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("swag", "cool", "sunglasses", "deal with it", "boss"), "Black turtleneck & gold chain", "#FFD60A"),
        item(24, "Pointing Finger Accuse", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("you", "accuse", "caught", "blame", "mad"), "Dark navy hoodie", "#F43F5E"),
        item(25, "Skeptical Side Eye", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("side eye", "sus", "really", "doubt", "hmm"), "Olive green sweater", "#F59E0B"),
        item(26, "Dramatic Tantrum", PremiumStickerCategory.ANGRY_ATTITUDE, listOf("tantrum", "drama", "no", "angry", "argh"), "Flame orange sweater", "#EA580C"),

        // 27..34: SAD & EMOTIONAL (8)
        item(27, "Crying Big Tears", PremiumStickerCategory.SAD_EMOTIONAL, listOf("cry", "tears", "sob", "sad", "waah"), "Powder blue hoodie", "#60A5FA"),
        item(28, "Puppy Eyes Begging", PremiumStickerCategory.SAD_EMOTIONAL, listOf("please", "beg", "puppy eyes", "cute", "plz"), "Soft grey sweater", "#93C5FD"),
        item(29, "Heartbroken Tears", PremiumStickerCategory.SAD_EMOTIONAL, listOf("heartbroken", "broken", "hurt", "sad", "pain"), "Muted indigo cardigan", "#818CF8"),
        item(30, "Tissue Sniffle", PremiumStickerCategory.SAD_EMOTIONAL, listOf("sniffle", "tissue", "sick", "cry", "sad"), "Pale teal knit", "#38BDF8"),
        item(31, "Disappointed Sigh", PremiumStickerCategory.SAD_EMOTIONAL, listOf("sigh", "disappointed", "ugh", "tired", "sad"), "Slate blue sweater", "#64748B"),
        item(32, "Lonely Hugging Knees", PremiumStickerCategory.SAD_EMOTIONAL, listOf("lonely", "alone", "miss", "sad", "mood"), "Beige oversized hoodie", "#94A3B8"),
        item(33, "Sorry Apology Hands", PremiumStickerCategory.SAD_EMOTIONAL, listOf("sorry", "forgive", "apology", "please", "pout"), "Soft lavender tee", "#A78BFA"),
        item(34, "Sleepy Tearful Yawn", PremiumStickerCategory.SAD_EMOTIONAL, listOf("sleepy", "yawn", "goodnight", "tired", "zzz"), "Starry night pajamas", "#7DD3FC"),

        // 35..42: OMG & SURPRISE (8)
        item(35, "Classic OMG Cheeks", PremiumStickerCategory.OMG_SURPRISE, listOf("omg", "wow", "shocked", "no way", "surprise"), "Electric cyan sweater", "#00E5FF"),
        item(36, "Jaw Dropped Shock", PremiumStickerCategory.OMG_SURPRISE, listOf("jaw drop", "what", "unbelievable", "omg", "whoa"), "Mustard yellow hoodie", "#FACC15"),
        item(37, "Confused Head Tilt", PremiumStickerCategory.OMG_SURPRISE, listOf("confused", "what", "question", "huh", "hmm"), "Mint knitted vest", "#34D399"),
        item(38, "Dramatic Facepalm", PremiumStickerCategory.OMG_SURPRISE, listOf("facepalm", "oh no", "smh", "oof", "bruh"), "Coral red hoodie", "#FB7185"),
        item(39, "Mind Blown Sparks", PremiumStickerCategory.OMG_SURPRISE, listOf("mind blown", "genius", "wow", "boom", "amazing"), "Deep purple jacket", "#C084FC"),
        item(40, "Peek Through Fingers", PremiumStickerCategory.OMG_SURPRISE, listOf("peek", "scared", "nervous", "oops", "shy"), "Warm amber knit", "#FBBF24"),
        item(41, "Startled Surprised Jump", PremiumStickerCategory.OMG_SURPRISE, listOf("startled", "boo", "jump", "scared", "whoa"), "Turquoise hoodie", "#2DD4BF"),
        item(42, "Curious Wide-Eyed Peek", PremiumStickerCategory.OMG_SURPRISE, listOf("curious", "gossip", "tell me", "ooh", "tea"), "Bright magenta jacket", "#F472B6"),

        // 43..50: FASHION & SPECIAL (8)
        item(43, "Headphones Music Vibe", PremiumStickerCategory.FASHION_SPECIAL, listOf("music", "headphones", "vibe", "chill", "song"), "Neon pink bomber & headphones", "#F472B6"),
        item(44, "Royal Crown Superstar", PremiumStickerCategory.FASHION_SPECIAL, listOf("crown", "king", "queen", "vip", "royal", "win"), "Royal velvet cape & gold crown", "#FFD60A"),
        item(45, "Winter Beanie & Scarf", PremiumStickerCategory.FASHION_SPECIAL, listOf("winter", "cold", "cozy", "scarf", "beanie"), "Knitted pom beanie & scarf", "#38BDF8"),
        item(46, "Denim Jacket & Cap", PremiumStickerCategory.FASHION_SPECIAL, listOf("street", "swag", "cap", "denim", "cool"), "Cool denim jacket & cap", "#60A5FA"),
        item(47, "Daisy Clip & Pink Dress", PremiumStickerCategory.FASHION_SPECIAL, listOf("cute", "dress", "flower", "pretty", "fashion"), "Pastel pink dress & daisy clip", "#FF74B8"),
        item(48, "Smartphone Selfie Pose", PremiumStickerCategory.FASHION_SPECIAL, listOf("selfie", "photo", "camera", "peace", "phone"), "Trendy pastel hoodie & phone", "#00F5D4"),
        item(49, "Cozy Morning Coffee", PremiumStickerCategory.FASHION_SPECIAL, listOf("coffee", "tea", "morning", "gm", "cozy"), "Warm cream sweater & mug", "#FBBF24"),
        item(50, "Superstar Sparkles", PremiumStickerCategory.FASHION_SPECIAL, listOf("star", "superstar", "school", "ready", "sparkle"), "Stylish backpack & varsity jacket", "#A855F7"),

        // 51..60: SCHOOL & STUDY (10)
        item(51, "Cute Student & Bag", PremiumStickerCategory.SCHOOL_STUDY, listOf("school", "student", "bag", "backpack", "class", "study"), "Teal & yellow hoodie with backpack", "#2DD4BF"),
        item(52, "Reading Colorful Book", PremiumStickerCategory.SCHOOL_STUDY, listOf("read", "book", "study", "story", "glasses", "library"), "Mint knitted sweater & storybook", "#34D399"),
        item(53, "Writing With Pencil", PremiumStickerCategory.SCHOOL_STUDY, listOf("write", "pencil", "notes", "homework", "study"), "Coral orange cardigan & notebook", "#FB923C"),
        item(54, "School Uniform Pose", PremiumStickerCategory.SCHOOL_STUDY, listOf("uniform", "school", "neat", "student", "bow"), "Navy blazer & plaid bow uniform", "#3B82F6"),
        item(55, "Sleeping On Books", PremiumStickerCategory.SCHOOL_STUDY, listOf("sleep", "books", "tired", "study", "exam", "nap"), "Sky blue hoodie on textbooks", "#60A5FA"),
        item(56, "Celebrating Good Marks", PremiumStickerCategory.SCHOOL_STUDY, listOf("marks", "grade", "star", "pass", "celebrate", "top"), "Sunny yellow sweater & gold star", "#FFD60A"),
        item(57, "Confused With Math", PremiumStickerCategory.SCHOOL_STUDY, listOf("math", "confused", "ruler", "numbers", "exam", "help"), "Lavender knit vest & ruler", "#A78BFA"),
        item(58, "Raising Hand In Class", PremiumStickerCategory.SCHOOL_STUDY, listOf("class", "hand", "question", "answer", "student"), "Royal blue polo sweater", "#2563EB"),
        item(59, "Holding Gold Trophy", PremiumStickerCategory.SCHOOL_STUDY, listOf("trophy", "winner", "prize", "champion", "first"), "Crimson & white varsity jacket", "#EF4444"),
        item(60, "Cute Graduation Pose", PremiumStickerCategory.SCHOOL_STUDY, listOf("graduation", "diploma", "cap", "degree", "congrats"), "Graduation cap, gown & diploma", "#38BDF8"),

        // 61..70: DAILY LIFE (10)
        item(61, "Drinking Milk", PremiumStickerCategory.DAILY_LIFE, listOf("milk", "drink", "healthy", "breakfast", "cute"), "Cream & sky hoodie with milk", "#7DD3FC"),
        item(62, "Eating Melty Pizza", PremiumStickerCategory.DAILY_LIFE, listOf("pizza", "eat", "food", "hungry", "yum", "cheese"), "Red-and-white raglan tee", "#F97316"),
        item(63, "Eating Ice Cream", PremiumStickerCategory.DAILY_LIFE, listOf("ice cream", "cone", "sweet", "summer", "yum"), "Pastel peach summer dress", "#FB7185"),
        item(64, "Holding Cup Of Tea", PremiumStickerCategory.DAILY_LIFE, listOf("tea", "chai", "cup", "mug", "cozy", "warm"), "Oversized mustard knit cardigan", "#F59E0B"),
        item(65, "Brushing Teeth", PremiumStickerCategory.DAILY_LIFE, listOf("brush", "teeth", "morning", "clean", "pajamas"), "Striped blue pajamas & headband", "#2DD4BF"),
        item(66, "Taking A Selfie", PremiumStickerCategory.DAILY_LIFE, listOf("selfie", "photo", "phone", "wink", "peace"), "Trendy purple denim jacket", "#C084FC"),
        item(67, "Watching Mobile Phone", PremiumStickerCategory.DAILY_LIFE, listOf("phone", "mobile", "chat", "watch", "scroll"), "Cozy coral pink sweatshirt", "#F472B6"),
        item(68, "Listening To Music", PremiumStickerCategory.DAILY_LIFE, listOf("music", "headphones", "chill", "song", "vibe"), "Mint & lavender windbreaker", "#00F5D4"),
        item(69, "Cooking Happily", PremiumStickerCategory.DAILY_LIFE, listOf("cook", "chef", "food", "kitchen", "pan"), "White chef hat & striped apron", "#34D399"),
        item(70, "Sleeping With Teddy", PremiumStickerCategory.DAILY_LIFE, listOf("sleep", "teddy", "bedtime", "goodnight", "dream"), "Starry navy-blue pajamas", "#818CF8"),

        // 71..75, 77, 79..80: FRIENDSHIP & FUN (8)
        item(71, "Best Friends Greeting", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("friend", "bestie", "hi", "hello", "wave"), "Yellow & teal colorblock sweater", "#FFD60A"),
        item(72, "Sending Virtual Hug", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("hug", "virtual hug", "cuddle", "warm", "miss you"), "Fluffy pastel lavender sweater", "#C084FC"),
        item(73, "Laughing Joyfully", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("laugh", "haha", "funny", "lol", "bestie"), "Bright mint green hoodie", "#2DD4BF"),
        item(74, "Making Funny Face", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("funny", "silly", "tongue", "goofy", "tease"), "Orange striped sweatshirt", "#FB923C"),
        item(75, "Double Peace Pose", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("peace", "v sign", "cool", "chill", "fun"), "Sky-blue bomber jacket", "#38BDF8"),
        item(77, "Sharing A Heart", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("heart", "share", "love", "care", "gift"), "Cozy pastel pink knit sweater", "#FF4D6D"),
        item(79, "Dancing Happily", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("dance", "party", "happy", "vibe", "fun"), "Pastel rainbow knit cardigan", "#EC4899"),
        item(80, "Friendship Celebration", PremiumStickerCategory.FRIENDSHIP_FUN, listOf("celebrate", "magic", "star", "party", "friends"), "Cheerful turquoise star hoodie", "#00E5FF")
    )

    const val totalCount: Int = 78

    private val byIdMap: Map<String, PremiumStickerItem> = allStickers.associateBy { it.id }

    fun findById(id: String): PremiumStickerItem? = byIdMap[id]

    fun byCategory(category: PremiumStickerCategory): List<PremiumStickerItem> =
        allStickers.filter { it.category == category }

    fun filterStickers(
        query: String,
        filter: StickerGalleryFilter,
        favoriteIds: Set<String>,
        recentIds: List<String>
    ): List<PremiumStickerItem> {
        val baseList = when (filter) {
            StickerGalleryFilter.ALL -> allStickers
            StickerGalleryFilter.RECENT -> recentIds.mapNotNull { byIdMap[it] }
            StickerGalleryFilter.FAVORITES -> allStickers.filter { it.id in favoriteIds }
            StickerGalleryFilter.FUNNY_HAPPY -> byCategory(PremiumStickerCategory.FUNNY_HAPPY)
            StickerGalleryFilter.LOVE_ROMANTIC -> byCategory(PremiumStickerCategory.LOVE_ROMANTIC)
            StickerGalleryFilter.ANGRY_ATTITUDE -> byCategory(PremiumStickerCategory.ANGRY_ATTITUDE)
            StickerGalleryFilter.SAD_EMOTIONAL -> byCategory(PremiumStickerCategory.SAD_EMOTIONAL)
            StickerGalleryFilter.OMG_SURPRISE -> byCategory(PremiumStickerCategory.OMG_SURPRISE)
            StickerGalleryFilter.FASHION_SPECIAL -> byCategory(PremiumStickerCategory.FASHION_SPECIAL)
            StickerGalleryFilter.SCHOOL_STUDY -> byCategory(PremiumStickerCategory.SCHOOL_STUDY)
            StickerGalleryFilter.DAILY_LIFE -> byCategory(PremiumStickerCategory.DAILY_LIFE)
            StickerGalleryFilter.FRIENDSHIP_FUN -> byCategory(PremiumStickerCategory.FRIENDSHIP_FUN)
            StickerGalleryFilter.RGB_TEXT -> emptyList()
        }
        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        if (cleanQuery.isEmpty()) return baseList
        return baseList.filter { item ->
            item.title.lowercase(Locale.ROOT).contains(cleanQuery) ||
                item.category.title.lowercase(Locale.ROOT).contains(cleanQuery) ||
                item.outfitDescription.lowercase(Locale.ROOT).contains(cleanQuery) ||
                item.number.toString() == cleanQuery ||
                item.tags.any { tag -> tag.contains(cleanQuery) }
        }
    }
}

object PremiumStickerPrefs {
    private const val PREFS_NAME = "rakib_premium_stickers_prefs"
    private const val KEY_FAVORITES = "favorite_sticker_ids"
    private const val KEY_RECENTS = "recent_sticker_ids"
    private const val MAX_RECENTS = 24

    private val lock = Any()
    @Volatile
    private var loaded = false

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _recentIds = MutableStateFlow<List<String>>(emptyList())
    val recentIds: StateFlow<List<String>> = _recentIds.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val favSet = prefs.getStringSet(KEY_FAVORITES, emptySet())
                ?.filter { PremiumStickerCatalog.findById(it) != null }
                ?.toSet()
                ?: emptySet()
            val recentRaw = prefs.getString(KEY_RECENTS, "").orEmpty()
            val recentList = recentRaw.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() && PremiumStickerCatalog.findById(it) != null }
                .distinct()
                .take(MAX_RECENTS)
            _favoriteIds.value = favSet
            _recentIds.value = recentList
            loaded = true
        }
    }

    fun isFavorite(context: Context, stickerId: String): Boolean {
        ensureLoaded(context)
        return stickerId in _favoriteIds.value
    }

    fun toggleFavorite(context: Context, stickerId: String): Boolean {
        ensureLoaded(context)
        if (PremiumStickerCatalog.findById(stickerId) == null) return false
        synchronized(lock) {
            val current = _favoriteIds.value.toMutableSet()
            val nowFav = if (stickerId in current) {
                current.remove(stickerId)
                false
            } else {
                current.add(stickerId)
                true
            }
            _favoriteIds.value = current.toSet()
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_FAVORITES, current.toSet())
                .apply()
            return nowFav
        }
    }

    fun recordRecent(context: Context, stickerId: String) {
        ensureLoaded(context)
        if (PremiumStickerCatalog.findById(stickerId) == null) return
        synchronized(lock) {
            val updated = buildList {
                add(stickerId)
                _recentIds.value.forEach { existing ->
                    if (existing != stickerId && size < MAX_RECENTS) {
                        add(existing)
                    }
                }
            }
            _recentIds.value = updated
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_RECENTS, updated.joinToString(","))
                .apply()
        }
    }
}
