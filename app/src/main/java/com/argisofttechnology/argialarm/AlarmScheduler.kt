package com.argisofttechnology.argialarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.util.Calendar

/**
 * Programa y desprograma las alarmas en el sistema.
 *
 * Se usa setAlarmClock(), no setExact(): es la unica forma que el sistema trata como "esto es una
 * alarma de una persona". No la retrasa en modo reposo (Doze), sale aunque el telefono lleve horas
 * dormido, deja el icono de alarma en la barra de estado y permite arrancar el servicio que suena
 * aunque la app este cerrada. setExact() si se retrasa en reposo.
 *
 * Si el telefono no ha dado el permiso de alarmas exactas (Android 12 y 12L, donde el usuario
 * puede quitarlo), se usa setAndAllowWhileIdle(): suena, pero el sistema puede retrasarla. En ese
 * caso la app avisa en Ajustes y ofrece el boton para darlo.
 */
object AlarmScheduler {

    const val ACCION_ALARMA = "com.argisofttechnology.argialarm.ALARMA"
    const val ACCION_TEMPORIZADOR = "com.argisofttechnology.argialarm.TEMPORIZADOR"

    const val EXTRA_ID = "id"
    const val EXTRA_HORA = "hora"
    const val EXTRA_MINUTO = "minuto"
    const val EXTRA_POSPUESTA = "pospuesta"

    private const val RC_TEMPORIZADOR = 900001
    private const val RC_POSPUESTA = 800000

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun gestor(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Android 12 y 12L: el acceso especial «Alarmas y recordatorios» se puede quitar. */
    fun canScheduleExact(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 31) gestor(context).canScheduleExactAlarms() else true

    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val trigger = alarm.nextTrigger(Calendar.getInstance())
        val pending = pendienteAlarma(context, alarm.id, alarm.hour, alarm.minute, false)
        programar(context, trigger, pending)
    }

    fun cancel(context: Context, alarmId: Int) {
        gestor(context).cancel(pendienteAlarma(context, alarmId, 0, 0, false))
        gestor(context).cancel(pendienteAlarma(context, alarmId, 0, 0, true))
    }

    /** Pospone una alarma que esta sonando. */
    fun scheduleSnooze(context: Context, alarm: Alarm, minutos: Int) {
        val trigger = System.currentTimeMillis() + minutos * 60_000L
        val pending = pendienteAlarma(context, alarm.id, alarm.hour, alarm.minute, true)
        programar(context, trigger, pending)
    }

    fun scheduleTimer(context: Context, durationMs: Long) {
        val at = System.currentTimeMillis() + durationMs
        Prefs.timerAt = at
        scheduleTimerAt(context, at)
    }

    fun scheduleTimerAt(context: Context, at: Long) {
        programar(context, at, pendienteTemporizador(context))
    }

    fun cancelTimer(context: Context) {
        Prefs.timerAt = 0L
        gestor(context).cancel(pendienteTemporizador(context))
    }

    /**
     * Vuelve a programarlo todo: al reiniciar el telefono, al cambiar la hora o la zona horaria, al
     * actualizar la app y al dar el permiso de alarmas exactas. Android borra las alarmas exactas
     * cuando el telefono se apaga, asi que sin esto la alarma de las 7 no suena a la mañana
     * siguiente.
     */
    fun rescheduleAll(context: Context) {
        AlarmStore.all(context).forEach { alarm ->
            if (alarm.enabled) schedule(context, alarm) else cancel(context, alarm.id)
        }
        val at = Prefs.timerAt
        if (at > 0L) {
            // Si el temporizador vencio mientras el telefono estaba apagado, suena ahora.
            scheduleTimerAt(context, if (at <= System.currentTimeMillis()) System.currentTimeMillis() + 2_000L else at)
        }
    }

    private fun programar(context: Context, trigger: Long, pending: PendingIntent) {
        val gestor = gestor(context)
        val abrir = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), FLAGS
        )
        if (canScheduleExact(context)) {
            gestor.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, abrir), pending)
        } else {
            gestor.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun pendienteAlarma(
        context: Context,
        id: Int,
        hora: Int,
        minuto: Int,
        pospuesta: Boolean
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACCION_ALARMA
            data = Uri.parse("argi://alarma/$id/" + if (pospuesta) "pospuesta" else "normal")
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_HORA, hora)
            putExtra(EXTRA_MINUTO, minuto)
            putExtra(EXTRA_POSPUESTA, pospuesta)
        }
        val codigo = if (pospuesta) RC_POSPUESTA + id else id
        return PendingIntent.getBroadcast(context, codigo, intent, FLAGS)
    }

    private fun pendienteTemporizador(context: Context): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACCION_TEMPORIZADOR
            data = Uri.parse("argi://temporizador")
        }
        return PendingIntent.getBroadcast(context, RC_TEMPORIZADOR, intent, FLAGS)
    }
}
