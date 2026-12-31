package com.argisofttechnology.argialarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Vuelve a programar las alarmas cuando algo las borra: reiniciar el telefono, cambiar la hora o
 * la zona horaria, actualizar la app, o dar el permiso de alarmas exactas. No arranca ningun
 * servicio: solo programa. (Desde Android 15, un receptor de arranque no puede arrancar el servicio
 * de sonido, y aqui no hace falta.)
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            // Se escribe la accion tal cual y no con la constante de AlarmManager, que solo
            // existe desde Android 12: asi este archivo no toca ninguna clase que falte en un
            // telefono antiguo.
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" ->
                AlarmScheduler.rescheduleAll(context)
        }
    }
}
