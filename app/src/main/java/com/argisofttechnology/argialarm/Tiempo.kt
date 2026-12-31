package com.argisofttechnology.argialarm

import java.util.Locale

/**
 * Las dos cuentas de la app, sin Android y sin estado: asi se pueden probar sin telefono.
 */
object Tiempo {

    /** Cuenta atras del temporizador: "05:09", y "1:05:09" si pasa de una hora. */
    fun cuenta(millis: Long): String {
        val total = (millis / 1000L).coerceAtLeast(0L)
        val horas = total / 3600L
        val minutos = (total % 3600L) / 60L
        val segundos = total % 60L
        return if (horas > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", horas, minutos, segundos)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutos, segundos)
        }
    }

    /** Cronometro con decimas: "00:00.0", y "1:00:00.0" si pasa de una hora. */
    fun crono(millis: Long): String {
        val total = (millis / 100L).coerceAtLeast(0L)
        val decimas = total % 10L
        val segundos = (total / 10L) % 60L
        val minutos = (total / 600L) % 60L
        val horas = total / 36000L
        return if (horas > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d.%d", horas, minutos, segundos, decimas)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d.%d", minutos, segundos, decimas)
        }
    }

    /** Lo que se dice en voz alta de un cronometro: "2 minutos y 5 segundos". */
    fun cronoEnPalabras(millis: Long): String {
        val total = (millis / 1000L).coerceAtLeast(0L)
        val horas = total / 3600L
        val minutos = (total % 3600L) / 60L
        val segundos = total % 60L
        val partes = mutableListOf<String>()
        if (horas > 0L) partes.add("$horas h")
        if (minutos > 0L) partes.add("$minutos min")
        partes.add("$segundos s")
        return partes.joinToString(" ")
    }
}
