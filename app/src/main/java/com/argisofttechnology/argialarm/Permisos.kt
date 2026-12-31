package com.argisofttechnology.argialarm

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

/**
 * Los permisos que hacen falta para que la alarma suene a su hora, con la app cerrada y el
 * telefono bloqueado, y que Android 12 en adelante ya no da solos. Cada uno se comprueba aqui y se
 * le pide al usuario en Ajustes, con una frase que dice para que es, no con el nombre tecnico.
 */
object Permisos {

    const val CODIGO_NOTIFICACIONES = 501

    /** Cuantos faltan. Con cero, la pantalla de permisos no aparece. */
    fun faltan(context: Context): Int = listOf(
        alarmasExactas(context),
        notificaciones(context),
        pantallaCompleta(context),
        bateria(context)
    ).count { it }

    fun alarmasExactas(context: Context): Boolean = !AlarmScheduler.canScheduleExact(context)

    fun notificaciones(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    fun pantallaCompleta(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 34 && run {
            val gestor = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            gestor != null && !gestor.canUseFullScreenIntent()
        }

    fun bateria(context: Context): Boolean = run {
        val energia = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        energia != null && !energia.isIgnoringBatteryOptimizations(context.packageName)
    }
}
