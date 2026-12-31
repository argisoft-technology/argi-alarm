package com.argisofttechnology.argialarm

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Temporizador. La cuenta la lleva el sistema, no la pantalla: se programa una alarma exacta al
 * momento de terminar y la pantalla solo ensena lo que queda. Asi sigue contando con la app
 * cerrada y con el telefono en el bolsillo, que es como se usa un temporizador de verdad.
 */
class TimerActivity : BaseActivity() {

    private lateinit var contenido: LinearLayout
    private lateinit var cuentaTexto: TextView
    private var minutos = 5
    private var segundos = 0

    private val handler = Handler(Looper.getMainLooper())
    private val tic = object : Runnable {
        override fun run() {
            if (actualizarCuenta()) handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(16f), dp(20f), dp(24f))
        }
        scroll.addView(contenido, fullWidth())
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
    }

    override fun onResume() {
        super.onResume()
        refrescar()
        handler.removeCallbacks(tic)
        if (Prefs.timerAt > 0L) handler.post(tic)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tic)
    }

    private fun refrescar() {
        contenido.removeAllViews()
        contenido.addView(makeHeading(getString(R.string.timer_title), palette))

        when {
            Prefs.timerAt > 0L -> {
                cuentaTexto = makeClockText(
                    Tiempo.cuenta(Prefs.timerAt - System.currentTimeMillis()),
                    palette
                )
                contenido.addView(cuentaTexto)
                contenido.addView(makeBody(getString(R.string.timer_running_note), palette))
                contenido.addView(
                    makeButton(getString(R.string.timer_pause), palette) { pausar() },
                    fullWidth()
                )
            }

            Prefs.timerRestante > 0L -> {
                cuentaTexto = makeClockText(Tiempo.cuenta(Prefs.timerRestante), palette)
                contenido.addView(cuentaTexto)
                contenido.addView(makeBody(getString(R.string.timer_paused_note), palette))
                contenido.addView(
                    makeButton(getString(R.string.timer_resume), palette) { reanudar() },
                    fullWidth()
                )
            }

            else -> {
                contenido.addView(makeBody(getString(R.string.timer_set_note), palette))
                cuentaTexto = makeClockText(cuentaElegida(), palette)
                contenido.addView(cuentaTexto)

                contenido.addView(makeSectionTitle(getString(R.string.timer_minutes), palette))
                contenido.addView(
                    makeButton(getString(R.string.minutes_more), palette) { cambiarMinutos(1) },
                    fullWidth()
                )
                contenido.addView(
                    makeButton(getString(R.string.minutes_less), palette) { cambiarMinutos(-1) },
                    fullWidth()
                )

                contenido.addView(makeSectionTitle(getString(R.string.timer_seconds), palette))
                contenido.addView(
                    makeButton(getString(R.string.seconds_more), palette) { cambiarSegundos(5) },
                    fullWidth()
                )
                contenido.addView(
                    makeButton(getString(R.string.seconds_less), palette) { cambiarSegundos(-5) },
                    fullWidth()
                )

                contenido.addView(
                    makeButton(getString(R.string.timer_start), palette) { iniciar() },
                    fullWidth()
                )
            }
        }

        if (Prefs.timerAt > 0L || Prefs.timerRestante > 0L) {
            contenido.addView(
                makeButton(getString(R.string.timer_cancel), palette) { cancelar() },
                fullWidth()
            )
        }
    }

    private fun cuentaElegida(): String = Tiempo.cuenta((minutos * 60L + segundos) * 1000L)

    private fun cambiarMinutos(delta: Int) {
        minutos = (minutos + delta).coerceIn(0, 180)
        cuentaTexto.text = cuentaElegida()
        announce(cuentaElegida())
    }

    private fun cambiarSegundos(delta: Int) {
        segundos = (segundos + delta).coerceIn(0, 55)
        cuentaTexto.text = cuentaElegida()
        announce(cuentaElegida())
    }

    private fun iniciar() {
        val total = (minutos * 60L + segundos) * 1000L
        if (total <= 0L) {
            announce(getString(R.string.timer_need_time))
            return
        }
        AlarmScheduler.scheduleTimer(this, total)
        announce(getString(R.string.timer_started, Tiempo.cuenta(total)))
        refrescar()
        handler.removeCallbacks(tic)
        handler.post(tic)
    }

    private fun pausar() {
        val restante = (Prefs.timerAt - System.currentTimeMillis()).coerceAtLeast(0L)
        AlarmScheduler.cancelTimer(this)
        Prefs.timerRestante = restante
        handler.removeCallbacks(tic)
        announce(getString(R.string.timer_paused_note))
        refrescar()
    }

    private fun reanudar() {
        val restante = Prefs.timerRestante
        Prefs.timerRestante = 0L
        if (restante <= 0L) {
            refrescar()
            return
        }
        AlarmScheduler.scheduleTimer(this, restante)
        announce(getString(R.string.timer_started, Tiempo.cuenta(restante)))
        refrescar()
        handler.removeCallbacks(tic)
        handler.post(tic)
    }

    private fun cancelar() {
        AlarmScheduler.cancelTimer(this)
        Prefs.timerRestante = 0L
        handler.removeCallbacks(tic)
        announce(getString(R.string.timer_cancelled))
        refrescar()
    }

    /** Devuelve true mientras haya cuenta que ensenar. */
    private fun actualizarCuenta(): Boolean {
        val at = Prefs.timerAt
        if (at <= 0L) {
            handler.removeCallbacks(tic)
            refrescar()
            return false
        }
        if (::cuentaTexto.isInitialized) {
            cuentaTexto.text = Tiempo.cuenta(at - System.currentTimeMillis())
        }
        return true
    }
}
