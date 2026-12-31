package com.argisofttechnology.argialarm

import android.app.AlertDialog
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

/**
 * Crear y editar una alarma.
 *
 * La hora se cambia con botones, no con ruedas ni con un reloj de agujas: una rueda se maneja mal
 * sin ver, y el reloj de agujas no se puede usar sin arrastrar el dedo por la pantalla. Cada
 * cambio se dice en voz alta y el texto grande de arriba se actualiza, asi que siempre se sabe que
 * hora quedo sin salir de la pantalla.
 */
class EditAlarmActivity : BaseActivity() {

    companion object {
        const val EXTRA_ID = "id"
    }

    private var id = 0
    private var hour = 7
    private var minute = 0
    private val days = mutableSetOf<Int>()
    private var enabled = true

    private lateinit var relojTexto: TextView
    private lateinit var activaCasilla: CheckBox
    private val casillas = mutableMapOf<Int, CheckBox>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent.getIntExtra(EXTRA_ID, 0)
        val guardada = if (id != 0) AlarmStore.get(this, id) else null
        if (guardada != null) {
            hour = guardada.hour
            minute = guardada.minute
            days.addAll(guardada.days)
            enabled = guardada.enabled
        } else {
            val ahora = Calendar.getInstance()
            hour = (ahora.get(Calendar.HOUR_OF_DAY) + 1) % 24
            minute = 0
            id = 0
        }
        construir()
    }

    private fun construir() {
        val scroll = ScrollView(this)
        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(16f), dp(20f), dp(24f))
        }
        scroll.addView(contenido, fullWidth())
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        contenido.addView(
            makeHeading(
                if (id == 0) getString(R.string.new_alarm) else getString(R.string.edit_alarm),
                palette
            )
        )

        relojTexto = makeClockText(textoReloj(), palette)
        contenido.addView(relojTexto)

        contenido.addView(makeSectionTitle(getString(R.string.section_hour), palette))
        contenido.addView(
            makeButton(getString(R.string.hour_more), palette) { cambiarHora(1) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.hour_less), palette) { cambiarHora(-1) },
            fullWidth()
        )

        contenido.addView(makeSectionTitle(getString(R.string.section_minutes), palette))
        contenido.addView(
            makeButton(getString(R.string.minutes_more), palette) { cambiarMinuto(5) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.minutes_less), palette) { cambiarMinuto(-5) },
            fullWidth()
        )

        contenido.addView(makeSectionTitle(getString(R.string.section_days), palette))
        contenido.addView(makeBody(getString(R.string.days_note), palette))

        val nombres = resources.getStringArray(R.array.days)
        for (dia in 1..7) {
            val casilla = makeCheckBox(nombres[dia - 1], palette)
            casilla.isChecked = dia in days
            casilla.setOnCheckedChangeListener { _, marcada ->
                if (marcada) days.add(dia) else days.remove(dia)
                actualizarReloj()
            }
            casillas[dia] = casilla
            contenido.addView(casilla, fullWidth())
        }

        contenido.addView(
            makeButton(getString(R.string.days_all_button), palette) {
                days.clear()
                days.addAll(1..7)
                sincronizarCasillas()
                actualizarReloj()
            },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.days_none_button), palette) {
                days.clear()
                sincronizarCasillas()
                actualizarReloj()
            },
            fullWidth()
        )

        contenido.addView(makeSectionTitle(getString(R.string.section_state), palette))
        activaCasilla = makeCheckBox(getString(R.string.alarm_enabled), palette)
        activaCasilla.isChecked = enabled
        activaCasilla.setOnCheckedChangeListener { _, marcada ->
            enabled = marcada
            announce(getString(if (marcada) R.string.state_on else R.string.state_off))
        }
        contenido.addView(activaCasilla, fullWidth())

        contenido.addView(makeSectionTitle(getString(R.string.section_save), palette))
        contenido.addView(
            makeButton(getString(R.string.save), palette) { guardar() },
            fullWidth()
        )
        if (id != 0) {
            contenido.addView(
                makeButton(getString(R.string.delete), palette) { confirmarBorrado() },
                fullWidth()
            )
        }
        contenido.addView(
            makeButton(getString(R.string.cancel), palette) { finish() },
            fullWidth()
        )
    }

    private fun textoReloj(): String =
        getString(
            R.string.alarm_row,
            ClockText.display(this, hour, minute),
            ClockText.days(this, days),
            getString(if (enabled) R.string.state_on else R.string.state_off)
        )

    private fun actualizarReloj() {
        val texto = textoReloj()
        relojTexto.text = texto
        announce(texto)
    }

    private fun sincronizarCasillas() {
        casillas.forEach { (dia, casilla) ->
            val marcada = dia in days
            if (casilla.isChecked != marcada) casilla.isChecked = marcada
        }
    }

    private fun cambiarHora(delta: Int) {
        hour = ((hour + delta) % 24 + 24) % 24
        actualizarReloj()
    }

    private fun cambiarMinuto(delta: Int) {
        minute = ((minute + delta) % 60 + 60) % 60
        actualizarReloj()
    }

    private fun guardar() {
        val nueva = Alarm(
            id = if (id == 0) AlarmStore.nextId(this) else id,
            hour = hour,
            minute = minute,
            days = days.toSet(),
            enabled = enabled
        )
        AlarmStore.save(this, nueva)
        if (nueva.enabled) {
            AlarmScheduler.schedule(this, nueva)
        } else {
            AlarmScheduler.cancel(this, nueva.id)
        }
        announce(getString(R.string.saved))
        if (nueva.enabled && !AlarmScheduler.canScheduleExact(this)) {
            announce(getString(R.string.warn_no_exact))
        }
        finish()
    }

    private fun confirmarBorrado() {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_confirm))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                AlarmStore.delete(this, id)
                AlarmScheduler.cancel(this, id)
                announce(getString(R.string.deleted))
                finish()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }
}
