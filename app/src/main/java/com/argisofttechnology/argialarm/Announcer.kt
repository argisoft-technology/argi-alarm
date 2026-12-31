package com.argisofttechnology.argialarm

import android.content.Context
import android.os.Build
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * La voz de la alarma. Se pide el motor de voz del telefono y se dice la frase una vez, cuando
 * esta listo. Si el telefono no tiene voz para ese idioma, se queda callada: la alarma suena
 * igual, con su sonido y su vibracion, y la pantalla sigue diciendo la hora.
 */
class Announcer(private val context: Context) {

    private var motor: TextToSpeech? = null
    private var listo = false
    private var pendiente: String? = null

    fun start() {
        motor = TextToSpeech(context.applicationContext) { estado ->
            if (estado != TextToSpeech.SUCCESS) return@TextToSpeech
            val tts = motor ?: return@TextToSpeech
            val idioma = if (Build.VERSION.SDK_INT >= 24) {
                context.resources.configuration.locales[0]
            } else {
                @Suppress("DEPRECATION")
                context.resources.configuration.locale
            }
            val resultado = tts.setLanguage(idioma)
            if (resultado == TextToSpeech.LANG_MISSING_DATA || resultado == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(Locale.getDefault())
            }
            listo = true
            val texto = pendiente
            pendiente = null
            if (texto != null) speak(texto)
        }
    }

    fun speak(texto: String) {
        val tts = motor
        if (!listo || tts == null) {
            pendiente = texto
            return
        }
        runCatching { tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "argi-alarma") }
    }

    fun shutdown() {
        runCatching { motor?.stop() }
        runCatching { motor?.shutdown() }
        motor = null
        listo = false
        pendiente = null
    }
}
