package com.argisofttechnology.argialarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import com.argisofttechnology.argisecurity.guard.ArgiSuiteGuard

/**
 * Lo que suena. Es un servicio en primer plano porque tiene que seguir sonando con la app cerrada
 * y el telefono bloqueado, y porque el sistema no mata un servicio en primer plano por estar en
 * segundo plano.
 *
 * Lleva tres cosas a la vez: sonido de alarma, vibracion y la hora dicha en voz alta. Y avisa al
 * guardian de la suite de que hay una alarma en marcha, para que el bloqueo por licencia espere y
 * no corte la alarma a mitad.
 */
class RingService : Service() {

    companion object {
        const val TIPO_ALARMA = "alarma"
        const val TIPO_TEMPORIZADOR = "temporizador"

        const val EXTRA_TIPO = "tipo"
        const val EXTRA_ID = "id"
        const val EXTRA_HORA = "hora"
        const val EXTRA_MINUTO = "minuto"

        const val MINUTOS_POSPONER = 5

        private const val CANAL = "alarmas"
        private const val NOTIF_ID = 1001
        private const val MS_MAXIMO = 5L * 60L * 1000L
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /** Para que la pantalla de la alarma sepa si sigue sonando o ya se apago. */
        @Volatile
        var sonando: Boolean = false
            private set

        fun start(context: Context, tipo: String, id: Int, hora: Int, minuto: Int) {
            val intent = Intent(context, RingService::class.java).apply {
                putExtra(EXTRA_TIPO, tipo)
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_HORA, hora)
                putExtra(EXTRA_MINUTO, minuto)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
                else context.startService(intent)
            }
        }
    }

    private var reproductor: MediaPlayer? = null
    private var bloqueo: PowerManager.WakeLock? = null
    private var anunciante: Announcer? = null
    private val handler = Handler(Looper.getMainLooper())

    private var tipo: String = TIPO_ALARMA
    private var id: Int = 0
    private var hora: Int = 0
    private var minuto: Int = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        crearCanal()
        // La alarma manda: mientras suene, el guardian no bloquea.
        ArgiSuiteGuard.alarmaEnMarcha(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        tipo = intent.getStringExtra(EXTRA_TIPO) ?: TIPO_ALARMA
        id = intent.getIntExtra(EXTRA_ID, 0)
        hora = intent.getIntExtra(EXTRA_HORA, 0)
        minuto = intent.getIntExtra(EXTRA_MINUTO, 0)

        // Si ya habia una alarma sonando (dos alarmas a la misma hora), se corta el sonido
        // anterior antes de empezar el nuevo, para no dejar dos reproductores a la vez.
        runCatching { reproductor?.release() }
        reproductor = null

        startForeground(NOTIF_ID, notificacion())
        sonando = true
        mantenerDespierto()
        pedirFoco()
        sonar()
        vibrar()
        anunciar()

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stopSelf() }, MS_MAXIMO)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        sonando = false
        handler.removeCallbacksAndMessages(null)
        runCatching { reproductor?.stop() }
        runCatching { reproductor?.release() }
        reproductor = null
        runCatching {
            val vibrador = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrador?.cancel()
        }
        runCatching { anunciante?.shutdown() }
        anunciante = null
        liberarFoco()
        runCatching {
            if (bloqueo?.isHeld == true) bloqueo?.release()
        }
        bloqueo = null
        ArgiSuiteGuard.alarmaEnMarcha(false)
        super.onDestroy()
    }

    private fun titulo(): String =
        if (tipo == TIPO_TEMPORIZADOR) getString(R.string.ring_title_timer)
        else getString(R.string.ring_title_alarm)

    private fun texto(): String =
        if (tipo == TIPO_TEMPORIZADOR) getString(R.string.ring_timer_done)
        else getString(R.string.ring_text, ClockText.display(this, hora, minuto))

    private fun crearCanal() {
        if (Build.VERSION.SDK_INT < 26) return
        val gestor = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (gestor.getNotificationChannel(CANAL) != null) return
        val canal = NotificationChannel(
            CANAL,
            getString(R.string.channel_alarmas),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_alarmas_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        gestor.createNotificationChannel(canal)
    }

    private fun notificacion(): Notification {
        val abrir = PendingIntent.getActivity(
            this, 0, RingActivity.intent(this, tipo, id, hora, minuto), FLAGS
        )
        val parar = RingActionReceiver.pendiente(this, RingActionReceiver.ACCION_PARAR, id, 11)
        val constructor = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CANAL)
        } else {
            Notification.Builder(this)
        }
        constructor
            .setSmallIcon(R.drawable.ic_alarma)
            .setContentTitle(titulo())
            .setContentText(texto())
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setDefaults(0)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(abrir)
            .setFullScreenIntent(abrir, true)
            .setSound(null)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_alarma),
                    getString(R.string.ring_stop),
                    parar
                ).build()
            )
        if (tipo == TIPO_ALARMA) {
            val posponer = RingActionReceiver.pendiente(this, RingActionReceiver.ACCION_POSPONER, id, 12)
            constructor.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_alarma),
                    getString(R.string.ring_snooze, MINUTOS_POSPONER),
                    posponer
                ).build()
            )
        }
        return constructor.build()
    }

    private fun mantenerDespierto() {
        val energia = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        bloqueo = runCatching {
            energia.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "argialarm:sonando").apply {
                acquire(MS_MAXIMO + 60_000L)
            }
        }.getOrNull()
    }

    private fun pedirFoco() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        @Suppress("DEPRECATION")
        runCatching { audio.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) }
    }

    private fun liberarFoco() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        @Suppress("DEPRECATION")
        runCatching { audio.abandonAudioFocus(null) }
    }

    /**
     * El tono de alarma del telefono, en bucle y por el canal de alarma, que es el que suena aunque
     * el telefono este en silencio. Si el telefono no tiene tono de alarma, se prueba con el de
     * llamada y con el de aviso, en ese orden.
     */
    private fun sonar() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        reproductor = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@RingService, uri)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()
    }

    private fun vibrar() {
        val vibrador = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        val patron = longArrayOf(0L, 800L, 800L)
        runCatching {
            if (Build.VERSION.SDK_INT >= 26) {
                vibrador.vibrate(VibrationEffect.createWaveform(patron, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrador.vibrate(patron, 0)
            }
        }
    }

    private fun anunciar() {
        val frase = if (tipo == TIPO_TEMPORIZADOR) {
            getString(R.string.speak_timer_done)
        } else {
            ClockText.speak(this, hora, minuto)
        }
        anunciante = Announcer(this).also {
            it.start()
            it.speak(frase)
        }
    }
}
