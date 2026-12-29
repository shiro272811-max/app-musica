package com.music.bitchord.data.innertube

import com.music.bitchord.data.TrackLog

/**
 * Deja en el registro QUE cookies de sesion estan presentes, nunca su valor.
 *
 * Hace falta porque "no suena" puede ser dos cosas muy distintas: que la sesion
 * no llegue al resolvedor, o que llegue y el token anti-bot salga malo. Sin
 * saber si estan las cookies que firman la peticion (SAPISID y las __Secure-
 * PAPI) no hay forma de distinguirlas, y adivinando se pierden dias.
 *
 * Solo nombres y longitudes: los valores son credenciales y no se escriben.
 */
object SessionShape {

    /** Las que firman la peticion ante YouTube con la cuenta del usuario. */
    private val SIGNING = setOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")

    /** Las que identifican la sesion y el canal. */
    private val IDENTITY = setOf("SID", "HSID", "SSID", "APISID", "LOGIN_INFO")

    fun describe(cookieHeader: String?): String {
        if (cookieHeader.isNullOrBlank()) return "sin cookies"
        val names = cookieHeader.split(';').mapNotNull { entry ->
            val name = entry.substringBefore('=').trim()
            if (name.isEmpty()) null else name
        }
        val signing = SIGNING.filter { it in names }
        val identity = IDENTITY.filter { it in names }
        return buildString {
            append("cookies=").append(names.size)
            append(" firmantes=").append(if (signing.isEmpty()) "NINGUNA" else signing.joinToString(","))
            append(" identidad=").append(if (identity.isEmpty()) "ninguna" else identity.joinToString(","))
            append(" largo=").append(cookieHeader.length)
        }
    }

    /** Una linea por asignacion, para que el registro diga de donde salio. */
    fun log(where: String, cookieHeader: String?) {
        TrackLog.w("SessionShape", "$where: ${describe(cookieHeader)}")
    }
}
