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
 * Las mismas pantallas en Android 6 (API 23), que es el suelo de la aplicacion, la misma que el
 * lanzador. Sirve para atrapar llamadas a metodos que no existen en esa version.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [23])
class SmokeTestApi23 {

    @Before
    fun preparar() {
        Prefs.init(RuntimeEnvironment.getApplication())
        Prefs.textStep = 0
        Prefs.contrast = 0
        Prefs.timerAt = 0L
        Prefs.timerRestante = 0L
    }

    @Test
    fun elInicioSeAbreEnAndroid6() {
        assertNotNull(Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }

    @Test
    fun laPantallaDeUnaAlarmaSeAbreEnAndroid6() {
        assertNotNull(Robolectric.buildActivity(EditAlarmActivity::class.java).setup().get())
    }

    @Test
    fun elTemporizadorSeAbreEnAndroid6() {
        assertNotNull(Robolectric.buildActivity(TimerActivity::class.java).setup().get())
    }

    @Test
    fun elCronometroSeAbreEnAndroid6() {
        assertNotNull(Robolectric.buildActivity(StopwatchActivity::class.java).setup().get())
    }

    @Test
    fun losAjustesSeAbrenEnAndroid6() {
        assertNotNull(Robolectric.buildActivity(SettingsActivity::class.java).setup().get())
    }

    @Test
    fun laPantallaDeLaAlarmaSeAbreEnAndroid6() {
        val app = RuntimeEnvironment.getApplication()
        val intent = Intent(app, RingActivity::class.java)
            .putExtra(RingService.EXTRA_TIPO, RingService.TIPO_ALARMA)
            .putExtra(RingService.EXTRA_HORA, 7)
            .putExtra(RingService.EXTRA_MINUTO, 30)
        assertNotNull(Robolectric.buildActivity(RingActivity::class.java, intent).setup().get())
    }
}
