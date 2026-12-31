package com.argisofttechnology.argialarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * La pantalla que aparece cuando suena la alarma, encima del bloqueo y con la pantalla encendida.
 *
 * Dos botones grandes, y nada mas: apagar y posponer. Todo se lee con el lector de pantalla y se
 * puede pulsar con el dedo, con el teclado y con el raton, porque son botones de verdad.
 */
class RingActivity : BaseActivity() {

    companion object {
        fun intent(context: Context, tipo: String, id: Int, hora: Int, minuto: Int): Intent =
            Intent(context, RingActivity::class.java).apply {
                putExtra(RingService.EXTRA_TIPO, tipo)
                putExtra(RingService.EXTRA_ID, id)
                putExtra(RingService.EXTRA_HORA, hora)
                putExtra(RingService.EXTRA_MINUTO, minuto)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
    }

    private var tipo: String = RingService.TIPO_ALARMA
    private var id: Int = 0
    private var hora: Int = 0
    private var minuto: Int = 0

    private val vigilante = object : Runnable {
        override fun run() {
            if (!RingService.sonando) {
                finish()
                return
            }
            handler.postDelayed(this, 1_000L)
        }
    }
    private val handler = Handler(Looper.getMainLooper())

    /** Una sola voz para toda la pantalla: se crea al primer «decir otra vez» y se apaga al salir. */
    private var anunciante: Announcer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tipo = intent.getStringExtra(RingService.EXTRA_TIPO) ?: RingService.TIPO_ALARMA
        id = intent.getIntExtra(RingService.EXTRA_ID, 0)
        hora = intent.getIntExtra(RingService.EXTRA_HORA, 0)
        minuto = intent.getIntExtra(RingService.EXTRA_MINUTO, 0)

        mostrarSobreElBloqueo()
        construir()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(vigilante)
        handler.postDelayed(vigilante, 1_000L)
        announce(if (tipo == RingService.TIPO_TEMPORIZADOR) {
            getString(R.string.speak_timer_done)
        } else {
            ClockText.speak(this, hora, minuto)
        })
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(vigilante)
    }

    private fun mostrarSobreElBloqueo() {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        val guardia = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= 26) {
            runCatching { guardia?.requestDismissKeyguard(this, null) }
        }
    }

    private fun construir() {
        val scroll = ScrollView(this)
        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(20f), dp(20f), dp(24f))
        }
        scroll.addView(contenido, fullWidth())
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        contenido.addView(
            makeHeading(
                if (tipo == RingService.TIPO_TEMPORIZADOR) getString(R.string.ring_title_timer)
                else getString(R.string.ring_title_alarm),
                palette
            )
        )

        if (tipo == RingService.TIPO_TEMPORIZADOR) {
            contenido.addView(makeClockText(getString(R.string.ring_timer_done), palette))
        } else {
            contenido.addView(makeClockText(ClockText.display(this, hora, minuto), palette))
            contenido.addView(makeBody(ClockText.days(this, diasDeLaAlarma()), palette))
        }

        contenido.addView(
            makeButton(getString(R.string.ring_stop), palette) {
                announce(getString(R.string.ring_stopped))
                RingActions.parar(this)
                finish()
            },
            fullWidth()
        )

        if (tipo == RingService.TIPO_ALARMA) {
            contenido.addView(
                makeButton(
                    getString(R.string.ring_snooze, RingService.MINUTOS_POSPONER),
                    palette
                ) {
                    announce(getString(R.string.ring_snoozed, RingService.MINUTOS_POSPONER))
                    RingActions.posponer(this, id)
                    finish()
                },
                fullWidth()
            )
        }

        contenido.addView(
            makeButton(getString(R.string.ring_say_again), palette) { decirOtraVez() },
            fullWidth()
        )
    }

    private fun decirOtraVez() {
        val voz = anunciante ?: Announcer(this).also {
            it.start()
            anunciante = it
        }
        voz.speak(
            if (tipo == RingService.TIPO_TEMPORIZADOR) getString(R.string.speak_timer_done)
            else ClockText.speak(this, hora, minuto)
        )
    }

    override fun onDestroy() {
        anunciante?.shutdown()
        anunciante = null
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun diasDeLaAlarma(): Set<Int> =
        AlarmStore.get(this, id)?.days ?: emptySet()

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()
}
