package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import com.music.bitchord.ui.player.CaseteDeck
import com.music.bitchord.ui.player.CuadranteDeck
import com.music.bitchord.ui.player.CaseteLetras
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue
import org.jetbrains.skia.Image as SkiaImage

/**
 * Dibuja las pantallas de los temas de verdad, con el mismo composable que va
 * en la app, y guarda un PNG de cada una a 1080 x 2340.
 *
 * Sirve para mirarlas sin instalar nada: el CI las renderiza y las publica en la
 * rama `shots`. No son laminas de diseno: es el codigo que corre en el telefono.
 */
class TemaShotsTest {

    /** Una imagen del APK o de la carpeta de descargas, la que exista. */
    private fun imagen(nombre: String): ImageBitmap? {
        val rutas = listOf(
            "../app/src/main/assets/turntable/$nombre",
            "app/src/main/assets/turntable/$nombre",
            "/downloads/$nombre",
        )
        for (r in rutas) {
            val f = File(r)
            if (f.isFile) return SkiaImage.makeFromEncoded(f.readBytes()).toComposeImageBitmap()
        }
        return null
    }

    /**
     * Dibuja a la escala de letra del sistema que se le pase. El telefono de el
     * casi seguro no esta en 1.0: con la letra grande se ven los desbordes que
     * en el render a escala 1.0 no aparecen.
     */
    private fun retratar(
        nombre: String,
        escala: Float = 1f,
        densidad: Float = 1f,
        contenido: @Composable () -> Unit,
    ) {
        val salida = File("build/shots").apply { mkdirs() }
        val escena = ImageComposeScene(1080, 2340, Density(densidad, escala)) {
            Box(Modifier.fillMaxSize()) { contenido() }
        }
        File(salida, "$nombre.png").writeBytes(escena.render(0L).encodeToData()!!.bytes)
        escena.close()
    }

    /**
     * Una portada de mentira, para ver como caen los estuches.
     *
     * Un relleno neutro y parejo: mientras no haya caratulas de verdad, la
     * portada no tiene que llamar la atencion ni competir con el tema. Antes
     * eran bandas de color con un circulo en el medio, y parecia una cinta.
     */
    private fun portada(semilla: Int = 0): ImageBitmap {
        val lado = 512
        val superficie = org.jetbrains.skia.Surface.makeRasterN32Premul(lado, lado)
        val lienzo = superficie.canvas
        val pincel = org.jetbrains.skia.Paint()
        val grises = listOf(0xFF57514A, 0xFF5B554D, 0xFF524C45, 0xFF5A544C, 0xFF554F47)
        pincel.color = grises[semilla % grises.size].toInt()
        lienzo.drawRect(
            org.jetbrains.skia.Rect.makeXYWH(0f, 0f, lado.toFloat(), lado.toFloat()),
            pincel,
        )
        return superficie.makeImageSnapshot().toComposeImageBitmap()
    }

    @Test
    fun caseteInicio() {
        val arte = portada()
        retratar("casete-inicio") {
            CaseteInicio(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-inicio.webp"),
                estante1 = listOf(
                    CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                    CaseteArte("POST MORTEM", "Dillom", arte),
                    CaseteArte("ULTRALIGHT", "Wes", arte),
                ),
                estante3 = listOf(
                    CaseteArte("TRIPOLAR", "Usted Señalemelo", arte),
                    CaseteArte("OSCURO ÉXTASIS", "Wes", arte),
                    CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                    CaseteArte("RETRO C", "Retro Se", arte),
                ),
                reciente = "LA NUEVA VIOLENCIA - Dillom",
            )
        }
    }

    @Test
    fun caseteBiblioteca() {
        val arte = portada()
        retratar("casete-biblioteca") {
            CaseteBiblioteca(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-biblioteca.webp"),
                recientes = listOf(
                    CaseteLomo("BONEY M.", "RASPUTIN", "C-90", arte),
                    CaseteLomo("DAFT PUNK", "RANDOM ACCESS MEMORIES", "RD-986-2", arte),
                    CaseteLomo("QUEEN", "THE GAME", "S54583-8", arte),
                ),
                ahoraTitulo = "Rasputin - Boney M.",
                lomos = listOf(
                    CaseteLomo("BONEY M.", "RASPUTIN / NIGHTFLIGHT", "C-90", arte),
                    CaseteLomo("ABBA", "ARRIVAL", "MO-87938-4", arte, Color(0xFF46403A), Color(0xFF242220)),
                    CaseteLomo("QUEEN", "THE GAME", "S54583-8", arte),
                    CaseteLomo("DAVID BOWIE", "LET'S DANCE", "244253-6", arte, Color(0xFFD27870), Color(0xFFEEE8D8)),
                    CaseteLomo("MADONNA", "LIKE A VIRGIN", "S34253-7", arte),
                    CaseteLomo("THE POLICE", "SYNCHRONICITY", "AMC-27482-6", arte, Color(0xFF46403A), Color(0xFF242220)),
                    CaseteLomo("BLONDIE", "PARALLEL LINES", "MC-47283-8", arte),
                    CaseteLomo("DAFT PUNK", "RANDOM ACCESS MEMORIES", "RD-986-2", arte),
                    CaseteLomo("MICHAEL JACKSON", "THRILLER", "C-90", arte, Color(0xFF46403A), Color(0xFF242220)),
                    CaseteLomo("NEW ORDER", "SUBSTANCE", "384282-2", arte),
                    CaseteLomo("DEPECHE MODE", "VIOLATOR", "STEREO-C", arte),
                    CaseteLomo("TALKING HEADS", "REMAIN IN LIGHT", "ANC-28366-7", arte),
                ),
            )
        }
    }

    @Test
    fun caseteAjustesMaqueta() {
        retratar("casete-ajustes-maqueta") {
            CaseteAjustes(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-ajustes.webp"),
            )
        }
    }

    @Test
    fun caseteDeck() {
        retratar("casete-reproductor") {
            CaseteDeck(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-reproductor.webp"),
                playing = true,
                progreso = 0.4f,
                titulo = "RASPUTIN",
                artista = "BONEY M.",
                transcurrido = "01:42",
                restante = "04:12",
            )
        }
    }

    @Test
    fun caseteLetras() {
        retratar("casete-letras") {
            CaseteLetras(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-letras.webp"),
                titulo = "01 • Rasputin – Boney M.",
                subtitulo = "lyrics & liner notes • j-card booklet",
                lineas = listOf(
                    "There lived a certain man in Russia long ago",
                    "He was big and strong, in his eyes a flaming glow",
                    "Most people looked at him with terror and with fear",
                    "But to Moscow chicks he was such a lovely dear",
                ),
                actual = 1,
                transcurrido = "01:42",
                restante = "04:12",
            )
        }
    }

    @Test
    fun cuadranteInicio() {
        val arte = portada()
        retratar("cuadrante-inicio") {
            CuadranteInicio(
                modifier = Modifier.fillMaxSize(),
                placa = imagen("cuadrante-placa.webp"),
                estante1 = listOf(
                    CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "SINT", "FLAC 16-BIT", arte),
                    CuadranteTarjeta("POST MORTEM", "Dillom", "SYNTH", "", arte),
                    CuadranteTarjeta("ULTRALIGHT", "Wes", "ELECTRONIC", "", arte),
                ),
                estante2 = listOf(
                    CuadranteTarjeta("TRIPOLAR", "Usted Señalemelo", "", "", arte),
                    CuadranteTarjeta("OSCURO ÉXTASIS", "Wes", "", "", arte),
                    CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "", arte),
                ),
                recientes = listOf(
                    CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "FLAC 16-BIT 44.1 KHZ", arte),
                    CuadranteTarjeta("AMIGOS", "Wes", "", "FLAC 24-BIT", arte),
                ),
                transcurrido = "0:24",
                restante = "-2:45",
                progreso = 0.18f,
            )
        }
    }

    @Test
    fun cuadranteBiblioteca() {
        val arte = portada()
        retratar("cuadrante-biblioteca") {
            CuadranteBiblioteca(
                modifier = Modifier.fillMaxSize(),
                placa = imagen("cuadrante-placa.webp"),
                subtitulo = "622 CANCIONES",
                albumes = listOf(
                    CuadranteAlbum("LA NUEVA VIOLENCIA", "Dillom", "FLAC 16-BIT 44.1 KHZ", arte),
                    CuadranteAlbum("POST MORTEM", "Dillom", "", arte),
                    CuadranteAlbum("TRIPOLAR", "Usted Señalemelo", "", arte),
                ),
                listas = listOf(
                    CuadranteAlbum("FAVORITOS", "99 temas", "", arte),
                    CuadranteAlbum("NOCTURNO", "45 temas", "", arte),
                ),
                canciones = listOf(
                    CuadranteCancion("LA NUEVA VIOLENCIA", "Dillom", "FLAC 16-BIT 44.1 KHZ", "3:14", arte),
                    CuadranteCancion("POST MORTEM", "Dillom", "FLAC 16-BIT", "2:45", arte),
                    CuadranteCancion("AMIGOS", "Wos", "FLAC 24-BIT", "4:01", arte),
                ),
                transcurrido = "0:24",
                restante = "-2:45",
                progreso = 0.18f,
            )
        }
    }

    @Test
    fun cuadranteRuleta() {
        retratar("cuadrante-ruleta") {
            CuadranteRuleta(
                modifier = Modifier.fillMaxSize(),
                base = imagen("cuadrante-ruleta.webp"),
                contador = "41 of 622",
                nombres = listOf(
                    NombreRuleta(-70.3f, "DILLOM"),
                    NombreRuleta(-55.4f, "ROSALÍA"),
                    NombreRuleta(-41.1f, "QUEEN"),
                    NombreRuleta(-28.3f, "BAD BUNNY"),
                    NombreRuleta(-17.3f, "DAFT PUNK"),
                    NombreRuleta(-5.0f, "DILLOM"),
                    NombreRuleta(8.8f, "THE WEEKND"),
                    NombreRuleta(21.2f, "BONEY M."),
                    NombreRuleta(35.0f, "GORILLAZ"),
                    NombreRuleta(47.8f, "WOS"),
                    NombreRuleta(62.4f, "DUA LIPA"),
                ),
                fichaTitulo = "LA NUEVA VIOLENCIA",
                fichaArtista = "Dillom",
                fichaChip = "FLAC 16-BIT 44.1 KHZ",
                recientes = listOf(
                    RuletaReciente("QUEEN", "Another One Bites"),
                    RuletaReciente("ROSALÍA", "Motomami"),
                    RuletaReciente("BONEY M.", "Rasputin"),
                ),
                miniTitulo = "LA NUEVA VIOLENCIA",
                miniArtista = "Dillom",
                miniTranscurrido = "0:24",
                miniTotal = "2:45",
                miniProgreso = 0.18f,
                hablando = true,
                vozLinea1 = "Salió DILLOM. Te recomiendo «Motomami»",
                vozLinea2 = "de ROSALÍA, para seguir girando.",
            )
        }
    }
    /**
     * La ruleta, abierta desde la tecla MENU del mueble y cerrada con su
     * chevron. Toca las zonas de verdad del mueble y de la ruleta: si el
     * cableado se rompe, esto no compila o falla.
     */
    @Test
    fun cuadranteRuletaAbreYCierra() {
        val arte = portada()
        val abierta = mutableStateOf(false)
        var nombreTocado = -1
        val salida = File("build/shots").apply { mkdirs() }

        val escena = ImageComposeScene(1080, 2340, Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                CuadranteDeck(
                    modifier = Modifier.fillMaxSize(),
                    playing = true,
                    progreso = 0.4f,
                    volumen = 0.5f,
                    caratula = arte,
                    placa = imagen("cuadrante-placa.webp"),
                    titulo = "RASPUTIN",
                    artista = "BONEY M.",
                    transcurrido = "01:42",
                    restante = "-04:12",
                    onMenu = { abierta.value = true },
                )
                if (abierta.value) {
                    CuadranteRuleta(
                        modifier = Modifier.fillMaxSize(),
                        base = imagen("cuadrante-ruleta.webp"),
                        contador = "41 of 622",
                        nombres = listOf(
                            NombreRuleta(-70.3f, "DILLOM"),
                            NombreRuleta(-55.4f, "ROSALÍA"),
                            NombreRuleta(-41.1f, "QUEEN"),
                            NombreRuleta(-28.3f, "BAD BUNNY"),
                            NombreRuleta(-17.3f, "DAFT PUNK"),
                            NombreRuleta(-5.0f, "DILLOM"),
                            NombreRuleta(8.8f, "THE WEEKND"),
                            NombreRuleta(21.2f, "BONEY M."),
                            NombreRuleta(35.0f, "GORILLAZ"),
                            NombreRuleta(47.8f, "WOS"),
                            NombreRuleta(62.4f, "DUA LIPA"),
                        ),
                        fichaTitulo = "LA NUEVA VIOLENCIA",
                        fichaArtista = "Dillom",
                        fichaChip = "FLAC 16-BIT 44.1 KHZ",
                        recientes = listOf(
                            RuletaReciente("QUEEN", "Another One Bites"),
                            RuletaReciente("ROSALÍA", "Motomami"),
                            RuletaReciente("BONEY M.", "Rasputin"),
                        ),
                        miniTitulo = "LA NUEVA VIOLENCIA",
                        miniArtista = "Dillom",
                        miniTranscurrido = "0:24",
                        miniTotal = "2:45",
                        miniProgreso = 0.18f,
                        onCerrar = { abierta.value = false },
                        onNombre = { i ->
                            nombreTocado = i
                            abierta.value = false
                        },
                    )
                }
            }
        }
        fun toque(x: Float, y: Float) {
            escena.sendPointerEvent(PointerEventType.Press, Offset(x, y))
            escena.sendPointerEvent(PointerEventType.Release, Offset(x, y))
            escena.render(System.nanoTime())
        }
        fun foto(nombre: String) {
            File(salida, "$nombre.png").writeBytes(escena.render(System.nanoTime()).encodeToData()!!.bytes)
        }

        foto("cuadrante-deck")
        // La tecla MENU del mueble, en el marco de 1080 x 2340.
        toque(950f, 1747f)
        assertTrue(abierta.value, "la tecla MENU no abrio la ruleta")
        foto("cuadrante-ruleta-abierta")

        // Un nombre del aro: el que esta a -5 grados.
        val rad = (-5.0) * Math.PI / 180.0
        toque((-120f + 425f * cos(rad)).toFloat(), (1196f + 425f * sin(rad)).toFloat())
        assertTrue(nombreTocado >= 0, "la rueda no respondio al toque")
        assertTrue(!abierta.value, "tocar un nombre no cerro la ruleta")

        // Se vuelve a abrir y se cierra con el chevron de la esquina.
        toque(950f, 1747f)
        assertTrue(abierta.value, "la ruleta no se volvio a abrir")
        toque(60f, 230f)
        assertTrue(!abierta.value, "el chevron no cerro la ruleta")
        foto("cuadrante-ruleta-cerrada")

        escena.close()
    }

    /**
     * Ajustes con el vestido del tema Casete. Dibuja el grupo de verdad, el
     * mismo que usa la app, con las secciones y los rotulos reales de la
     * pantalla; las filas de abajo son de muestra, porque los controles viven
     * en el modulo Android.
     */
    @Test
    fun caseteAjustes() {
        val franja = imagen("casete-franja.webp")
        retratar("casete-ajustes") {
            Column(
                Modifier
                    .fillMaxSize()
                    // El fondo oscuro es el del reproductor: la hoja de papel
                    // se lee como tarjeta, que es lo que es.
                    .background(Color(0xFF171512))
                    .padding(top = 48.dp),
            ) {
                Text(
                    "AJUSTES",
                    modifier = Modifier.padding(start = 20.dp, bottom = 6.dp),
                    color = Color(0xFFF3EDDD),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
                GrupoAjustesCasete(header = "Calidad de audio", franja = franja) {
                    FilaAjuste("Audio de alta calidad", "320 kbps, siempre que se pueda")
                    FilaAjuste("Descargar solo con Wi-Fi", "No gasta datos moviles", interruptor = true)
                }
                GrupoAjustesCasete(header = "Reproducción", franja = franja) {
                    FilaAjuste("Ocultar barra de estado en el reproductor", "Reloj, bateria y notificaciones")
                    FilaAjuste("Reducir desenfoque dinamico", "Cambia el cristal esmerilado por fondos solidos", interruptor = true)
                }
                GrupoAjustesCasete(
                    header = "Apariencia",
                    footer = "Los temas cambian colores, esquinas y tipografia a la vez.",
                    franja = franja,
                ) {
                    FilaAjuste("Temas", "Colores, esquinas y tipografia, todo a la vez.")
                    FilaAjuste("Tema", "Casete")
                }
            }
        }
    }

    /** Una fila de Ajustes: rotulo, subtitulo y control a la derecha. */
    @Composable
    private fun FilaAjuste(titulo: String, subtitulo: String, interruptor: Boolean = false) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(titulo, color = Color(0xFF2B2620), fontSize = 17.sp)
                Text(subtitulo, color = Color(0xFF6B645A), fontSize = 13.sp)
            }
            Spacer(Modifier.width(12.dp))
            if (interruptor) {
                Row(
                    Modifier
                        .width(52.dp)
                        .height(30.dp)
                        .background(Color(0xFF8A6B45), RoundedCornerShape(15.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Spacer(
                        Modifier
                            .size(24.dp)
                            .background(Color(0xFFF7F2E6), RoundedCornerShape(12.dp)),
                    )
                }
            } else {
                Text("\u203A", color = Color(0xFF8A8378), fontSize = 22.sp)
            }
        }
    }

    /**
     * Las pantallas del tema dibujadas con la letra del sistema grande, como en
     * el telefono de el. Si aca se pisan los textos, el defecto esta en el
     * tamano fijo y no en el telefono.
     */
    @Test
    fun escalaDeLetraGrande() {
        val arte = portada()
        for (escala in listOf(1.3f, 1.5f)) {
            val sufijo = if (escala == 1.3f) "13" else "15"
            retratar("casete-inicio-$sufijo", escala) {
                CaseteInicio(
                    modifier = Modifier.fillMaxSize(),
                    base = imagen("casete-inicio.webp"),
                    estante1 = listOf(
                        CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                        CaseteArte("POST MORTEM", "Dillom", arte),
                        CaseteArte("ULTRALIGHT", "Wes", arte),
                    ),
                    estante3 = listOf(
                        CaseteArte("TRIPOLAR", "Usted Señalemelo", arte),
                        CaseteArte("OSCURO ÉXTASIS", "Wes", arte),
                        CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                        CaseteArte("RETRO C", "Retro Se", arte),
                    ),
                    reciente = "LA NUEVA VIOLENCIA - Dillom",
                )
            }
            retratar("casete-reproductor-$sufijo", escala) {
                CaseteDeck(
                    modifier = Modifier.fillMaxSize(),
                    base = imagen("casete-reproductor.webp"),
                    playing = true,
                    progreso = 0.4f,
                    titulo = "RASPUTIN",
                    artista = "BONEY M.",
                    transcurrido = "01:42",
                    restante = "04:12",
                )
            }
            retratar("cuadrante-inicio-$sufijo", escala) {
                CuadranteInicio(
                    modifier = Modifier.fillMaxSize(),
                    placa = imagen("cuadrante-placa.webp"),
                    estante1 = listOf(
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "SINT", "FLAC 16-BIT", arte),
                        CuadranteTarjeta("POST MORTEM", "Dillom", "SYNTH", "", arte),
                        CuadranteTarjeta("ULTRALIGHT", "Wes", "ELECTRONIC", "", arte),
                    ),
                    estante2 = listOf(
                        CuadranteTarjeta("TRIPOLAR", "Usted Señalemelo", "", "", arte),
                        CuadranteTarjeta("OSCURO ÉXTASIS", "Wes", "", "", arte),
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "", arte),
                    ),
                    recientes = listOf(
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "FLAC 16-BIT 44.1 KHZ", arte),
                        CuadranteTarjeta("AMIGOS", "Wes", "", "FLAC 24-BIT", arte),
                    ),
                    transcurrido = "0:24",
                    restante = "-2:45",
                    progreso = 0.18f,
                )
            }
        }
    }

    /**
     * Las pantallas del tema con la densidad de un telefono de verdad (2.75 y
     * 3.0), que es como las mira el. Un lienzo de 1080 px a densidad 2.75 son
     * 393 dp de ancho, lo mismo que su Redmi.
     */
    @Test
    fun densidadReal() {
        val arte = portada()
        for (densidad in listOf(2.75f, 3.0f)) {
            val sufijo = if (densidad == 2.75f) "275" else "300"
            retratar("densidad-casete-inicio-$sufijo", densidad = densidad) {
                CaseteInicio(
                    modifier = Modifier.fillMaxSize(),
                    base = imagen("casete-inicio.webp"),
                    estante1 = listOf(
                        CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                        CaseteArte("POST MORTEM", "Dillom", arte),
                        CaseteArte("ULTRALIGHT", "Wes", arte),
                    ),
                    estante3 = listOf(
                        CaseteArte("TRIPOLAR", "Usted Señalemelo", arte),
                        CaseteArte("OSCURO ÉXTASIS", "Wes", arte),
                        CaseteArte("LA NUEVA VIOLENCIA", "Dillom", arte),
                        CaseteArte("RETRO C", "Retro Se", arte),
                    ),
                    reciente = "LA NUEVA VIOLENCIA - Dillom",
                )
            }
            retratar("densidad-casete-reproductor-$sufijo", densidad = densidad) {
                CaseteDeck(
                    modifier = Modifier.fillMaxSize(),
                    base = imagen("casete-reproductor.webp"),
                    playing = true,
                    progreso = 0.4f,
                    titulo = "RASPUTIN",
                    artista = "BONEY M.",
                    transcurrido = "01:42",
                    restante = "04:12",
                )
            }
            retratar("densidad-cuadrante-inicio-$sufijo", densidad = densidad) {
                CuadranteInicio(
                    modifier = Modifier.fillMaxSize(),
                    placa = imagen("cuadrante-placa.webp"),
                    estante1 = listOf(
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "SINT", "FLAC 16-BIT", arte),
                        CuadranteTarjeta("POST MORTEM", "Dillom", "SYNTH", "", arte),
                        CuadranteTarjeta("ULTRALIGHT", "Wes", "ELECTRONIC", "", arte),
                    ),
                    estante2 = listOf(
                        CuadranteTarjeta("TRIPOLAR", "Usted Señalemelo", "", "", arte),
                        CuadranteTarjeta("OSCURO ÉXTASIS", "Wes", "", "", arte),
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "", arte),
                    ),
                    recientes = listOf(
                        CuadranteTarjeta("LA NUEVA VIOLENCIA", "Dillom", "", "FLAC 16-BIT 44.1 KHZ", arte),
                        CuadranteTarjeta("AMIGOS", "Wes", "", "FLAC 24-BIT", arte),
                    ),
                    transcurrido = "0:24",
                    restante = "-2:45",
                    progreso = 0.18f,
                )
            }
        }
    }

    /**
     * El tema Casete completo, como su maqueta: saludo en dos lineas, la fila de
     * recientes con "Playing" y su tiempo, y el control de volumen del pie.
     */
    @Test
    fun caseteInicioMaqueta() {
        val arte = portada()
        retratar("casete-inicio-maqueta", densidad = 2.75f) {
            CaseteInicio(
                modifier = Modifier.fillMaxSize(),
                base = imagen("casete-inicio.webp"),
                saludo = "BUENOS DÍAS",
                saludoIngles = "GOOD MORNING",
                estante1 = listOf(
                    CaseteArte("Rasputin", "Boney M.", arte),
                    CaseteArte("Another One Bites", "Queen", arte),
                    CaseteArte("Let's Dance", "David Bowie", arte),
                ),
                cintas = listOf(
                    CaseteCinta("80s Pop Favorites", "C-90", "45 min", Color(0xFFE2C478), Color(0xFFEEE8D8)),
                    CaseteCinta("Summer Road Trip Mix", "", "", Color(0xFFD27870), Color(0xFFEEE8D8)),
                    CaseteCinta("Late Night Synth", "", "", Color(0xFF46403A), Color(0xFF242220)),
                    CaseteCinta("Disco Classics Vol. 1", "", "", Color(0xFFC83C3C), Color(0xFFEEE8D8)),
                ),
                estante3 = listOf(
                    CaseteArte("Rasputin", "Boney M.", arte),
                    CaseteArte("Random Access Memories", "Daft Punk", arte),
                    CaseteArte("Thriller", "Michael Jackson", arte),
                    CaseteArte("The Game", "Queen", arte),
                ),
                reciente = "Rasputin - Boney M.",
                recienteTiempo = "1:42",
                volumen = 0.62f,
            )
        }
    }

}
