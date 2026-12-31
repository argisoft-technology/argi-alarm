package com.argisofttechnology.argialarm

import android.app.Application
import com.argisofttechnology.argisecurity.guard.ArgiSuiteGuard

/**
 * Arranque de la app. Dos cosas y ninguna mas:
 *
 * - Prefs, porque cada pantalla necesita el tamano de letra antes de dibujar.
 * - El guardian de la suite, una sola vez. A partir de aqui mira solo: al abrir cada pantalla y
 *   cuando se cumple el plazo de la prueba. Si Argi Launcher no esta o la prueba vencio, aparece su
 *   pantalla de bloqueo. Mientras haya una alarma sonando, el guardian espera (RESPETAR_ALARMA).
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        ArgiSuiteGuard.attach(this)
    }
}
