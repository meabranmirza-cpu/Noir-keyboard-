package com.example.ime

/**
 * Offline contextual intelligence tables for English, Bangla, and Banglish next-word prediction,
 * intent-aware sentence continuations, spelling-variant normalization, and mixed-script detection.
 */
object SmartSenseEngine {

    // Context-aware English multi-word intent predictions (2- and 3-word windows)
    val englishIntentPhrases: Map<String, List<String>> = mapOf(
        "i want to" to listOf("know", "ask", "go", "learn", "make"),
        "can you please" to listOf("help", "tell", "explain", "check", "send"),
        "could you please" to listOf("help", "send", "check", "explain"),
        "i am going to" to listOf("do", "make", "buy", "see", "start"),
        "i'm going to" to listOf("do", "make", "buy", "see", "start"),
        "what do you" to listOf("think", "mean", "want", "recommend"),
        "i don't think" to listOf("so", "that's", "it", "we"),
        "i really" to listOf("like", "want", "need", "appreciate"),
        "are you coming" to listOf("today", "tomorrow", "here", "with"),
        "i hope you" to listOf("are", "understand", "like", "have"),
        "the reason why" to listOf("i", "it", "we", "this"),
        "if you want" to listOf("i", "we", "to", "more"),
        "i was thinking about" to listOf("you", "this", "what", "it"),
        "was thinking about" to listOf("you", "this", "what", "it"),
        "thinking about" to listOf("you", "this", "going", "it"),
        "let me know" to listOf("if", "when", "what", "soon"),
        "i don't know" to listOf("what", "why", "how", "if"),
        "thank you so" to listOf("much", "for", "kind"),
        "how are you" to listOf("doing", "today", "feeling"),
        "see you" to listOf("soon", "tomorrow", "later", "there"),
        "take care of" to listOf("yourself", "it", "that"),
        "i need to" to listOf("go", "check", "make", "talk"),
        "you need to" to listOf("know", "check", "try", "see"),
        "i'm gonna" to listOf("go", "make", "do", "try"),
        "going to be" to listOf("okay", "great", "fine", "late"),
        "have a" to listOf("great", "good", "nice", "wonderful"),
        "it was" to listOf("great", "amazing", "nice", "good"),
        "can we" to listOf("talk", "meet", "try", "go"),
        "do you want" to listOf("to", "me", "some", "anything"),
        "on my" to listOf("way", "phone", "mind"),
        "right now" to listOf("i", "and", "please", "to"),
        "i am not" to listOf("sure", "happy", "ready", "going")
    )

    // Context-aware Bangla multi-word and bigram intent predictions
    val banglaIntentPhrases: Map<String, List<String>> = mapOf(
        "আমি তোমাকে" to listOf("ভালোবাসি", "বলতে", "চাই", "দেখেছি"),
        "তুমি কেমন" to listOf("আছো", "আছেন", "আছো আজ"),
        "আপনি কেমন" to listOf("আছেন", "আছো", "বোধ"),
        "আমি বাসায়" to listOf("আছি", "যাব", "থাকব"),
        "আমি বাসায়" to listOf("আছি", "যাব", "থাকব"),
        "আমি এখন" to listOf("বাসায়", "কাজে", "যাব", "আছি"),
        "তুমি কি" to listOf("করছো", "আসছো", "বলতে", "জানো"),
        "তুমি কোথায়" to listOf("আছো", "যাচ্ছো", "থাকো"),
        "তুমি কোথায়" to listOf("আছো", "যাচ্ছো", "থাকো"),
        "আমি ভালো" to listOf("আছি", "বাসি", "লাগছে"),
        "অনেক ভালো" to listOf("লাগছে", "আছে", "হবে"),
        "আমার অনেক" to listOf("ভালো", "কাজ", "মনে"),
        "তুমি আমাকে" to listOf("একটা", "বলো", "সাহায্য", "দাও"),
        "আজকে অনেক" to listOf("ভালো", "গরম", "বৃষ্টি", "কাজ"),
        "আমি একটু" to listOf("ব্যস্ত", "পরে", "ঘুমাবো", "বাইরে"),
        "পরে কথা" to listOf("হবে", "বলবো", "বলি"),
        "কখন আসবে" to listOf("তুমি", "আজকে", "বলো"),
        "আমি app" to listOf("টা", "আপডেট", "ব্যবহার"),
        "keyboard অনেক" to listOf("smooth", "ভালো", "সুন্দর")
    )

    val banglaWordNext: Map<String, List<String>> = mapOf(
        "আমি" to listOf("তোমাকে", "ভালো", "এখন", "বাসায়"),
        "তুমি" to listOf("কেমন", "কি", "কোথায়", "আমাকে"),
        "আপনি" to listOf("কেমন", "কি", "কোথায়", "একটা"),
        "কেমন" to listOf("আছো", "আছেন", "লাগছে"),
        "তোমাকে" to listOf("ভালোবাসি", "বলতে", "চাই", "দেখেছি"),
        "বাসায়" to listOf("আছি", "যাব", "থাকব"),
        "বাসায়" to listOf("আছি", "যাব", "থাকব"),
        "অনেক" to listOf("ধন্যবাদ", "ভালো", "সুন্দর", "খুশি"),
        "ভালো" to listOf("আছি", "লাগছে", "বাসি", "হবে"),
        "কথা" to listOf("হবে", "বলবো", "আছে"),
        "একটা" to listOf("কথা", "কাজ", "ছবি", "প্রশ্ন"),
        "কাজ" to listOf("করছি", "আছে", "শেষ"),
        "মন" to listOf("খারাপ", "ভালো", "চায়"),
        "খুব" to listOf("ভালো", "সুন্দর", "খুশি"),
        "আজকে" to listOf("অনেক", "কি", "আমি")
    )

    // Flexible Banglish spelling variants -> canonical Bangla script suggestion
    val banglishToBangla: Map<String, String> = mapOf(
        "ami" to "আমি", "amee" to "আমি", "aami" to "আমি",
        "tumi" to "তুমি", "tumee" to "তুমি", "tmi" to "তুমি",
        "apni" to "আপনি", "apnee" to "আপনি",
        "amar" to "আমার", "amr" to "আমার",
        "tomar" to "তোমার", "tmr" to "তোমার", "tomake" to "তোমাকে", "tmk" to "তোমাকে",
        "kemon" to "কেমন", "kmn" to "কেমন", "kamon" to "কেমন",
        "acho" to "আছো", "achho" to "আছো", "aso" to "আছো",
        "achen" to "আছেন", "achhen" to "আছেন",
        "achi" to "আছি", "achhi" to "আছি", "asi" to "আছি",
        "valo" to "ভালো", "bhalo" to "ভালো", "vlo" to "ভালো", "bhl" to "ভালো",
        "bhalobashi" to "ভালোবাসি", "valobashi" to "ভালোবাসি", "valobasi" to "ভালোবাসি", "bhalobasi" to "ভালোবাসি",
        "korbo" to "করব", "krbo" to "করব", "korchi" to "করছি", "korsi" to "করছি",
        "jacchi" to "যাচ্ছি", "jachi" to "যাচ্ছি", "jabo" to "যাব",
        "aschi" to "আসছি", "ashchi" to "আসছি", "asbo" to "আসব",
        "khabo" to "খাব", "khacchi" to "খাচ্ছি",
        "dhonnobad" to "ধন্যবাদ", "dhonnobadh" to "ধন্যবাদ",
        "khushi" to "খুশি", "khusi" to "খুশি",
        "onek" to "অনেক", "onk" to "অনেক",
        "khub" to "খুব", "khoob" to "খুব",
        "sundor" to "সুন্দর", "shundor" to "সুন্দর",
        "basa" to "বাসা", "basha" to "বাসা", "basay" to "বাসায়", "bashay" to "বাসায়",
        "ekhon" to "এখন", "ekhun" to "এখন", "ekn" to "এখন",
        "kothay" to "কোথায়", "kothai" to "কোথায়",
        "keno" to "কেন", "kno" to "কেন",
        "kharap" to "খারাপ", "kosto" to "কষ্ট",
        "shuvo" to "শুভ", "jonmodin" to "জন্মদিন", "obhinondon" to "অভিনন্দন",
        "bhai" to "ভাই", "vai" to "ভাই", "apu" to "আপু", "bondhu" to "বন্ধু",
        "salam" to "সালাম", "lagche" to "লাগছে", "lagbe" to "লাগবে",
        "chai" to "চাই", "parbo" to "পারব", "parina" to "পারিনা", "thik" to "ঠিক"
    )

    // Common English technical / borrowed terms preserved naturally in mixed Bangla-English writing
    val preservedMixedEnglishTerms: Set<String> = setOf(
        "app", "update", "keyboard", "prompt", "smooth", "phone", "message",
        "email", "link", "photo", "video", "file", "code", "design", "theme",
        "settings", "wifi", "bluetooth", "charging", "battery", "ok", "okay", "bro"
    )

    // Common English typo corrections supplementing DictionaryData.commonTypos
    val extraEnglishTypos: Map<String, String> = mapOf(
        "becuse" to "because",
        "becuase" to "because",
        "beacuse" to "because",
        "definately" to "definitely",
        "definetly" to "definitely",
        "recieve" to "receive",
        "thier" to "their",
        "lern" to "learn",
        "wich" to "which",
        "teh" to "the",
        "adn" to "and",
        "todya" to "today",
        "tommorow" to "tomorrow",
        "tomorow" to "tomorrow",
        "gona" to "gonna",
        "seperate" to "separate",
        "untill" to "until",
        "adress" to "address",
        "beleive" to "believe",
        "frend" to "friend",
        "freind" to "friend",
        "pepole" to "people",
        "langauge" to "language",
        "keybaord" to "keyboard",
        "sugestion" to "suggestion",
        "mesage" to "message",
        "im" to "I'm",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "youre" to "you're",
        "theyre" to "they're",
        "ive" to "I've"
    )

    fun lookupEnglishIntent(previousTwoWords: String, previousThreeWords: String): List<String>? {
        val tri = previousThreeWords.trim().lowercase()
        if (tri.isNotEmpty()) {
            englishIntentPhrases[tri]?.let { return it }
        }
        val bi = previousTwoWords.trim().lowercase()
        if (bi.isNotEmpty()) {
            englishIntentPhrases[bi]?.let { return it }
        }
        return null
    }

    fun lookupBanglaIntent(previousWord: String, previousTwoWords: String, previousThreeWords: String): List<String>? {
        val tri = previousThreeWords.trim()
        if (tri.isNotEmpty()) {
            banglaIntentPhrases[tri]?.let { return it }
        }
        val bi = previousTwoWords.trim()
        if (bi.isNotEmpty()) {
            banglaIntentPhrases[bi]?.let { return it }
        }
        val uni = previousWord.trim()
        if (uni.isNotEmpty()) {
            banglaWordNext[uni]?.let { return it }
        }
        return null
    }

    fun banglishSuggestion(word: String): String? {
        return banglishToBangla[word.trim().lowercase()]
    }

    fun isPreservedEnglishTerm(word: String): Boolean {
        return word.trim().lowercase() in preservedMixedEnglishTerms
    }
}
