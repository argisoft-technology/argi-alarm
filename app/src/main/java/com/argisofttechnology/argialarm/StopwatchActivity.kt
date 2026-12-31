package com.argisofttechnology.argialarm

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Cronometro. Cuenta el tiempo real transcurrido con el reloj del sistema, asi que no se desvia si
 * cambia la hora, y guarda lo acumulado para que no se pierda si Android cierra la app.
 */
class StopwatchActivity : BaseActivity() {

    private lateinit var contenido: LinearLayout
    private lateinit var cronoTexto: TextView

    private val handler = Handler(Looper.getMainLooper())

    /** Una sola voz: se crea al primer «decir el tiempo» y se apaga al salir. */
    private var anunciante: Announcer? = null
    private val tic = object : Runnable {
        override fun run() {
            if (actualizar()) handler.postDelayed(this, 200L)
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
        if (Prefs.cronoArranque > 0L) handler.post(tic)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tic)
    }

    private fun transcurrido(): Long {
        val acumulado = Prefs.cronoAcumulado
        val arranque = Prefs.cronoArranque
        return if (arranque > 0L) {
            acumulado + (SystemClock.elapsedRealtime() - arranque)
        } else {
            acumulado
        }
    }

    private fun refrescar() {
        contenido.removeAllViews()
        contenido.addView(makeHeading(getString(R.string.stopwatch_title), palette))
        cronoTexto = makeClockText(Tiempo.crono(transcurrido()), palette)
        contenido.addView(cronoTexto)

        val corriendo = Prefs.cronoArranque > 0L
        if (corriendo) {
            contenido.addView(
                makeButton(getString(R.string.stopwatch_pause), palette) { pausar() },
                fullWidth()
            )
        } else {
            contenido.addView(
                makeButton(getString(R.string.stopwatch_start), palette) { iniciar() },
                fullWidth()
            )
        }
        contenido.addView(
            makeButton(getString(R.string.stopwatch_reset), palette) { reiniciar() },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.stopwatch_say), palette) { decir() },
            fullWidth()
        )
    }

    private fun iniciar() {
        Prefs.cronoArranque = SystemClock.elapsedRealtime()
        announce(getString(R.string.stopwatch_started))
        refrescar()
        handler.removeCallbacks(tic)
        handler.post(tic)
    }

    private fun pausar() {
        val total = transcurrido()
        Prefs.cronoAcumulado = total
        Prefs.cronoArranque = 0L
        handler.removeCallbacks(tic)
        announce(Tiempo.cronoEnPalabras(total))
        refrescar()
    }

    private fun reiniciar() {
        Prefs.cronoAcumulado = 0L
        Prefs.cronoArranque = 0L
        handler.removeCallbacks(tic)
        announce(getString(R.string.stopwatch_reset_done))
        refrescar()
    }

    private fun decir() {
        val voz = anunciante ?: Announcer(this).also {
            it.start()
            anunciante = it
        }
        voz.speak(Tiempo.cronoEnPalabras(transcurrido()))
    }

    override fun onDestroy() {
        anunciante?.shutdown()
        anunciante = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /** Devuelve true mientras el cronometro siga en marcha. */
    private fun actualizar(): Boolean {
        if (::cronoTexto.isInitialized) {
            cronoTexto.text = Tiempo.crono(transcurrido())
        }
        if (Prefs.cronoArranque <= 0L) {
            handler.removeCallbacks(tic)
            return false
        }
        return true
    }
}
