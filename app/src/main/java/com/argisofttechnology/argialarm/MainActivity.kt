package com.argisofttechnology.argialarm

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import java.util.Calendar

/**
 * La pantalla de inicio: la lista de alarmas y las tres cosas que se usan a diario.
 *
 * Cada alarma es un boton de verdad, con su hora, sus dias y si esta activada en la propia
 * etiqueta, para que el lector de pantalla lo lea entero de un tiron y no haya que adivinar nada.
 */
class MainActivity : BaseActivity() {

    private lateinit var contenido: LinearLayout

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
        announce(resumen())
    }

    private fun refrescar() {
        contenido.removeAllViews()
        contenido.addView(makeHeading(getString(R.string.app_name), palette))
        contenido.addView(makeBody(resumen(), palette))

        val alarmas = AlarmStore.all(this)
        if (alarmas.isEmpty()) {
            contenido.addView(makeBody(getString(R.string.main_empty), palette))
        }
        alarmas.forEach { alarma ->
            val etiqueta = getString(
                R.string.alarm_row,
                ClockText.display(this, alarma.hour, alarma.minute),
                ClockText.days(this, alarma.days),
                getString(if (alarma.enabled) R.string.state_on else R.string.state_off)
            )
            contenido.addView(
                makeRowButton(etiqueta, palette) { abrirEdicion(alarma.id) },
                fullWidth()
            )
        }

        contenido.addView(makeSectionTitle(getString(R.string.section_create), palette))
        contenido.addView(
            makeButton(getString(R.string.new_alarm), palette) { abrirEdicion(0) },
            fullWidth()
        )
        contenido.addView(
            makeButton(textoTemporizador(), palette) {
                startActivity(Intent(this, TimerActivity::class.java))
            },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.stopwatch_title), palette) {
                startActivity(Intent(this, StopwatchActivity::class.java))
            },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.settings_title), palette) {
                startActivity(Intent(this, SettingsActivity::class.java))
            },
            fullWidth()
        )

        if (Permisos.faltan(this) > 0) {
            contenido.addView(
                makeButton(getString(R.string.permissions_button), palette) {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                fullWidth()
            )
        }

        contenido.post {
            if (currentFocus == null) {
                (0 until contenido.childCount)
                    .map { contenido.getChildAt(it) }
                    .firstOrNull { it is Button }
                    ?.requestFocus()
            }
        }
    }

    private fun abrirEdicion(id: Int) {
        startActivity(Intent(this, EditAlarmActivity::class.java).putExtra(EditAlarmActivity.EXTRA_ID, id))
    }

    private fun textoTemporizador(): String {
        val at = Prefs.timerAt
        val restante = Prefs.timerRestante
        return when {
            at > 0L -> getString(
                R.string.timer_running_button,
                Tiempo.cuenta(at - System.currentTimeMillis())
            )
            restante > 0L -> getString(R.string.timer_paused_button, Tiempo.cuenta(restante))
            else -> getString(R.string.timer_title)
        }
    }

    /** "Hoy a las 7:30", "Mañana a las 7:30", "El lunes a las 7:30" o que no hay ninguna. */
    private fun resumen(): String {
        val ahora = Calendar.getInstance()
        val activas = AlarmStore.all(this).filter { it.enabled }
        if (activas.isEmpty()) return getString(R.string.next_none)
        val proxima = activas.minByOrNull { it.nextTrigger(ahora) } ?: return getString(R.string.next_none)
        val cuando = proxima.nextTrigger(ahora)
        val hora = ClockText.display(this, proxima.hour, proxima.minute)

        val hoy = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val objetivo = Calendar.getInstance().apply {
            timeInMillis = cuando
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dias = ((objetivo.timeInMillis - hoy.timeInMillis) / 86_400_000L).toInt()
        return when (dias) {
            0 -> getString(R.string.next_today, hora)
            1 -> getString(R.string.next_tomorrow, hora)
            else -> getString(
                R.string.next_day,
                nombresDia()[Alarm.isoDay(Calendar.getInstance().apply { timeInMillis = cuando }) - 1],
                hora
            )
        }
    }

    private fun nombresDia(): Array<String> = resources.getStringArray(R.array.days)
}
