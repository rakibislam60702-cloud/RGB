package com.example

import com.example.engine.BengaliTransliterator
import com.example.engine.LanguageDetector
import com.example.engine.MultilingualSuggestionEngine
import com.example.engine.SmartWordPredictor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MultilingualSuggestionEngineTest {

    @Before
    fun setUp() {
        MultilingualSuggestionEngine.resetInMemoryStateForTesting()
    }

    @Test
    fun `english continuous predictions, bigrams, and spell correction return top 3`() {
        val firstChar = SmartWordPredictor.predict("h", "en")
        assertTrue(firstChar.suggestions.isNotEmpty())
        assertTrue(firstChar.suggestions.size <= 3)

        val hello = SmartWordPredictor.predict("hello", "en")
        assertTrue(hello.suggestions.contains("hello"))
        assertEquals(5, hello.currentTokenLength)

        val howAre = SmartWordPredictor.predict("how are ", "en")
        assertTrue(howAre.suggestions.isNotEmpty())
        assertTrue(howAre.suggestions.first().startsWith("you"))
        assertEquals(0, howAre.currentTokenLength)

        val good = SmartWordPredictor.predict("good ", "en")
        assertEquals("morning", good.suggestions.first())

        val typoHello = SmartWordPredictor.predict("helo", "en")
        assertEquals("hello", typoHello.suggestions.first())

        val typoMorning = SmartWordPredictor.predict("good mornig", "en")
        assertEquals("morning", typoMorning.suggestions.first())
    }

    @Test
    fun `bengali unicode continuous typing, next word bigrams, and typo fixes work`() {
        val step1 = SmartWordPredictor.predict("আমি ", "bn")
        assertTrue(step1.suggestions.contains("ভালো"))

        val step2 = SmartWordPredictor.predict("আমি ভালো ", "bn")
        assertEquals("আছি", step2.suggestions.first())

        val step3 = SmartWordPredictor.predict("তুমি কেমন ", "bn")
        assertTrue(step3.suggestions.any { it.startsWith("আছো") })

        val step4 = SmartWordPredictor.predict("আমার নাম ", "bn")
        assertEquals("রাকিব", step4.suggestions.first())

        val typoValo = SmartWordPredictor.predict("ভাল", "bn")
        assertEquals("ভালো", typoValo.suggestions.first())

        val typoKeyboard = SmartWordPredictor.predict("কিবোট", "bn")
        assertEquals("কিবোর্ড", typoKeyboard.suggestions.first())
    }

    @Test
    fun `romanized bengali transliteration handles spelling variations and full phrases in bengali mode`() {
        val ami = SmartWordPredictor.predict("ami", "bn")
        assertEquals("আমি", ami.suggestions.first())
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, ami.detectedLanguage)

        val amiValoSpace = SmartWordPredictor.predict("ami valo ", "bn")
        assertEquals("আছি", amiValoSpace.suggestions.first())

        val amiValoAchi = SmartWordPredictor.predict("ami valo achi", "bn")
        assertEquals("আছি", amiValoAchi.suggestions.first())

        val bhaloVariant = SmartWordPredictor.predict("bhalo", "bn")
        assertEquals("ভালো", bhaloVariant.suggestions.first())

        val tumiKemon = SmartWordPredictor.predict("tumi kemon ", "bn")
        assertTrue(tumiKemon.suggestions.any { it.startsWith("আছো") })

        val tumiKemonAcho = SmartWordPredictor.predict("tumi kemon acho", "bn")
        assertEquals("আছো", tumiKemonAcho.suggestions.first())

        val tomakeBhalobashi = SmartWordPredictor.predict("ami tomake bhalobashi", "bn")
        assertEquals("ভালোবাসি", tomakeBhalobashi.suggestions.first())

        val amarNamRakib = SmartWordPredictor.predict("amar nam rakib", "bn")
        assertEquals("রাকিব", amarNamRakib.suggestions.first())

        // VIP Banglish (`bn_en`) continues to enforce strictly Romanized output
        val vipBanglish = SmartWordPredictor.predict("ami", "bn_en")
        assertTrue(vipBanglish.suggestions.isNotEmpty())
        assertFalse(vipBanglish.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })
    }

    @Test
    fun `english mode returns strictly latin suggestions for tumi and ami while bengali script returns bengali`() {
        // Test 1: tumi in English mode -> Latin/English suggestions only
        val tumiEn = SmartWordPredictor.predict("tumi", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, tumiEn.detectedLanguage)
        assertTrue(tumiEn.suggestions.isNotEmpty())
        assertFalse((tumiEn.suggestions + tumiEn.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })
        assertTrue(tumiEn.suggestions.any { it.equals("tumi", ignoreCase = true) })

        // Test 2: তুমি -> Bengali script suggestions
        val tumiBn = SmartWordPredictor.predict("তুমি", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, tumiBn.detectedLanguage)
        assertTrue(tumiBn.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })

        val tumiBnInEnMode = SmartWordPredictor.predict("তুমি", "en")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, tumiBnInEnMode.detectedLanguage)
        assertTrue(tumiBnInEnMode.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })

        // Test 3: ami in English mode -> Latin/English suggestions only
        val amiEn = SmartWordPredictor.predict("ami", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, amiEn.detectedLanguage)
        assertTrue(amiEn.suggestions.isNotEmpty())
        assertFalse((amiEn.suggestions + amiEn.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })
        assertTrue(amiEn.suggestions.any { it.equals("ami", ignoreCase = true) })

        // Test 4: আমি -> Bengali script suggestions
        val amiBn = SmartWordPredictor.predict("আমি", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, amiBn.detectedLanguage)
        assertTrue(amiBn.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })

        val amiBnInEnMode = SmartWordPredictor.predict("আমি", "en")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, amiBnInEnMode.detectedLanguage)
        assertTrue(amiBnInEnMode.suggestions.any { BengaliTransliterator.containsBengaliScript(it) })

        // Test 5: Switching between English and Bengali modes keeps transliteration intact in Bengali mode
        val tumiSpaceEn = SmartWordPredictor.predict("tumi ", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, tumiSpaceEn.detectedLanguage)
        assertFalse((tumiSpaceEn.suggestions + tumiSpaceEn.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })

        val tumiInBnMode = SmartWordPredictor.predict("tumi", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, tumiInBnMode.detectedLanguage)
        assertEquals("তুমি", tumiInBnMode.suggestions.first())
    }

    @Test
    fun `hindi devanagari predictions, phrases, and spelling corrections work`() {
        val namaste = SmartWordPredictor.predict("नमस्ते", "hi")
        assertTrue(namaste.suggestions.contains("नमस्ते"))
        assertTrue(namaste.suggestedEmojis.contains("🙏"))

        val aapKaise = SmartWordPredictor.predict("आप कैसे ", "hi")
        assertTrue(aapKaise.suggestions.any { it.startsWith("हैं") })

        val mujheAccha = SmartWordPredictor.predict("मुझे अच्छा ", "hi")
        assertTrue(mujheAccha.suggestions.any { it.startsWith("लगा") })

        val typoNamaste = SmartWordPredictor.predict("नमसते", "hi")
        assertEquals("नमस्ते", typoNamaste.suggestions.first())
    }

    @Test
    fun `mixed bengali english and roman bengali english switch dynamically per token`() {
        val amiPart = SmartWordPredictor.predict("ami", "bn")
        assertEquals("আমি", amiPart.suggestions.first())

        val goodPart = SmartWordPredictor.predict("ami good", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, goodPart.detectedLanguage)
        assertTrue(goodPart.suggestions.any { it.equals("good", ignoreCase = true) })

        val achiPart = SmartWordPredictor.predict("ami good achi", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.ROMAN_BENGALI, achiPart.detectedLanguage)
        assertEquals("আছি", achiPart.suggestions.first())

        val tumiVery = SmartWordPredictor.predict("তুমি very", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, tumiVery.detectedLanguage)
        assertTrue(tumiVery.suggestions.contains("very"))

        val tumiVeryBhalo = SmartWordPredictor.predict("তুমি very ভালো", "bn")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, tumiVeryBhalo.detectedLanguage)
        assertTrue(tumiVeryBhalo.suggestions.contains("ভালো"))

        val helloKemon = SmartWordPredictor.predict("hello কেমন আছো", "en")
        assertEquals(LanguageDetector.DetectedLanguage.BENGALI, helloKemon.detectedLanguage)
        assertTrue(helloKemon.suggestions.any { it.startsWith("আছো") })
    }

    @Test
    fun `long multi-word sentence never stops updating through typing, space, and deletion`() {
        val longSentence = "Today I woke up early in the morning and met my friend at the coffee shop near home and now "
        val afterLongSpace = SmartWordPredictor.predict(longSentence, "en")
        assertEquals(3, afterLongSpace.suggestions.size)

        val midWord = SmartWordPredictor.predict(longSentence + "morn", "en")
        assertTrue(midWord.suggestions.contains("morning"))
        assertEquals(4, midWord.currentTokenLength)

        // Simulating backspace to 1 char updates smoothly
        val backspaced = SmartWordPredictor.predict(longSentence + "m", "en")
        assertTrue(backspaced.suggestions.isNotEmpty())
        assertEquals(1, backspaced.currentTokenLength)

        // Simulating cursor moved mid-sentence (substring before cursor)
        val cursorMovedBefore = "Today I woke up good "
        val cursorPred = SmartWordPredictor.predict(cursorMovedBefore, "en")
        assertEquals("morning", cursorPred.suggestions.first())
    }

    @Test
    fun `contextual emoji suggestions cover prompt keywords in english and bengali`() {
        assertEquals(listOf("❤️", "🥰", "😍"), SmartWordPredictor.predict("I love", "en").suggestedEmojis)
        assertEquals(listOf("😊", "😄", "😁"), SmartWordPredictor.predict("happy ", "en").suggestedEmojis)
        assertEquals(listOf("😢", "😭", "💔"), SmartWordPredictor.predict("feeling sad", "en").suggestedEmojis)
        assertEquals(listOf("👍", "💯", "❤️"), SmartWordPredictor.predict("good ", "en").suggestedEmojis)
        assertEquals(listOf("🙏", "😊", "❤️"), SmartWordPredictor.predict("thanks ", "en").suggestedEmojis)
        assertEquals(listOf("🎂", "🎉", "🎁"), SmartWordPredictor.predict("happy birthday ", "en").suggestedEmojis)
        assertEquals(listOf("❤️", "🥰", "😍"), SmartWordPredictor.predict("অনেক ভালোবাসা", "bn").suggestedEmojis)
        assertEquals(listOf("🙏", "😊", "❤️"), SmartWordPredictor.predict("ধন্যবাদ ", "bn").suggestedEmojis)
    }

    @Test
    fun `tapping a suggestion trains personalized ranking without auto overwriting text`() {
        MultilingualSuggestionEngine.recordSuggestionAccepted(
            context = null,
            textBeforeToken = "Good ",
            acceptedWord = "evening",
            languageId = "en"
        )
        val afterLearning = SmartWordPredictor.predict("Good ", "en")
        assertEquals("evening", afterLearning.suggestions.first())
        assertEquals(3, afterLearning.suggestions.size)
    }

    @Test
    fun `three-word preceding context boosts 4-gram continuations and suppresses repeated recent words`() {
        val enFourGram = SmartWordPredictor.predict("nice to meet ", "en")
        assertEquals("you", enFourGram.suggestions.first())
        assertFalse(enFourGram.suggestions.contains("meet"))

        val howAreYou = SmartWordPredictor.predict("how are you ", "en")
        assertTrue(howAreYou.suggestions.contains("doing") || howAreYou.suggestions.contains("today"))
        assertFalse(howAreYou.suggestions.contains("you"))

        val bnFourGram = SmartWordPredictor.predict("আমি খুব ভালো ", "bn")
        assertEquals("আছি", bnFourGram.suggestions.first())
        assertFalse(bnFourGram.suggestions.contains("ভালো"))

        val bnLocationFourGram = SmartWordPredictor.predict("তুমি এখন কোথায় ", "bn")
        assertTrue(bnLocationFourGram.suggestions.contains("আছো"))
    }

    @Test
    fun `autocorrect preserves proper names, slang, abbreviations, and intentional spellings without forcing overwrite`() {
        // Mid-sentence capitalized proper name is preserved first
        val properName = SmartWordPredictor.predict("Hello Tahmid", "en")
        assertEquals("Tahmid", properName.suggestions.first())

        val knownName = SmartWordPredictor.predict("my friend Sadia", "en")
        assertEquals("Sadia", knownName.suggestions.first())

        // Common slang & abbreviations stay preserved at #1
        for (slang in listOf("brb", "omg", "idk", "lol", "asap", "tbh", "plz", "msg")) {
            val res = SmartWordPredictor.predict("ok $slang", "en")
            assertEquals("Expected $slang to remain #1", slang, res.suggestions.first())
        }

        // Intentional expressive elongation is preserved at #1
        val expressive = SmartWordPredictor.predict("hellooo", "en")
        assertEquals("hellooo", expressive.suggestions.first())
    }

    @Test
    fun `romanized bengali ranks multiple transliterations in bengali mode and english mode stays latin`() {
        val kothay = SmartWordPredictor.predict("kothay", "bn")
        assertTrue(kothay.suggestions.contains("কোথায়"))

        val kemonAcho = SmartWordPredictor.predict("Kemon acho", "bn")
        assertTrue(kemonAcho.suggestions.contains("আছো"))

        // English words mixed inside sentence stay English without forced Bengali conversion
        val englishStay = SmartWordPredictor.predict("Ami tomorrow office", "en")
        assertEquals(LanguageDetector.DetectedLanguage.ENGLISH, englishStay.detectedLanguage)
        assertTrue(englishStay.suggestions.any { it.equals("office", ignoreCase = true) })
        assertFalse((englishStay.suggestions + englishStay.extraSuggestions).any { BengaliTransliterator.containsBengaliScript(it) })

        // Multiple Romanized transliteration options available in Bengali mode primary + overflow
        val bhalo = SmartWordPredictor.predict("valo", "bn")
        val allBhalo = bhalo.suggestions + bhalo.extraSuggestions
        assertTrue(allBhalo.contains("ভালো"))
        assertTrue(allBhalo.contains("ভালোবাসি"))
    }

    @Test
    fun `empty input and punctuation boundaries are handled without false token replacement`() {
        val empty = SmartWordPredictor.predict("", "en")
        assertEquals(0, empty.currentTokenLength)
        assertTrue(empty.suggestedEmojis.isEmpty())
        assertEquals(3, empty.suggestions.size)

        val spacesOnly = SmartWordPredictor.predict("   ", "bn")
        assertEquals(0, spacesOnly.currentTokenLength)
        assertTrue(spacesOnly.suggestedEmojis.isEmpty())

        val commaBoundary = SmartWordPredictor.predict("Hello,", "en")
        assertEquals(0, commaBoundary.currentTokenLength)
        assertTrue(commaBoundary.suggestions.isNotEmpty())

        val questionBoundary = SmartWordPredictor.predict("How are you? ", "en")
        assertEquals(0, questionBoundary.currentTokenLength)
        assertTrue(questionBoundary.suggestions.isNotEmpty())

        val dandaBoundary = SmartWordPredictor.predict("আমি ভালো আছি।", "bn")
        assertEquals(0, dandaBoundary.currentTokenLength)
        assertTrue(dandaBoundary.suggestions.isNotEmpty())
    }

    @Test
    fun `emoji prediction supports multi-word bengali and english phrases separately from word suggestions`() {
        val sadPhrase = SmartWordPredictor.predict("আজ মন খারাপ", "bn")
        assertTrue(sadPhrase.suggestedEmojis.contains("😢"))
        assertFalse(sadPhrase.suggestions.any { it in sadPhrase.suggestedEmojis })

        val morningPhrase = SmartWordPredictor.predict("শুভ সকাল ", "bn")
        assertTrue(morningPhrase.suggestedEmojis.contains("☀️"))
        assertFalse(morningPhrase.suggestions.any { it in morningPhrase.suggestedEmojis })

        val enBirthday = SmartWordPredictor.predict("Happy birthday!", "en")
        assertTrue(enBirthday.suggestedEmojis.contains("🎂"))
        assertFalse(enBirthday.suggestions.any { it in enBirthday.suggestedEmojis })
    }

    @Test
    fun `cursor position and mid-sentence text replacement preserve surrounding text cleanly`() {
        // Case 1: Cursor at end of partial token
        val endPred = SmartWordPredictor.predict("Good morn", "en")
        val (before1, after1) = SmartWordPredictor.applySuggestionAtCursor(
            textBeforeCursor = "Good morn",
            textAfterCursor = "",
            suggestion = "morning",
            replaceTokenLength = endPred.currentTokenLength
        )
        assertEquals("Good morning ", before1)
        assertEquals("", after1)

        // Case 2: Cursor mid-sentence before existing space and following words (no duplicate space!)
        val midBefore = "ami val"
        val midAfter = " achi bro"
        val midPred = SmartWordPredictor.predict(midBefore, "en")
        val (before2, after2) = SmartWordPredictor.applySuggestionAtCursor(
            textBeforeCursor = midBefore,
            textAfterCursor = midAfter,
            suggestion = "ভালো",
            replaceTokenLength = midPred.currentTokenLength
        )
        assertEquals("ami ভালো", before2)
        assertEquals(" achi bro", after2)
        assertEquals("ami ভালো achi bro", before2 + after2)

        // Case 3: Cursor immediately before punctuation (no space inserted before comma!)
        val punctPred = SmartWordPredictor.predict("Hello frien", "en")
        val (before3, after3) = SmartWordPredictor.applySuggestionAtCursor(
            textBeforeCursor = "Hello frien",
            textAfterCursor = ", how are you?",
            suggestion = "friend",
            replaceTokenLength = punctPred.currentTokenLength
        )
        assertEquals("Hello friend, how are you?", before3 + after3)

        // Case 4: Next-word insertion after space (currentTokenLength == 0)
        val nextPred = SmartWordPredictor.predict("good ", "en")
        val (before4, after4) = SmartWordPredictor.applySuggestionAtCursor(
            textBeforeCursor = "good ",
            textAfterCursor = "everyone",
            suggestion = "morning",
            replaceTokenLength = nextPred.currentTokenLength
        )
        assertEquals("good morning everyone", before4 + after4)
    }

    @Test
    fun `arabic and urdu engines support ngram trigram spellcheck punctuation and emoji cues`() {
        com.example.engine.prediction.OfflineModelLoader.preloadAll(null)
        assertTrue(com.example.engine.prediction.OfflineModelLoader.peekLanguageBundle("ar")?.dictionaryCount ?: 0 >= 100)
        assertTrue(com.example.engine.prediction.OfflineModelLoader.peekLanguageBundle("ur")?.dictionaryCount ?: 0 >= 100)

        val arNext = SmartWordPredictor.predict("السلام عليكم ", "ar")
        assertTrue(arNext.suggestions.isNotEmpty())
        assertTrue(arNext.suggestions.any { it.contains("ورحمة") || it == "أخي" || it == "صديقي" })

        val arSpell = SmartWordPredictor.predict("اهلا", "ar")
        assertEquals("أهلا", arSpell.suggestions.first())

        val arPunct = SmartWordPredictor.predict("كيف حالك؟", "ar")
        assertEquals(0, arPunct.currentTokenLength)
        assertTrue(arPunct.suggestions.isNotEmpty())

        val arEmoji = SmartWordPredictor.predict("صباح الخير ", "ar")
        assertTrue(arEmoji.suggestedEmojis.contains("☀️"))

        val urNext = SmartWordPredictor.predict("آپ کیسے ", "ur")
        assertTrue(urNext.suggestions.isNotEmpty())
        assertTrue(urNext.suggestions.any { it.startsWith("ہیں") })

        val urSpell = SmartWordPredictor.predict("شکری", "ur")
        assertEquals("شکریہ", urSpell.suggestions.first())

        val urPunct = SmartWordPredictor.predict("میں ٹھیک ہوں۔", "ur")
        assertEquals(0, urPunct.currentTokenLength)
        assertTrue(urPunct.suggestions.isNotEmpty())

        val urEmoji = SmartWordPredictor.predict("سالگرہ مبارک ", "ur")
        assertTrue(urEmoji.suggestedEmojis.contains("🎂"))
    }
}
