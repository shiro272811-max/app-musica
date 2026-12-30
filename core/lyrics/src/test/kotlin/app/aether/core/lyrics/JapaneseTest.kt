package app.aether.core.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Japanese read the way it is written: by the word, with its kanji, literally. */
class JapaneseTest {
    private fun r(s: String) = Japanese.romanise(s)

    @Test fun `a kanji is read by the word it is in`() = assertEquals("kimi ni tsuzuru", r("君に綴る"))

    @Test fun `the whole line, particles and all`() =
        assertEquals("watashi wa kimi no koto ga suki desu", r("私は君のことが好きです"))

    @Test fun `a small tsu doubles the sound and a long vowel holds`() {
        assertEquals("happiiendo", r("ハッピーエンド"))
        assertEquals("dezaato o tabeta", r("デザートを食べた"))
    }

    @Test fun `today is read as its word, not as two characters`() {
        assertEquals("kyou wa ii tenki desu ne", r("今日はいい天気ですね"))
        assertEquals("toukyou tawaa", r("東京タワー"))
    }

    @Test fun `a particle is read as it is said`() {
        assertEquals("gakkou e ikimasu", r("学校へ行きます"))
        assertEquals("nani o shiteimasu ka", r("何をしていますか"))
    }

    @Test fun `what a conjugation adds is read with its word`() {
        assertEquals("setsunakute naita", r("切なくて泣いた"))
        assertEquals("toukyou tawaa o miageta", r("東京タワーを見上げた"))
        assertEquals("kimi ni tsuzuru kotoba o sagashite", r("君に綴る言葉を探して"))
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
