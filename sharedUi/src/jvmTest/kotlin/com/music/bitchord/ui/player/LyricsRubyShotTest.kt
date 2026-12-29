package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.lyrics.LyricLine
import java.io.File
import kotlin.test.Test

/**
 * Dibuja la fila de letra de verdad, con su ruby, y guarda el cuadro.
 *
 * No es una lamina: corre el mismo composable que la pantalla del reproductor,
 * con las mismas reglas de ruby, y lo renderiza fuera de pantalla.
 */
class LyricsRubyShotTest {

    private fun captura(nombre: String, lineas: List<String>) {
        val salida = File("build/letras").apply { mkdirs() }
        val escena = ImageComposeScene(1080, 1500, Density(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B0A0C))
                    .padding(horizontal = 48.dp, vertical = 40.dp),
            ) {
                lineas.forEachIndexed { i, texto ->
                    PanelVoice(
                        line = LyricLine(timeMs = i * 4_000L, text = texto),
                        clock = mutableLongStateOf(0L),
                        style = TextStyle(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        ),
                        isActive = i == 0,
                        sung = i == 0,
                        synced = true,
                        browsing = false,
                        glowAlpha = 0f,
                        room = 0.dp,
                        alignEnd = false,
                        romaji = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                    )
                }
            }
        }
        File(salida, "$nombre.png").writeBytes(escena.render(0L).encodeToData()!!.bytes)
        escena.close()
    }

    @Test
    fun japones() {
        captura(
            "japones",
            listOf(
                "沈むように溶けてゆくように",
                "二人だけの空が広がる夜に",
                "「さよなら」だけだった",
                "その一言で全てが分かった",
                "日が沈み出した空と君の姿",
                "フェンス越しに重なっていた",
            ),
        )
    }

    @Test
    fun coreano() {
        captura(
            "coreano",
            listOf(
                "날 데려가 줄래?",
                "나의 이 가난한 상상력으론",
                "떠올릴 수 없는 곳으로",
                "저기 멀리 from earth to mars",
                "꼭 같이 가줄래?",
                "그곳이 어디든, 오랜 외로움",
            ),
        )
    }
}
