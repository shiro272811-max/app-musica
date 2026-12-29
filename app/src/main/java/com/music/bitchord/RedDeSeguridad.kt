package com.music.bitchord

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Si un tema tumba la app, que no lo deje afuera de su propia app.
 *
 * Cuando el proceso muere por una excepcion, esto guarda el detalle en un
 * archivo y deja una marca. En el arranque siguiente, antes de que se lea el
 * tema guardado, se vuelve al tema de bienvenida: la app abre siempre. El
 * archivo queda para compartirlo.
 */
object RedDeSeguridad {

    private const val PREFS_TEMA = "theme_store"
    private const val KEY_ACTIVE = "active_id"

    private const val PREFS_FALLOS = "fallos"
    private const val KEY_PENDIENTE = "pendiente"
    private const val KEY_HUBO = "hubo_fallo"
    private const val KEY_TEMA = "tema"

    private const val CARPETA = "fallos"
    private const val ARCHIVO = "ultimo-fallo.txt"

    /** Engancha el manejador de excepciones sin perder el que ya estaba. */
    fun instalar(context: Context) {
        val app = context.applicationContext
        val previo = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { hilo, error ->
            runCatching { anotar(app, hilo, error) }
            previo?.uncaughtException(hilo, error)
        }
    }

    /**
     * Se llama antes de leer el tema guardado. Si la corrida anterior murio con
     * un tema puesto, ese tema vuelve al de bienvenida. La marca se limpia para
     * que un fallo viejo no siga pisando el tema elegido despues.
     */
    fun recuperar(context: Context) {
        runCatching {
            val fallos = context.getSharedPreferences(PREFS_FALLOS, Context.MODE_PRIVATE)
            if (!fallos.getBoolean(KEY_PENDIENTE, false)) return
            val temaQueMurio = fallos.getString(KEY_TEMA, null)
            val tema = context.getSharedPreferences(PREFS_TEMA, Context.MODE_PRIVATE)
            if (temaQueMurio != null && tema.getString(KEY_ACTIVE, null) == temaQueMurio) {
                // commit y no apply: el tema se lee en la linea siguiente.
                tema.edit()
                    .putString(KEY_ACTIVE, com.music.bitchord.themes.ThemeStore.TEMA_BIENVENIDA)
                    .commit()
            }
            fallos.edit()
                .putBoolean(KEY_PENDIENTE, false)
                .putBoolean(KEY_HUBO, true)
                .commit()
        }
    }

    /** Si alguna vez hubo un fallo guardado. */
    fun huboFallo(context: Context): Boolean =
        context.getSharedPreferences(PREFS_FALLOS, Context.MODE_PRIVATE).getBoolean(KEY_HUBO, false)

    /** El detalle del ultimo fallo, o null si no hay. */
    fun leerUltimo(context: Context): String? {
        val copias = listOfNotNull(
            File(File(context.filesDir, CARPETA), ARCHIVO),
            context.getExternalFilesDir(null)?.let { File(File(it, CARPETA), ARCHIVO) },
        )
        return copias.firstOrNull { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }
    }

    /** Donde esta el archivo que se puede compartir, si existe. */
    fun rutaUltimo(context: Context): String? {
        val externo = context.getExternalFilesDir(null)?.let { File(File(it, CARPETA), ARCHIVO) }
        if (externo != null && externo.isFile) return externo.absolutePath
        val interno = File(File(context.filesDir, CARPETA), ARCHIVO)
        return if (interno.isFile) interno.absolutePath else null
    }

    private fun anotar(app: Context, hilo: Thread, error: Throwable) {
        val tema = runCatching {
            app.getSharedPreferences(PREFS_TEMA, Context.MODE_PRIVATE).getString(KEY_ACTIVE, null)
        }.getOrNull()
        val cuando = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val texto = buildString {
            appendLine("Sincopa - fallo")
            appendLine("cuando: " + cuando)
            appendLine("tema activo: " + (tema ?: "(ninguno)"))
            appendLine(
                "aparato: " + Build.MANUFACTURER + " " + Build.MODEL +
                    " - Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")",
            )
            appendLine("hilo: " + hilo.name)
            appendLine()
            appendLine(error.stackTraceToString())
        }
        runCatching {
            val dir = File(app.filesDir, CARPETA).apply { mkdirs() }
            File(dir, ARCHIVO).writeText(texto)
        }
        runCatching {
            val externo = app.getExternalFilesDir(null) ?: return@runCatching
            val dir = File(externo, CARPETA).apply { mkdirs() }
            File(dir, ARCHIVO).writeText(texto)
        }
        runCatching {
            app.getSharedPreferences(PREFS_FALLOS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDIENTE, true)
                .putString(KEY_TEMA, tema)
                .commit()
        }
    }
}
