package com.argisofttechnology.argialarm

import android.content.Context
import android.content.SharedPreferences

/**
 * Preferencias de Argi Alarm: tamano de letra, contraste y el estado del temporizador y del
 * cronometro. Se guardan en un solo archivo y se leen de forma sincrona, porque cada pantalla
 * necesita el tamano de letra antes de dibujar, y el temporizador tiene que sobrevivir a que
 * Android cierre la app.
 */
object Prefs {
    private const val FILE = "argialarm_prefs"

    private lateinit var sp: SharedPreferences
    private var owner: Context? = null

    fun init(context: Context) {
        val app = context.applicationContext
        if (!::sp.isInitialized || owner !== app) {
            sp = app.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            owner = app
        }
    }

    /** 0 normal, 1 grande, 2 muy grande. */
    var textStep: Int
        get() = sp.getInt("text_step", 0).coerceIn(0, 2)
        set(value) = sp.edit().putInt("text_step", value.coerceIn(0, 2)).apply()

    /** 0 claro, 1 oscuro, 2 alto contraste. */
    var contrast: Int
        get() = sp.getInt("contrast", 0).coerceIn(0, 2)
        set(value) = sp.edit().putInt("contrast", value.coerceIn(0, 2)).apply()

    fun textScale(): Float = when (textStep) {
        1 -> 1.35f
        2 -> 1.70f
        else -> 1.0f
    }

    /**
     * Instante en que debe sonar el temporizador, en hora del reloj del telefono. 0 = no hay
     * temporizador corriendo. Se guarda aqui y no solo en memoria porque el temporizador tiene
     * que sonar aunque Android haya cerrado la app.
     */
    var timerAt: Long
        get() = sp.getLong("timer_at", 0L)
        set(value) = sp.edit().putLong("timer_at", value).apply()

    /** Lo que quedaba del temporizador cuando se pauso. 0 = no esta en pausa. */
    var timerRestante: Long
        get() = sp.getLong("timer_restante", 0L)
        set(value) = sp.edit().putLong("timer_restante", value).apply()

    /** Cronometro: tiempo acumulado antes del ultimo arranque, y hora en que arranco. */
    var cronoAcumulado: Long
        get() = sp.getLong("crono_acumulado", 0L)
        set(value) = sp.edit().putLong("crono_acumulado", value).apply()

    var cronoArranque: Long
        get() = sp.getLong("crono_arranque", 0L)
        set(value) = sp.edit().putLong("crono_arranque", value).apply()
}
