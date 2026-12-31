package com.argisofttechnology.argialarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Las alarmas guardadas. Se guardan como JSON en las preferencias, en orden de hora: asi la
 * lista se lee siempre igual y el lector de pantalla no baila entre visita y visita.
 */
object AlarmStore {
    private const val FILE = "argialarm_alarmas"
    private const val KEY = "alarmas"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun all(context: Context): List<Alarm> {
        val raw = prefs(context).getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        val list = mutableListOf<Alarm>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val json = array.optJSONObject(i) ?: continue
                list.add(Alarm.fromJson(json))
            }
        }
        return list.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
    }

    fun get(context: Context, id: Int): Alarm? = all(context).firstOrNull { it.id == id }

    fun save(context: Context, alarm: Alarm) {
        val list = all(context).filter { it.id != alarm.id }.toMutableList()
        list.add(alarm)
        write(context, list)
    }

    fun delete(context: Context, id: Int) {
        write(context, all(context).filter { it.id != id })
    }

    fun nextId(context: Context): Int = (all(context).maxOfOrNull { it.id } ?: 0) + 1

    private fun write(context: Context, list: List<Alarm>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }
}
