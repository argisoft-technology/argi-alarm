package com.argisofttechnology.argialarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Los dos botones que acompanan a la alarma cuando la pantalla no se abre: apagar y posponer.
 * Se atienden en un receptor y no en el servicio para que funcionen igual con la app cerrada y el
 * telefono bloqueado.
 */
class RingActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACCION_PARAR = "com.argisofttechnology.argialarm.PARAR"
        const val ACCION_POSPONER = "com.argisofttechnology.argialarm.POSPONER"

        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        fun pendiente(context: Context, accion: String, id: Int, codigo: Int): PendingIntent {
            val intent = Intent(context, RingActionReceiver::class.java).apply {
                this.action = accion
                data = Uri.parse("argi://$accion/$id")
                putExtra(AlarmScheduler.EXTRA_ID, id)
            }
            return PendingIntent.getBroadcast(context, codigo, intent, FLAGS)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACCION_PARAR -> RingActions.parar(context)
            ACCION_POSPONER -> {
                val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, 0)
                RingActions.posponer(context, id)
            }
        }
    }
}

/** Apagar y posponer, desde donde sea: la pantalla de la alarma o los botones del aviso. */
object RingActions {

    fun parar(context: Context) {
        context.stopService(Intent(context, RingService::class.java))
    }

    fun posponer(context: Context, alarmId: Int) {
        val alarma = AlarmStore.get(context, alarmId)
        if (alarma != null) {
            AlarmScheduler.scheduleSnooze(context, alarma, RingService.MINUTOS_POSPONER)
        }
        context.stopService(Intent(context, RingService::class.java))
    }
}
