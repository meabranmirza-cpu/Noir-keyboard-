package com.example.ime

/**
 * Explicit entry classification so statistics and UI never conflate Unicode emojis
 * with kaomoji, ASCII emoticons, decorative symbols, or searchable alias entries.
 */
enum class EmojiEntryType(val label: String) {
    STANDARD_EMOJI("Unicode Emoji"),
    EMOJI_SEQUENCE("Emoji Sequence"),
    KAOMOJI("Kaomoji"),
    TEXT_EMOTICON("Text Emoticon"),
    DECORATIVE_SYMBOL("Decorative Symbol"),
    EMOJI_COMBINATION("Emoji Combination")
}

/**
 * Browsable smart collections accessible from the integrated Emoji Menu.
 */
enum class EmojiCollection(val id: String, val label: String) {
    ALL("all", "All Categories"),
    LOVE("love", "Love & Romance"),
    FAMILY("family", "Family & Relationships"),
    REACTIONS("reactions", "Reactions"),
    CELEBRATION("celebration", "Celebration"),
    WEATHER("weather", "Nature & Weather"),
    AESTHETIC("aesthetic", "Aesthetic"),
    SKIN_TONES("skin_tones", "Skin Tones"),
    KAOMOJI("kaomoji", "Kaomoji"),
    EMOTICONS("emoticons", "Text Emoticons"),
    DECORATIVE("decorative", "Decorative Symbols")
}

/**
 * Honest breakdown of the offline emoji & expression library.
 * Searchable keyword/alias tokens are reported separately from unique glyphs.
 */
data class EmojiLibraryStats(
    val uniqueBaseEmojis: Int,
    val validSequenceAndToneVariants: Int,
    val kaomojiCount: Int,
    val textEmoticonCount: Int,
    val decorativeSymbolCount: Int,
    val combinationCount: Int,
    val totalSearchableKeywordEntries: Int
)

object EmojiExpandedLibrary {

    val kaomoji: List<EmojiItem> = listOf(
        // Happy & Joy
        EmojiItem("(◕‿◕)", "kaomoji happy smile cute joy cheerful খুশি হাসি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(＾▽＾)", "kaomoji happy laugh grin joy cheer হাসি খুশি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(≧▽≦)", "kaomoji excited happy joy yay হাসি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(o^▽^o)", "kaomoji happy warm smile glad খুশি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(*^▽^*)", "kaomoji happy joyful bright smile খুশি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(⌒‿⌒)", "kaomoji calm happy gentle smile শান্ত", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(￣▽￣)", "kaomoji smug happy satisfied chill", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("٩(◕‿◕｡)۶", "kaomoji excited celebrate yay happy", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("ヾ(≧▽≦*)o", "kaomoji wave happy excited cheer", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(｡◕‿◕｡)", "kaomoji cute sweet innocent smile মিষ্টি", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("ヽ(>∀<☆)ノ", "kaomoji party yay excited star", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "kaomoji sparkle magic aesthetic happy", entryType = EmojiEntryType.KAOMOJI),

        // Love & Cute
        EmojiItem("(♡˙︶˙♡)", "kaomoji love heart cute romantic ভালোবাসা", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(♥ω♥*)", "kaomoji love adore crush heart ভালোবাসা", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(づ｡◕‿‿◕｡)づ", "kaomoji hug cuddle love warm আদর", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(っ˘з(˘⌣˘ )", "kaomoji kiss love romantic couple চুমু", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "kaomoji blush shy cute embarrassed লজ্জা", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(´｡• ᵕ •｡`)", "kaomoji soft cute affectionate sweet", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(๑♡3♡๑)", "kaomoji kiss love cute romance", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(ღ˘⌣˘ღ)", "kaomoji peaceful love dreamy warm", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(♡μ_μ)", "kaomoji shy love missing soft", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("ʕ•ᴥ•ʔ", "kaomoji bear cute animal sweet", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(=^･ω･^=)", "kaomoji cat kitten cute meow বিড়াল", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(=^･ｪ･^=)", "kaomoji cat cute pet kitty বিড়াল", entryType = EmojiEntryType.KAOMOJI),

        // Sad & Crying
        EmojiItem("(╥﹏╥)", "kaomoji cry sad tears hurt কান্না দুঃখ", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(ಥ_ಥ)", "kaomoji cry emotional tears sad দুঃখ কষ্ট", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(；ω；)", "kaomoji sad cry sorry tears কষ্ট", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(T_T)", "kaomoji cry sad tears miss কান্না", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(´；ω；`)", "kaomoji sad cry miss lonely কষ্ট", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(｡•́︿•̀｡)", "kaomoji pout sad upset down দুঃখ", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(っ- ‸ - ς)", "kaomoji tired sad lonely down একা", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(个_个)", "kaomoji sad disappointed down", entryType = EmojiEntryType.KAOMOJI),

        // Angry & Frustrated
        EmojiItem("(╯°□°）╯︵ ┻━┻", "kaomoji table flip angry rage mad রাগ", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("┬─┬ノ( º _ ºノ)", "kaomoji calm fix table chill", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(╬ Ò﹏Ó)", "kaomoji angry furious rage mad রাগ", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(ಠ_ಠ)", "kaomoji glare judge annoyed sarcasm", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(¬_¬)", "kaomoji sideeye annoyed sarcasm 🙄", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(>_<)", "kaomoji stressed annoyed ouch tight", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(눈_눈)", "kaomoji unimpressed tired annoyed", entryType = EmojiEntryType.KAOMOJI),

        // Shrug, Cool, Confused, Sleepy & Misc
        EmojiItem("¯\\_(ツ)_/¯", "kaomoji shrug dunno whatever confused", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(¬‿¬)", "kaomoji smirk sly cool cheeky", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(⌐■_■)", "kaomoji cool sunglasses boss swag", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(•̀ᴗ•́)و", "kaomoji yes fight motivation power goal", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(－_－) zzZ", "kaomoji sleep tired nap night ঘুম", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(￣o￣) . z Z", "kaomoji yawn sleepy tired night ঘুম", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(°_°)", "kaomoji shock blank surprise oops", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(O_O)", "kaomoji surprise shock omg wide", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(；一_一)", "kaomoji awkward sweat nervous", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(・・ )?", "kaomoji confused question wonder why", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(^_^)v", "kaomoji peace victory win yay", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(*^^*)♡", "kaomoji warm love blush thanks", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(✿◠‿◠)", "kaomoji flower cute aesthetic happy ফুল", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("⋆｡°✩(•‿•)✩°｡⋆", "kaomoji aesthetic star dreamy soft", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("♪(´▽｀)", "kaomoji music sing vibe happy গান", entryType = EmojiEntryType.KAOMOJI),
        EmojiItem("(ง •̀_•́)ง", "kaomoji fight strong motivation brave", entryType = EmojiEntryType.KAOMOJI)
    )

    val textEmoticons: List<EmojiItem> = listOf(
        EmojiItem(":)", "emoticon smile happy text classic", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-)", "emoticon smile happy classic", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":D", "emoticon grin laugh happy big smile", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-D", "emoticon laugh grin joy", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("XD", "emoticon laugh lol haha funny", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("xD", "emoticon laugh funny lol", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(";)", "emoticon wink playful flirt", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(";-)", "emoticon wink playful", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":P", "emoticon tongue playful joke", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-P", "emoticon tongue silly funny", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":(", "emoticon sad frown unhappy", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-(", "emoticon sad upset frown", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":'(", "emoticon cry tears sad", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":')", "emoticon happy tears touched", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":O", "emoticon surprise shock wow omg", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-o", "emoticon surprise oops", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":|", "emoticon neutral blank awkward", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":/", "emoticon unsure skeptical awkward", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":-*", "emoticon kiss love romance", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":*", "emoticon kiss love", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("<3", "emoticon heart love romance", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("</3", "emoticon broken heart sad hurt", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("^_^", "emoticon happy smile cute", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("^-^", "emoticon cute smile soft", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(">:(", "emoticon angry mad frown", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("B-)", "emoticon cool sunglasses", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("o_O", "emoticon confused weird surprised", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("O_o", "emoticon shocked confused", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("-_-", "emoticon tired bored unimpressed", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("=)", "emoticon warm smile happy", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("=(", "emoticon sad down", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(":3", "emoticon cute cat smile", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem(">_<", "emoticon frustrated embarrassed", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("\\o/", "emoticon cheer yay celebrate", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("o/", "emoticon wave hi hello bye", entryType = EmojiEntryType.TEXT_EMOTICON),
        EmojiItem("¯\\_(ツ)_/¯", "emoticon shrug dunno", entryType = EmojiEntryType.TEXT_EMOTICON)
    )

    val decorativeSymbols: List<EmojiItem> = listOf(
        // Stars & Sparkles
        EmojiItem("✦", "symbol star sparkle aesthetic diamond", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✧", "symbol star sparkle light aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("★", "symbol star solid favorite rating", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☆", "symbol star outline aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✩", "symbol star outline cute aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✪", "symbol star circle badge", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✫", "symbol star sparkle", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✬", "symbol star sparkle aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✭", "symbol star point", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✮", "symbol star shine", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✯", "symbol star glow", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("⋆", "symbol star tiny aesthetic soft", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("˚", "symbol ring degree aesthetic sparkle", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("·", "symbol dot divider aesthetic minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("•", "symbol bullet dot minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("◦", "symbol bullet circle light", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("‣", "symbol bullet triangle arrow", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("※", "symbol reference star aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),

        // Hearts & Romantic
        EmojiItem("♡", "symbol heart outline love aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("♥", "symbol heart solid love romance", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("❣", "symbol heart exclamation love", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("❥", "symbol heart tilted cute love", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("ღ", "symbol heart flourish aesthetic love", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("∞", "symbol infinity forever love", entryType = EmojiEntryType.DECORATIVE_SYMBOL),

        // Flowers, Nature & Celestial
        EmojiItem("❀", "symbol flower blossom cute aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✿", "symbol flower solid cute aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("❁", "symbol flower bloom aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✾", "symbol flower snowflake star", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✽", "symbol snowflake flower winter", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("❃", "symbol petal floral aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☾", "symbol crescent moon night aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☽", "symbol moon crescent soft night", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☼", "symbol sun shine morning", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☁", "symbol cloud weather soft", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("☂", "symbol umbrella rain weather", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("⚡", "symbol lightning energy power", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("♪", "symbol music note song melody", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("♫", "symbol music notes song aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("♬", "symbol music melody notes", entryType = EmojiEntryType.DECORATIVE_SYMBOL),

        // Arrows, Checkmarks & Brackets
        EmojiItem("→", "symbol arrow right next", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("←", "symbol arrow left back", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("↑", "symbol arrow up", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("↓", "symbol arrow down", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("↗", "symbol arrow northeast growth", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("↘", "symbol arrow southeast", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("⇒", "symbol arrow double implies", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("➜", "symbol arrow bold right", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("➤", "symbol arrow pointer send", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✓", "symbol check tick done", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✔", "symbol check bold done", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✗", "symbol cross x cancel", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("✘", "symbol cross bold wrong", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("「", "symbol bracket corner quote aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("」", "symbol bracket corner close aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("『", "symbol bracket double open aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("』", "symbol bracket double close aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("《", "symbol bracket title open", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("》", "symbol bracket title close", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("【", "symbol bracket bold open", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("】", "symbol bracket bold close", entryType = EmojiEntryType.DECORATIVE_SYMBOL),

        // Dividers & Aesthetic Accents
        EmojiItem("───", "symbol divider line minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("━━━", "symbol divider bold line", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("･ﾟ✧", "symbol sparkle aesthetic fairy", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("⋆｡°✩", "symbol aesthetic header stars moon", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("୨୧", "symbol bow ribbon cute aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("⟡", "symbol diamond minimal aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("◇", "symbol diamond outline minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("◆", "symbol diamond solid minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("◈", "symbol diamond layered aesthetic", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("○", "symbol circle outline minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("●", "symbol circle solid dot", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("◎", "symbol circle target ring", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("△", "symbol triangle outline minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("▲", "symbol triangle solid", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("▽", "symbol triangle down", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("§", "symbol section legal paragraph", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("†", "symbol dagger minimal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("°", "symbol degree temp", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("™", "symbol trademark brand", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("©", "symbol copyright", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("®", "symbol registered", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("৳", "symbol taka bangladesh currency টাকা", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("€", "symbol euro currency", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("£", "symbol pound currency", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("¥", "symbol yen currency", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("₹", "symbol rupee currency", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("≈", "symbol math approx almost", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("≠", "symbol math not equal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("≤", "symbol math less equal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("≥", "symbol math greater equal", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("×", "symbol math multiply", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("÷", "symbol math divide", entryType = EmojiEntryType.DECORATIVE_SYMBOL),
        EmojiItem("±", "symbol math plus minus", entryType = EmojiEntryType.DECORATIVE_SYMBOL)
    )

    val curatedCombinations: List<EmojiItem> = listOf(
        EmojiItem("❤️🥰", "combo love affection romance ভালোবাসা", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🫂🤍", "combo miss hug comfort soft", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🦋🤍✨", "combo aesthetic soft dreamy pretty", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🌙☁️✨", "combo night dreamy calm aesthetic", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("☀️🌸✨", "combo morning fresh beautiful happy", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🎂🎉🥳", "combo birthday party celebration জন্মদিন", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("😂🤣", "combo laugh funny lol haha হাসি", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🥺❤️", "combo miss love soft please", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("😭🙏", "combo crying laughing thank please", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🔥💯", "combo fire lit amazing hype", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("💪🚀", "combo motivation goal focus grind", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("☕😌", "combo coffee tea relax chill চা", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🌧️☕", "combo rain cozy mood বৃষ্টি", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🥀🖤", "combo dark aesthetic sad broken", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🙄🙃", "combo sarcasm eyeroll ironic", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("😮‍💨🎉", "combo relief finally done proud", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🌷🎀🤍", "combo cute coquette soft aesthetic", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🇧🇩❤️✨", "combo bangladesh pride love বাংলাদেশ", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🌙✨🤲", "combo eid prayer blessed ঈদ", entryType = EmojiEntryType.EMOJI_COMBINATION),
        EmojiItem("🤝😊", "combo friend team deal hello বন্ধু", entryType = EmojiEntryType.EMOJI_COMBINATION)
    )

    // Extra bilingual aliases mapped onto core emoji keywords for richer local recall
    val extraAliasesByEmoji: Map<String, String> = mapOf(
        "❤️" to "valobasha bhalobasha mon prem adore pyaar sweetheart crush love",
        "🫂" to "hug comfort miss jadu jorano care warmth missing",
        "🥺" to "miss missing please puppy soft emotional maya kosto",
        "🤍" to "white pure aesthetic minimal soft peace shada",
        "🦋" to "butterfly aesthetic pretty soft glow sundor",
        "🌙" to "moon night chand eid aesthetic soft raat",
        "✨" to "sparkle aesthetic glow shine magic sundor chomotkar",
        "🌸" to "flower sakura bloom soft aesthetic phul ful",
        "🌷" to "tulip flower aesthetic soft romantic phul",
        "🥀" to "wilt rose sad heartbreak aesthetic dark",
        "🖤" to "black dark aesthetic moody cool kalo",
        "⚡" to "bolt energy hype shock dark aesthetic bijli",
        "🥹" to "touched proud emotional tears grateful happy-cry",
        "😭" to "cry sob miss overwhelmed lol-cry kanna",
        "😤" to "hmph frustrated annoyed mad rag",
        "😒" to "sideeye unamused sarcasm annoyed birokto",
        "🙄" to "eyeroll sarcasm really whatever",
        "😊" to "smile happy warm khushi bhalo valo",
        "🥰" to "love adore crush warm blush bhalobasha",
        "☀️" to "sun sunny morning beautiful rod shokal",
        "🌅" to "sunrise morning peaceful beautiful bhor",
        "💛" to "yellow warm friendship happy holud",
        "🔥" to "fire lit awesome hype darun agun",
        "💢" to "anger vein mad annoyed rag",
        "🌪️" to "storm chaos moody intense dark"
    )

    fun isWideEntry(item: EmojiItem): Boolean =
        item.entryType == EmojiEntryType.KAOMOJI ||
            item.entryType == EmojiEntryType.EMOJI_COMBINATION ||
            (item.entryType == EmojiEntryType.DECORATIVE_SYMBOL && item.emoji.length >= 3) ||
            (item.entryType == EmojiEntryType.TEXT_EMOTICON && item.emoji.length >= 4)

    fun allExtras(): List<EmojiItem> =
        kaomoji + textEmoticons + decorativeSymbols + curatedCombinations

    fun collectionKeywords(collection: EmojiCollection): Set<String> = when (collection) {
        EmojiCollection.LOVE -> setOf("love", "heart", "kiss", "romance", "romantic", "adore", "hug", "ভালোবাসা", "বিয়ে", "rose", "crush")
        EmojiCollection.FAMILY -> setOf("family", "baby", "child", "mother", "father", "couple", "people", "friend", "hand", "bondhu", "বন্ধু", "man", "woman")
        EmojiCollection.REACTIONS -> setOf("smile", "laugh", "cry", "angry", "shock", "think", "wink", "thumb", "clap", "sarcasm", "eyebrow", "roll", "applause")
        EmojiCollection.CELEBRATION -> setOf("party", "cake", "birthday", "gift", "balloon", "confetti", "trophy", "crown", "champagne", "eid", "জন্মদিন", "অভিনন্দন")
        EmojiCollection.WEATHER -> setOf("sun", "moon", "rain", "cloud", "snow", "storm", "rainbow", "flower", "tree", "leaf", "বৃষ্টি", "সূর্য", "চাঁদ")
        EmojiCollection.AESTHETIC -> setOf("aesthetic", "sparkle", "butterfly", "tulip", "crescent", "ribbon", "bow", "white", "soft", "cloud", "pearl", "dreamy", "blossom")
        else -> emptySet()
    }
}
