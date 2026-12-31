package com.argisofttechnology.argialarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Lo que pasa cuando llega la hora.
 *
 * Se hace en dos pasos y en este orden a proposito: primero se vuelve a programar la alarma (para
 * que la de mañana no dependa de que el servicio de sonido arranque bien) y despues se arranca el
 * servicio que suena. Si el telefono mata el proceso entre una cosa y otra, la alarma de mañana ya
 * esta puesta.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmScheduler.ACCION_ALARMA -> {
                val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
                val hora = intent.getIntExtra(AlarmScheduler.EXTRA_HORA, 7)
                val minuto = intent.getIntExtra(AlarmScheduler.EXTRA_MINUTO, 0)
                val pospuesta = intent.getBooleanExtra(AlarmScheduler.EXTRA_POSPUESTA, false)

                val alarma = AlarmStore.get(context, id) ?: return

                if (!pospuesta) {
                    if (alarma.days.isEmpty()) {
                        // Alarma de una sola vez: se apaga sola y no vuelve a sonar mañana.
                        AlarmStore.save(context, alarma.copy(enabled = false))
                    } else {
                        AlarmScheduler.schedule(context, alarma)
                    }
                }
                RingService.start(context, RingService.TIPO_ALARMA, id, hora, minuto)
            }

            AlarmScheduler.ACCION_TEMPORIZADOR -> {
                Prefs.timerAt = 0L
                Prefs.timerRestante = 0L
                RingService.start(context, RingService.TIPO_TEMPORIZADOR, 0, 0, 0)
            }
        }
    }
}
