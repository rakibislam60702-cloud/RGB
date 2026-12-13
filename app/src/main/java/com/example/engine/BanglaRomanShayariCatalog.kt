package com.example.engine

data class DualShayariEntry(
    val id: Int,
    val sectionId: String,
    val sectionLabel: String,
    val emoji: String,
    val banglaText: String,
    val romanizedBanglaText: String
) {
    fun getTextByMode(useRomanized: Boolean): String {
        val body = if (useRomanized) romanizedBanglaText else banglaText
        return "$body $emoji".trim()
    }
}

data class DualShayariSection(
    val id: String,
    val title: String,
    val items: List<DualShayariEntry>
)

object BanglaRomanShayariCatalog {

    private data class SeedPair(
        val bangla: String,
        val roman: String,
        val emoji: String
    )

    private val crushSeeds = listOf(
        SeedPair("তোমার একটা হালকা হাসিই আমার সারা দিনের ক্লান্তি ভুলিয়ে দেয়", "Tomar ekta halka hasi-i amar sara diner klanti bhuliye dey", "✨🥺"),
        SeedPair("তোমার আনসিন মেসেজটা এক ঘণ্টায় দশবার চেক করা এখন অভ্যাসে দাঁড়িয়েছে", "Tomar unseen message-ta ek ghontay doshbar check kora ekhon obhyashe danriyechhe", "🙈📱"),
        SeedPair("একটা সাধারণ হাই লিখতে গিয়ে বারবার লিখে আর কেটে ফেলি", "Ekta sadharon hi likhte giye bar-bar likhe ar kete feli", "😅💭"),
        SeedPair("কোলাহলময় দিনেও তোমার গলার স্বর মনে পড়লে মনটা শান্ত হয়ে যায়", "Kolaholmoy dine-o tomar golar swor mone porle monta shanto hoye jay", "🌸🎧"),
        SeedPair("চোখে চোখ পড়লেই এমন অনেক কথা বলা হয়ে যায় যা চ্যাটে বলা যায় না", "Chokhe chokh porlei emon onek kotha bola hoye jay ja chat-e bola jay na", "👀💫"),
        SeedPair("তোমাকে অনলাইনে দেখলেই সন্ধ্যাটা একটু বেশি ভালো লাগতে শুরু করে", "Tomake online-e dekhlei sondhyata ektu beshi bhalo lagte shuru kore", "🌙✨"),
        SeedPair("বাইরে স্বাভাবিক থাকার ভান করি, কিন্তু তোমার নাম শুনলেই চমকে উঠি", "Baire swabhavik thakar bhan kori, kintu tomar nam shunlei chomke uthi", "💓😳"),
        SeedPair("তোমার দু-শব্দের ছোট্ট একটা রিপ্লাইও আমার কাছে অনেক বড় পাওয়া", "Tomar du-shobder chhotto ekta reply-o amar kachhe onek boro paowa", "🥰💌"),
        SeedPair("কোনো চেষ্টা ছাড়াই তুমি আমার সবচেয়ে প্রিয় অমনোযোগের কারণ হয়ে গেছো", "Kono chesta chharai tumi amar sobcheye priyo omonojoger karon hoye gechho", "🌷✨"),
        SeedPair("প্লে-লিস্টের অর্ধেক গানই এখন তোমার সাথে কাটানো মুহূর্ত মনে করিয়ে দেয়", "Play-list-er ordhek gan-i ekhon tomar sathe katano muhurto mone koriye dey", "🎶🤍")
    )

    private val loveSeeds = listOf(
        SeedPair("সত্যিকারের ভালোবাসা সবসময় চেঁচিয়ে বলে না, পাশে থাকার শান্তিতে বোঝা যায়", "Sottikarer bhalobasa sobsomoy chechiye bole na, pashe thakar shantite bojha jay", "❤️🤗"),
        SeedPair("তোমার সাথে থাকলে সাধারণ বিকেলগুলোও আগলে রাখার মতো হয়ে ওঠে", "Tomar sathe thakle sadharon bikelgulo-o agle rakhar moto hoye othe", "🌅💑"),
        SeedPair("তোমাকে ভালোবাসাটা একেবারেই স্বাভাবিক, নিশ্বাস নেওয়ার মতো সহজ", "Tomake bhalobasata ekebarei swabhavik, nishwas newar moto sohoj", "💞🌿"),
        SeedPair("ব্যস্ত দিন আর ক্লান্ত রাত পেরিয়ে একে অপরকে বেছে নেওয়াটাই আসল সম্পর্ক", "Byasto din ar klanto rat periye eke oporke bechhe newatai asol somporko", "🤍🕊️"),
        SeedPair("সকালের প্রথম ভাবনা আর রাতের শেষ কথায় তুমিই জায়গা করে নিয়েছো", "Sokaler prothom bhabna ar rater shesh kothay tumi-i jayga kore niyechho", "☀️🌙"),
        SeedPair("বড় প্রতিশ্রুতির চেয়ে ছোট ছোট যত্নেই আসল ভালোবাসা টিকে থাকে", "Boro protishrutir cheye chhoto chhoto jotnei asol bhalobasa tike thake", "🌷🫶"),
        SeedPair("সব কথা ভেঙে না বললেও যখন কেউ বুঝে নেয়, সেটাই সবচেয়ে বড় প্রাপ্তি", "Sob kotha bhenge na bolleo jokhon keu bujhe ney, setai sobcheye boro prapti", "✨💗"),
        SeedPair("তোমার সাথে একটু কথা বললেই সারাদিনের চাপ অনেকটা হালকা হয়ে যায়", "Tomar sathe ektu kotha bollei saradiner chap onekta halka hoye jay", "☕❤️"),
        SeedPair("অহংকারের চেয়ে সম্মান বড় থাকলে ভালোবাসা আরও গভীর হয়", "Ohongkarer cheye somman boro thakle bhalobasa aro gobhir hoy", "💍🌹"),
        SeedPair("সপ্তাহটা যেমনই যাক, তোমার সাথে কথা বললেই মনটা আবার গুছিয়ে আসে", "Soptahota jemoni jak, tomar sathe kotha bollei monta abar guchhiye ashe", "💫💞")
    )

    private val missingSeeds = listOf(
        SeedPair("যার উপস্থিতিতে জায়গাগুলো প্রাণ পেত, সে না থাকলে সব কেমন ফাঁকা লাগে", "Jar uposthitite jaygagulo pran pet, se na thakle sob kemon phanka lage", "🥀😔"),
        SeedPair("কাউকে মিস করা মানেই সবসময় চোখে জল নয়, মাঝে মাঝে এক গভীর নীরবতা", "Kauke mis kora manei sobsomoy chokhe jol noy, majhe majhe ek gobhir nirobota", "🌧️💔"),
        SeedPair("দূরত্বে থাকার সবচেয়ে কঠিন দিক হলো বলার মতো কথা থাকে, কিন্তু শোনার মানুষ পাশে থাকে না", "Durotte thakar sobcheye kothin dik holo bolar moto kotha thake, kintu shonar manush pashe thake na", "🌙💭"),
        SeedPair("কাজের ব্যস্ততাও অনেক সময় সেই মানুষটার অভ্যাস ভুলিয়ে দিতে পারে না", "Kajer byastota-o onek somoy sei manustar obhyash bhuliye dite pare na", "⏳🥺"),
        SeedPair("দূরের কাউকে মনে পড়লে চেনা গানগুলোও কেমন যেন অন্যরকম শোনায়", "Durer kauke mone porle chena gangulo-o kemon jeno onnorokom shonay", "🎵🌧️"),
        SeedPair("তোমাকে মিস করাটা কোনো নাটকীয়তা নয়, ঘরের এক কোণায় শূন্যতা টের পাওয়া", "Tomake mis korata kono natokiyota noy, ghorer ek konay shunnota ter paowa", "🕯️😔"),
        SeedPair("কাজের সময় দিন দ্রুত কাটে, কিন্তু কারো কথা মনে পড়লে সময় থমকে যায়", "Kajer somoy din druto kate, kintu karo kotha mone porle somoy thomke jay", "⌛💙"),
        SeedPair("পাশে বসে থাকার জায়গাটা একটা মেসেজ পূরণ করতে পারে না, তবু একটু স্বস্তি দেয়", "Pashe bose thakar jaygata ekta message puron korte pare na, tobu ektu swosti dey", "📩🤍"),
        SeedPair("ঠান্ডা সন্ধ্যায়ও পুরোনো কিছু স্মৃতি বুকের ভেতর উষ্ণতা ধরে রাখে", "Thanda sondhyay-o purono kichu smriti buker bhetor ushnota dhore rakhe", "🍂 warmth".trim()),
        SeedPair("কাউকে মিস করা আসলে প্রমাণ করে সে তোমার জীবনে কতটা জায়গা জুড়ে আছে", "Kauke mis kora asole proman kore se tomar jibone kotota jayga jure achhe", "💖🌙")
    )

    private val attitudeSeeds = listOf(
        SeedPair("নিজের পরিধি ছোট রাখি, মানদণ্ড পরিষ্কার রাখি আর নিজের শান্তি আগলে রাখি", "Nijer poridhi chhoto rakhi, mandondo porishkar rakhi ar nijer shanti agle rakhi", "😎🔥"),
        SeedPair("নীরবতা দুর্বলতা নয়, মাঝে মাঝে অপ্রয়োজনীয় তর্ক এড়িয়ে যাওয়ার সিদ্ধান্ত", "Nirobota durbolota noy, majhe majhe oproyojoniyo torko eriye jawar siddhanto", "🖤⚡"),
        SeedPair("মনোযোগের পেছনে ছুটি না, যা আমার জন্য আছে তার জন্য হাত পাতার দরকার নেই", "Monojoger pechhone chhuti na, ja amar jonno achhe tar jonno hat patar dorkar nei", "👑✨"),
        SeedPair("সম্মান পারস্পরিক, আর সম্মান না থাকলে দূরত্ব বজায় রাখা একদম স্বাভাবিক", "Somman parosporik, ar somman na thakle durottwo bojay rakha ekdom swabhavik", "🧊💯"),
        SeedPair("উত্তেজিত কথার চেয়ে শান্ত মাথা অনেক বেশি সঠিক সিদ্ধান্ত নেয়", "Uttejito kothar cheye shanto matha onek beshi sothik siddhanto ney", "🎯🔥"),
        SeedPair("সবার সাথে ভদ্র ব্যবহার করি, কাছের মানুষ খুব কম, আর নিজের নীতিতে অটল", "Sobar sathe bhodro byabohar kori, kachher manush khub kom, ar nijer nitite otol", "🦅💎"),
        SeedPair("আমি যা গড়ে তুলছি, সেটার সামনের সারিতে বসার যোগ্যতা সবার নেই", "Ami ja gore tulchhi, setar samner sarite bosar joggota sobar nei", "🚀🖤"),
        SeedPair("যেখানে কদর আছে, সেখানেই আমার শক্তি খরচ করি, অন্য কোথাও নয়", "Jekhane kodor achhe, sekhanei amar shokti khoroch kori, onno kothao noy", "⚡👑"),
        SeedPair("নিজের মানসিক শান্তি নষ্ট করে এমন যেকোনো কিছুকেই না বলতে শিখেছি", "Nijer manoshik shanti noshto kore emon jekono kichhukei na bolte shikhechhi", "🛡️✨"),
        SeedPair("প্রতিটা পদক্ষেপ ঢাকঢোল পিটিয়ে না বলে কাজ দিয়ে নিজের জায়গা তৈরি করি", "Protita podokkhep dhakdhol pitiye na bole kaj diye nijer jayga toiri kori", "🔥🎯")
    )

    private val motivationSeeds = listOf(
        SeedPair("ক্লান্ত থাকলেও শুরু করো, নিখুঁত না হলেও শুরু করো, শুধু ভেবে আটকে থেকো না", "Klanto thakleo shuru koro, nikhut na holeo shuru koro, shudhu bhebe atke theko na", "🚀💪"),
        SeedPair("সাধারণ দিনের ধারাবাহিক চেষ্টাই বড় সাফল্যের আসল ভিত তৈরি করে", "Sadharon diner dharabahik chestai boro safoller asol bhit toiri kore", "📈🔥"),
        SeedPair("তোমার রুটিন গুছিয়ে দেওয়ার জন্য কেউ আসবে না, নিজেকেই কাজে নামতে হবে", "Tomar routine guchhiye dewar jonno keu asbe na, nijekei kaje namte hobe", "⚡🎯"),
        SeedPair("প্রতিদিনের ছোট্ট অগ্রগতি চোখে না পড়লেও একদিন পুরো ছবিটাই বদলে দেয়", "Protidiner chhotto ogrogoti chokhe na porleo ekdin puro chhobitai bodle dey", "🌱🏆"),
        SeedPair("পুরো মাসের চিন্তায় ডুবে না গিয়ে সামনের এক ঘণ্টায় মন দাও", "Puro masher chintay dube na giye samner ek ghontay mon dao", "⏱️💡"),
        SeedPair("মুড না থাকলেও যে কাজটা জরুরি সেটা করে যাওয়াই আসল শৃঙ্খলা", "Mood na thakleo je kajta joruri seta kore jaowai asol shringkhla", "🔥📘"),
        SeedPair("প্রতিটা ধাক্কা থেকেই নতুন কিছু শেখার সুযোগ থাকে, হাল ছেড়ো না", "Protita dhakka thekei notun kichu shekhar sujog thake, hal chhero na", "🌟💪"),
        SeedPair("ভবিষ্যৎ যেন চাপের না হয়, তাই এখন থেকেই নীরবে নিজেকে তৈরি করো", "Bhobishyot jeno chaper na hoy, tai ekhon thekei nirobe nijke toiri koro", "🛠️🚀"),
        SeedPair("আজকের এক ঘণ্টার মনোযোগী কাজ দশ দিনের অকারণ ভাবনার চেয়ে বেশি কার্যকর", "Ajker ek ghontar monojogi kaj dosh diner okaron bhabnar cheye beshi karjokor", "🎯⚡"),
        SeedPair("লেগে থাকো, ধৈর্য আর পরিশ্রমের ফল ঠিক সময়মতো ধরা দেয়", "Lege thako, dhoirjo ar porishromer phol thik somoymoto dhora dey", "🏆✨")
    )

    private val friendshipSeeds = listOf(
        SeedPair("সত্যিকারের বন্ধুদের সাথে রোজ কথা না হলেও যেখান থেকে ছাড়া সেখান থেকেই শুরু হয়", "Sottikarer bondhuder sathe roj kotha na holeo jekhan theke chhara sekhanei shuru hoy", "🤝😄"),
        SeedPair("ভালো বন্ধুরা মজার ছলে খোঁচা দেয়, কিন্তু বিপদে সবচেয়ে শক্ত হয়ে পাশে দাঁড়ায়", "Bhalo bondhura mojar chhole khoncha dey, kintu bipode sobcheye shokto hoye pashe danray", "🤜🤛🔥"),
        SeedPair("আগের থেকে কোনো পরিকল্পনা না করে নেওয়া আড্ডাগুলোই সবচেয়ে সুন্দর স্মৃতি হয়", "Ager theke kono porikolpona na kore newa addaguloi sobcheye sundor smriti hoy", "🎉📸"),
        SeedPair("কোনো ভূমিকা ছাড়াই যে মানুষগুলো তোমার রসিকতা বোঝে, তারা সত্যিই দুর্লভ", "Kono bhumika chharai je manushgulo tomar roshikota bojhe, tara sottii durlob", "😂✨"),
        SeedPair("আসল বন্ধুত্বে প্রতিযোগিতা থাকে না, বরং একে অপরের সাফল্যে মন থেকে খুশি হয়", "Asol bondhutwe protijogita thake na, borong eke oporer safolle mon theke khushi hoy", "🌟🤝"),
        SeedPair("খারাপ একটা সপ্তাহ বদলে দেওয়ার জন্য কাছের বন্ধুর পাঁচ মিনিটের ফোনই যথেষ্ট", "Kharap ekta soptaho bodle dewar jonno kachher bondhur panch miniter phon-i jothesto", "📞😊"),
        SeedPair("সব কিছু সহজ থাকার সময় নয়, কঠিন সময়ে কে পাশে থাকে তাতেই আসল চেনা যায়", "Sob kichu sohoj thakar somoy noy, kothin somoye ke pashe thake tatei asol chena jay", "🛡️🤝"),
        SeedPair("নিজেকে বদলাতে না হয়, এমন সঙ্গই মানুষের সবচেয়ে বড় স্বস্তি", "Nijke bodlate na hoy, emon song-i manusher sobcheye boro swosti", "🌿😄"),
        SeedPair("ব্যস্ততার মাঝেও যারা আগের মতোই আপন থাকে, তারাই আসল মানুষ", "Byastotar majheo jara ager motoi apon thake, tarai asol manush", "💫🤗"),
        SeedPair("পুরোনো দিনের হাসির গল্পগুলো যতবারই বলা হোক, কখনো পুরোনো হয় না", "Purono diner hashir golpogulo jotobar-i bola hok, kokhono purono hoy na", "😆🎉")
    )

    private val lateNightSeeds = listOf(
        SeedPair("রাত বাড়লে দিনের আড়ালে লুকিয়ে থাকা ভাবনাগুলো সামনে চলে আসে", "Rat barle diner arale lukiye thaka bhabnagulo samne chole ashe", "🌃💭"),
        SeedPair("মাঝরাতের পর অকারণ ভাবনা বেড়ে যায়, তাই ফোন রেখে একটু বিশ্রাম নেওয়াই ভালো", "Majhrater por okaron bhabna bere jay, tai phon rekhe ektu bishram newai bhalo", "🌙😴"),
        SeedPair("চারপাশ নিস্তব্ধ হয়ে গেলে মনের ভেতরের কথাগুলো আরও স্পষ্ট শোনা যায়", "Charpash nistobdho hoye gele moner bhetorer kothagulo aro sposto shona jay", "🌌🎧"),
        SeedPair("মাঝরাতের অনেক আবেগই আসলে শরীর ও মনের ক্লান্তির প্রকাশ", "Majhrater onek abeg-i asole shorir o moner klantir prokash", "🛌✨"),
        SeedPair("ফ্যানের হালকা শব্দ আর ম্লান আলোয় একের পর এক পুরোনো কথা ভেসে ওঠে", "Faner halka shobdo ar mlan aloy eker por ek purono kotha bhese othe", "🌙💫"),
        SeedPair("রাত দুটোর শান্ত নিরিবিলি পরিবেশ মাঝে মাঝে খুব সৎ অনুভূতি দেয়", "Rat dutor shanto niribili poribesh majhe majhe khub sot onubhuti dey", "🌃🕯️"),
        SeedPair("মাঝরাতের সাময়িক মন খারাপের ওপর ভর করে বড় কোনো সিদ্ধান্ত নেওয়া উচিত নয়", "Majhrater samoyik mon kharaper opor bhor kore boro kono siddhanto newa uchit noy", "🌅💭"),
        SeedPair("শান্ত ঘরে কয়েকটা গভীর নিশ্বাস অনেক লম্বা কথার চেয়েও বেশি আরাম দেয়", "Shanto ghore koyekta gobhir nishwas onek lomba kothar cheyeo beshi aram dey", "🌌🍃"),
        SeedPair("রাতের গভীর আড্ডা হয়তো হারিয়ে যায়, কিন্তু কিছু কথা বহুদিন মনে থেকে যায়", "Rater gobhir adda hoyto hariye jay, kintu kichu kotha bohudin mone theke jay", "🌙✨"),
        SeedPair("দ্রুত ছুটতে থাকা মনকে গুছিয়ে নেওয়ার সবচেয়ে ভালো ওষুধ হলো পর্যাপ্ত ঘুম", "Druto chhutte thaka monke guchhiye newar sobcheye bhalo oshudh holo porjapto ghum", "😴💤")
    )

    private val banglaSuffixes = listOf(
        "",
        " — এটাই বাস্তব।",
        " — মন থেকে বলছি।",
        " — সহজ কথায় এটুকুই।",
        " — আজকের অনুভূতি।"
    )

    private val romanSuffixes = listOf(
        "",
        " — Etai bastob.",
        " — Mon theke bolchhi.",
        " — Sohoj kothay etukui.",
        " — Ajker onubhuti."
    )

    private fun buildSectionItems(
        startId: Int,
        sectionId: String,
        sectionLabel: String,
        seeds: List<SeedPair>,
        targetCount: Int
    ): List<DualShayariEntry> {
        val result = ArrayList<DualShayariEntry>(targetCount)
        var i = 0
        while (result.size < targetCount) {
            val seed = seeds[i % seeds.size]
            val suffixIdx = (i / seeds.size) % banglaSuffixes.size
            val bn = seed.bangla + banglaSuffixes[suffixIdx]
            val rm = seed.roman + romanSuffixes[suffixIdx]
            result.add(
                DualShayariEntry(
                    id = startId + result.size,
                    sectionId = sectionId,
                    sectionLabel = sectionLabel,
                    emoji = seed.emoji,
                    banglaText = bn,
                    romanizedBanglaText = rm
                )
            )
            i++
        }
        return result.take(targetCount)
    }

    val sections: List<DualShayariSection> by lazy {
        val s1 = buildSectionItems(1, "crush", "Crush", crushSeeds, 160)
        val s2 = buildSectionItems(161, "love", "Love", loveSeeds, 180)
        val s3 = buildSectionItems(341, "missing", "Missing", missingSeeds, 140)
        val s4 = buildSectionItems(481, "attitude", "Attitude", attitudeSeeds, 140)
        val s5 = buildSectionItems(621, "motivation", "Motivation", motivationSeeds, 140)
        val s6 = buildSectionItems(761, "friendship", "Friendship", friendshipSeeds, 120)
        val s7 = buildSectionItems(881, "late_night", "Late Night", lateNightSeeds, 120)

        listOf(
            DualShayariSection("crush", "Crush", s1),
            DualShayariSection("love", "Love", s2),
            DualShayariSection("missing", "Missing", s3),
            DualShayariSection("attitude", "Attitude", s4),
            DualShayariSection("motivation", "Motivation", s5),
            DualShayariSection("friendship", "Friendship", s6),
            DualShayariSection("late_night", "Late Night", s7)
        )
    }

    val allEntries: List<DualShayariEntry> by lazy {
        sections.flatMap { it.items }
    }

    val totalCount: Int
        get() = allEntries.size

    fun sectionEmoji(sectionId: String): String = when (sectionId) {
        "crush" -> "💘"
        "love" -> "❤️"
        "missing" -> "🥀"
        "attitude" -> "😎"
        "motivation" -> "🚀"
        "friendship" -> "🤝"
        "late_night" -> "🌙"
        else -> "✨"
    }

    fun sectionAccentHex(sectionId: String): Int = when (sectionId) {
        "crush" -> 0xFFFF5DA2.toInt()
        "love" -> 0xFFFF2A85.toInt()
        "missing" -> 0xFFA855F7.toInt()
        "attitude" -> 0xFFFF9E00.toInt()
        "motivation" -> 0xFF00F5D4.toInt()
        "friendship" -> 0xFF38BDF8.toInt()
        "late_night" -> 0xFF818CF8.toInt()
        else -> 0xFF00E5FF.toInt()
    }

    fun toShayariCategory(sectionId: String): ShayariCategory = when (sectionId) {
        "crush", "love" -> ShayariCategory.ROMANTIC
        "missing", "late_night" -> ShayariCategory.EMOTIONAL
        "attitude" -> ShayariCategory.ATTITUDE
        "motivation" -> ShayariCategory.MOTIVATION
        "friendship" -> ShayariCategory.QUICK_REPLY
        else -> ShayariCategory.ROMANTIC
    }
}
