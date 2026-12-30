package app.aether.core.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Japanese read the way it is written: by the word, with its kanji, literally. */
class JapaneseTest {
    private fun r(s: String) = Japanese.romanise(s)

    @Test fun `a kanji is read by the word it is in`() = assertEquals("kimi ni tsuzuru", r("君に綴る"))

    @Test fun `the whole line, particles and all`() =
        assertEquals("watashi ha kimi no koto ga suki desu", r("私は君のことが好きです"))

    @Test fun `a small tsu doubles the sound and a long vowel holds`() {
        assertEquals("happiiendo", r("ハッピーエンド"))
        assertEquals("dezaato o tabe ta", r("デザートを食べた"))
    }

    @Test fun `today is read as its word, not as two characters`() {
        assertEquals("kyou ha ii tenki desu ne", r("今日はいい天気ですね"))
        assertEquals("toukyou tawaa", r("東京タワー"))
    }

    @Test fun `each word keeps the characters it covers`() {
        val words = Japanese.readings("君に綴る")
        assertEquals(listOf(0, 1, 2), words.map { it.start })
        assertEquals(listOf("kimi", "ni", "tsuzuru"), words.map { it.romaji })
    }

    @Test fun `a line with no Japanese is left alone`() {
        assertTrue(Japanese.readings("nothing to read here").isEmpty())
    }
}
