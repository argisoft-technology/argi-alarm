package com.argisofttechnology.argialarm

import android.content.Intent
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Prueba de humo: cada pantalla se crea sin fallar. No sustituye a probarlo en un telefono, pero
 * atrapa un cierre al abrir, que es el fallo mas caro en una app que tiene que sonar de madrugada.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SmokeTest {

    @Before
    fun preparar() {
        Prefs.init(RuntimeEnvironment.getApplication())
        Prefs.textStep = 0
        Prefs.contrast = 0
        Prefs.timerAt = 0L
        Prefs.timerRestante = 0L
    }

    @Test
    fun elInicioSeAbre() {
        assertNotNull(Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }

    @Test
    fun elInicioSeAbreConAlarmasGuardadas() {
        val app = RuntimeEnvironment.getApplication()
        AlarmStore.save(app, Alarm(1, 7, 30, setOf(1, 2, 3, 4, 5), true))
        AlarmStore.save(app, Alarm(2, 9, 0, emptySet(), false))
        assertNotNull(Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }

    @Test
    fun laPantallaDeUnaAlarmaNuevaSeAbre() {
        assertNotNull(Robolectric.buildActivity(EditAlarmActivity::class.java).setup().get())
    }

    @Test
    fun laPantallaDeUnaAlarmaGuardadaSeAbre() {
        val app = RuntimeEnvironment.getApplication()
        AlarmStore.save(app, Alarm(3, 6, 15, setOf(6, 7), true))
        val intent = Intent(app, EditAlarmActivity::class.java)
            .putExtra(EditAlarmActivity.EXTRA_ID, 3)
        assertNotNull(
            Robolectric.buildActivity(EditAlarmActivity::class.java, intent).setup().get()
        )
    }

    @Test
    fun elTemporizadorSeAbre() {
        assertNotNull(Robolectric.buildActivity(TimerActivity::class.java).setup().get())
    }

    @Test
    fun elTemporizadorSeAbreConLaCuentaEnMarcha() {
        Prefs.timerAt = System.currentTimeMillis() + 60_000L
        assertNotNull(Robolectric.buildActivity(TimerActivity::class.java).setup().get())
        Prefs.timerAt = 0L
    }

    @Test
    fun elCronometroSeAbre() {
        assertNotNull(Robolectric.buildActivity(StopwatchActivity::class.java).setup().get())
    }

    @Test
    fun losAjustesSeAbren() {
        assertNotNull(Robolectric.buildActivity(SettingsActivity::class.java).setup().get())
    }

    @Test
    fun laPantallaDeLaAlarmaSeAbre() {
        val app = RuntimeEnvironment.getApplication()
        val intent = RingActivity.intent(app, RingService.TIPO_ALARMA, 1, 7, 30)
        assertNotNull(Robolectric.buildActivity(RingActivity::class.java, intent).setup().get())
    }

    @Test
    fun laPantallaDelTemporizadorSeAbre() {
        val app = RuntimeEnvironment.getApplication()
        val intent = RingActivity.intent(app, RingService.TIPO_TEMPORIZADOR, 0, 0, 0)
        assertNotNull(Robolectric.buildActivity(RingActivity::class.java, intent).setup().get())
    }
}
