package com.argisofttechnology.argialarm

import android.content.Context
import android.text.format.DateFormat
import java.util.Locale

/**
 * Todo el texto que se refiere a una hora o a unos dias sale de aqui. Tres formas distintas:
 *
 * - display(): la hora en pantalla, con el formato de 12 o 24 horas que tenga el telefono.
 * - days(): los dias en palabras, para leer la alarma entera de un tiron.
 * - speak(): la frase que se dice en voz alta cuando suena la alarma. No se lee "7:30", se dice
 *   "Son las 7 y media de la mañana", que es lo que entiende una persona.
 */
object ClockText {

    fun display(context: Context, hour: Int, minute: Int): String =
        if (DateFormat.is24HourFormat(context)) {
            String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        } else {
            val h = if (hour % 12 == 0) 12 else hour % 12
            val suffix = context.getString(if (hour < 12) R.string.am else R.string.pm)
            String.format(Locale.getDefault(), "%d:%02d %s", h, minute, suffix)
        }

    /** "lunes, miercoles y viernes", "todos los dias" o "una sola vez". */
    fun days(context: Context, days: Set<Int>): String {
        if (days.isEmpty()) return context.getString(R.string.days_once)
        if (days.size >= 7) return context.getString(R.string.days_all)
        val names = context.resources.getStringArray(R.array.days)
        val list = (1..7).filter { it in days }.map { names[it - 1] }
        if (list.size == 1) return list[0]
        return list.dropLast(1).joinToString(", ") +
            context.getString(R.string.list_and) + list.last()
    }

    /**
     * La frase que se oye al sonar. Se usa el reloj de 12 horas siempre, porque "son las 19 y 30"
     * no lo dice nadie.
     */
    fun speak(context: Context, hour24: Int, minute: Int): String {
        val h = if (hour24 % 12 == 0) 12 else hour24 % 12
        val timeText = when (minute) {
            0 -> context.getString(R.string.time_exact, h)
            15 -> context.getString(R.string.time_quarter, h)
            30 -> context.getString(R.string.time_half, h)
            else -> context.getString(R.string.time_minutes, h, minute)
        }
        val period = when {
            hour24 < 12 -> context.getString(R.string.period_morning)
            hour24 < 20 -> context.getString(R.string.period_afternoon)
            else -> context.getString(R.string.period_evening)
        }
        return if (h == 1) {
            context.getString(R.string.speak_one, timeText, period)
        } else {
            context.getString(R.string.speak_time, timeText, period)
        }
    }

    /** Cuenta atras del temporizador: "12 minutos y 5 segundos". */
    fun duration(context: Context, millis: Long): String {
        val total = (millis / 1000L).coerceAtLeast(0L)
        val minutos = total / 60L
        val segundos = total % 60L
        return when {
            minutos == 0L -> context.resources.getQuantityString(
                R.plurals.speak_seconds, segundos.toInt(), segundos.toInt()
            )
            segundos == 0L -> context.resources.getQuantityString(
                R.plurals.speak_minutes, minutos.toInt(), minutos.toInt()
            )
            else -> context.getString(
                R.string.speak_minutes_seconds,
                context.resources.getQuantityString(R.plurals.speak_minutes, minutos.toInt(), minutos.toInt()),
                context.resources.getQuantityString(R.plurals.speak_seconds, segundos.toInt(), segundos.toInt())
            )
        }
    }
}
