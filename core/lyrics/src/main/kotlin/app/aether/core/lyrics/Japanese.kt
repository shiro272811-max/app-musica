// Ported from Mochy Music (app/src/main/kotlin/com/mochyy/mochymusic/lyrics/LyricsUtils.kt), GPL-3.0.
package app.aether.core.lyrics

import com.atilika.kuromoji.ipadic.Token
import com.atilika.kuromoji.ipadic.Tokenizer

/**
 * Japanese in Latin letters, read the way it is written. The whole line goes to Kuromoji's dictionary
 * once, so a kanji is read by the word it is in: 今日 is kyoo, not "ima hi"; 君の is kimi no. Each
 * word's reading comes back in Hepburn, literal rather than as it is said (は is ha, を is wo), with a
 * small tsu doubling the sound after it (ハッピー is happii) and a long vowel mark stretching the vowel
 * before it (デザート is dezaato).
 *
 * Mochy Music's engine, ported whole: its kana table, its tsu, its long vowel, and its fallback that
 * reads a word the dictionary doesn't know one kanji at a time instead of leaving it in the line.
 * It runs on the phone; nothing is sent anywhere.
 */
object Japanese {

    /** Where a word starts and ends in the line it came from, and how it is read. */
    data class Reading(val start: Int, val end: Int, val romaji: String)

    private val KANA_ROMAJI_MAP: Map<String, String> = mapOf(

        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo",
        "ヂャ" to "ja", "ヂュ" to "ju", "ヂョ" to "jo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",

        // loanword sounds built with small kana, which used to leak into the reading as katakana
        "ティ" to "ti", "ディ" to "di", "トゥ" to "tu", "ドゥ" to "du", "テュ" to "tyu", "デュ" to "dyu",
        "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo", "フュ" to "fyu",
        "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo", "イェ" to "ye",
        "ヴァ" to "va", "ヴィ" to "vi", "ヴェ" to "ve", "ヴォ" to "vo", "ヴュ" to "vyu",
        "シェ" to "she", "ジェ" to "je", "チェ" to "che",
        "ツァ" to "tsa", "ツィ" to "tsi", "ツェ" to "tse", "ツォ" to "tso",
        "クァ" to "kwa", "グァ" to "gwa",

        "ア" to "a", "イ" to "i", "ウ" to "u", "エ" to "e", "オ" to "o",
        "カ" to "ka", "キ" to "ki", "ク" to "ku", "ケ" to "ke", "コ" to "ko",
        "サ" to "sa", "シ" to "shi", "ス" to "su", "セ" to "se", "ソ" to "so",
        "タ" to "ta", "チ" to "chi", "ツ" to "tsu", "テ" to "te", "ト" to "to",
        "ナ" to "na", "ニ" to "ni", "ヌ" to "nu", "ネ" to "ne", "ノ" to "no",
        "ハ" to "ha", "ヒ" to "hi", "フ" to "fu", "ヘ" to "he", "ホ" to "ho",
        "マ" to "ma", "ミ" to "mi", "ム" to "mu", "メ" to "me", "モ" to "mo",
        "ヤ" to "ya", "ユ" to "yu", "ヨ" to "yo",
        "ラ" to "ra", "リ" to "ri", "ル" to "ru", "レ" to "re", "ロ" to "ro",
        "ワ" to "wa", "ヲ" to "o", "ン" to "n",

        "ガ" to "ga", "ギ" to "gi", "グ" to "gu", "ゲ" to "ge", "ゴ" to "go",
        "ザ" to "za", "ジ" to "ji", "ズ" to "zu", "ゼ" to "ze", "ゾ" to "zo",
        "ダ" to "da", "ヂ" to "ji", "ヅ" to "zu", "デ" to "de", "ド" to "do",

        "バ" to "ba", "ビ" to "bi", "ブ" to "bu", "ベ" to "be", "ボ" to "bo",
        "パ" to "pa", "ピ" to "pi", "プ" to "pu", "ペ" to "pe", "ポ" to "po",
        "ヴ" to "vu",

        "ァ" to "a", "ィ" to "i", "ゥ" to "u", "ェ" to "e", "ォ" to "o",
        "ャ" to "ya", "ュ" to "yu", "ョ" to "yo", "ヮ" to "wa",
        "ヰ" to "i", "ヱ" to "e", "ヵ" to "ka", "ヶ" to "ke",
    )

    // Built on demand and dropped when the phone is short of memory: the tables are about 20 MB.
    @Volatile
    private var built: Tokenizer? = null
    private val lock = Any()

    private val tokenizer: Tokenizer
        get() = built ?: synchronized(lock) { built ?: Tokenizer().also { built = it } }

    /** Lets the dictionary's tables go. The next line reads them back in. */
    fun release() {
        synchronized(lock) { built = null }
    }

    /**
     * The line's words as they are read, in order, each with the characters it covers. A particle is
     * read as it is said (は is wa, へ is e), and what a conjugation adds to a word is read with that
     * word: 探し + て is sagashite, 見上げ + た is miageta, 歩い + てる is aruiteru.
     */
    fun readings(text: String): List<Reading> {
        if (text.none { Scripts.kana(it) || Scripts.han(it) }) return emptyList()
        val tokens = runCatching { tokenizer.tokenize(text) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Reading>(tokens.size)
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val start = token.position
            var end = start + token.surface.length
            var romaji = romajiOf(tokens, i)
            if (token.partOfSpeechLevel1 == PARTICLE) {
                when (token.surface) {
                    "は" -> romaji = "wa"
                    "へ" -> romaji = "e"
                }
            }
            val word = isWord(token)
            var j = i + 1
            while (j < tokens.size && joins(tokens[j], word)) {
                end = tokens[j].position + tokens[j].surface.length
                romaji += romajiOf(tokens, j)
                j++
            }
            out += Reading(start, end, romaji)
            i = j
        }
        return out
    }

    /** A token's reading in Latin letters, with the next token's reading for a small tsu that ends it. */
    private fun romajiOf(tokens: List<Token>, index: Int): String {
        val token = tokens[index]
        val next = tokens.getOrNull(index + 1)?.let { readingOf(it.surface, it.reading) }
        return katakanaToRomaji(readingOf(token.surface, token.reading), next)
    }

    /** Whether a word stands on its own, so that the endings after it are read with it. */
    private fun isWord(token: Token): Boolean {
        val first = token.partOfSpeechLevel1
        val second = token.partOfSpeechLevel2
        return (first == VERB || first == ADJECTIVE || first == AUXILIARY) && (second == INDEPENDENT || first == AUXILIARY)
    }

    /** Whether [token] is an ending that is read as part of the word before it. */
    private fun joins(token: Token, word: Boolean): Boolean = when {
        token.partOfSpeechLevel1 == PARTICLE && token.partOfSpeechLevel2 == "接続助詞" -> word
        token.partOfSpeechLevel1 == AUXILIARY -> word
        token.partOfSpeechLevel1 == VERB && token.partOfSpeechLevel2 == "非自立" -> word
        else -> false
    }

    private const val PARTICLE = "助詞"
    private const val VERB = "動詞"
    private const val ADJECTIVE = "形容詞"
    private const val AUXILIARY = "助動詞"
    private const val INDEPENDENT = "自立"

    /** The line in Latin letters, a space between words; null when there is nothing to read. */
    fun romanise(text: String): String? {
        val words = readings(text)
        if (words.isEmpty()) return null
        return words.joinToString(" ") { it.romaji }.trim().takeIf { it.isNotEmpty() }
    }

    /**
     * A word's katakana reading. A word the dictionary has no reading for (a name, a rare compound)
     * used to keep its kanji in the romaji, so each kanji is looked up alone instead.
     */
    private fun readingOf(surface: String, reading: String?): String {
        reading?.takeIf { it.isNotEmpty() && it != "*" }?.let { return it }
        if (surface.none(Scripts::han)) return surface
        return buildString {
            for (ch in surface) {
                val alone = if (Scripts.han(ch)) {
                    runCatching { tokenizer.tokenize(ch.toString()) }.getOrNull()
                        ?.firstOrNull()?.reading?.takeIf { it.isNotEmpty() && it != "*" }
                } else {
                    null
                }
                append(alone ?: ch.toString())
            }
        }
    }

    /** A word's katakana reading in romaji; the next word's reading is only for a small tsu that ends this one. */
    fun katakanaToRomaji(kana: String?, nextKana: String? = null): String {
        if (kana.isNullOrEmpty()) return ""
        // The table is katakana, and a word without a dictionary reading comes in as hiragana.
        val katakana = toKatakana(kana)
        val nextKatakana = nextKana?.let(::toKatakana)

        val romaji = StringBuilder(katakana.length * 2)
        var i = 0
        while (i < katakana.length) {
            val ch = katakana[i]
            when (ch) {
                // A small tsu doubles the sound right after it, so ハッピー is happii.
                'ッ' -> {
                    val after = if (i + 1 < katakana.length) katakana.substring(i + 1) else nextKatakana
                    doubledConsonant(after)?.let { romaji.append(it) }
                    i++
                }
                // A long vowel mark stretches the vowel before it: デザート is dezaato, not dezato.
                'ー' -> {
                    romaji.lastOrNull()?.takeIf { it in "aiueo" }?.let { romaji.append(it) }
                    i++
                }
                else -> {
                    val pair = if (i + 1 < katakana.length) KANA_ROMAJI_MAP[katakana.substring(i, i + 2)] else null
                    if (pair != null) {
                        romaji.append(pair)
                        i += 2
                    } else {
                        romaji.append(KANA_ROMAJI_MAP[ch.toString()] ?: ch.toString())
                        i++
                    }
                }
            }
        }
        return romaji.toString().lowercase()
    }

    /** Hiragana moved to the katakana block: the two sit 0x60 apart. */
    private fun toKatakana(text: String): String {
        if (text.none { it in '\u3041'..'\u3096' }) return text
        return buildString(text.length) {
            for (ch in text) append(if (ch in '\u3041'..'\u3096') ch + 0x60 else ch)
        }
    }

    /** The consonant a small tsu doubles before kana, or null when there's no consonant to double. */
    private fun doubledConsonant(kana: String?): Char? {
        if (kana.isNullOrEmpty()) return null
        val sound = (if (kana.length >= 2) KANA_ROMAJI_MAP[kana.substring(0, 2)] else null)
            ?: KANA_ROMAJI_MAP[kana.substring(0, 1)]
            ?: return null
        return when {
            sound.startsWith("ch") -> 't'
            sound.first() in "aiueon" -> null
            else -> sound.first()
        }
    }
}
