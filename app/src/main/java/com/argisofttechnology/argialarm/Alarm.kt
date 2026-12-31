package com.argisofttechnology.argialarm

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Una alarma: hora, minuto, dias de la semana y si esta activada.
 *
 * Los dias van en numero ISO: 1 lunes, 7 domingo. Sin dias marcados, la alarma suena una sola vez
 * y se apaga sola; con dias, vuelve a sonar la semana siguiente.
 *
 * nextTrigger() es una funcion pura sobre un calendario, sin Android, para poder probarla sin
 * telefono: es la cuenta que, si se equivoca, hace que la alarma no suene o suene el dia que no es.
 */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Set<Int>,
    val enabled: Boolean
) {

    /** Cuando toca la proxima vez, en milisegundos, contando desde `from`. */
    fun nextTrigger(from: Calendar): Long {
        val base = from.clone() as Calendar
        for (offset in 0..14) {
            val candidate = base.clone() as Calendar
            candidate.add(Calendar.DAY_OF_MONTH, offset)
            candidate.set(Calendar.HOUR_OF_DAY, hour)
            candidate.set(Calendar.MINUTE, minute)
            candidate.set(Calendar.SECOND, 0)
            candidate.set(Calendar.MILLISECOND, 0)
            if (candidate.timeInMillis <= base.timeInMillis) continue
            if (days.isNotEmpty() && isoDay(candidate) !in days) continue
            return candidate.timeInMillis
        }
        // No deberia llegar aqui nunca: dos semanas cubren cualquier combinacion de dias.
        val fallback = base.clone() as Calendar
        fallback.add(Calendar.DAY_OF_MONTH, 1)
        fallback.set(Calendar.HOUR_OF_DAY, hour)
        fallback.set(Calendar.MINUTE, minute)
        fallback.set(Calendar.SECOND, 0)
        fallback.set(Calendar.MILLISECOND, 0)
        return fallback.timeInMillis
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hora", hour)
        put("minuto", minute)
        put("activa", enabled)
        val array = JSONArray()
        days.sorted().forEach { array.put(it) }
        put("dias", array)
    }

    companion object {

        /** Dia de la semana en numero ISO: 1 lunes ... 7 domingo. */
        fun isoDay(calendar: Calendar): Int = ((calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1

        fun fromJson(json: JSONObject): Alarm {
            val dias = mutableSetOf<Int>()
            val array = json.optJSONArray("dias")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val dia = array.optInt(i, 0)
                    if (dia in 1..7) dias.add(dia)
                }
            }
            return Alarm(
                id = json.optInt("id", 0),
                hour = json.optInt("hora", 7).coerceIn(0, 23),
                minute = json.optInt("minuto", 0).coerceIn(0, 59),
                days = dias,
                enabled = json.optBoolean("activa", true)
            )
        }
    }
}
