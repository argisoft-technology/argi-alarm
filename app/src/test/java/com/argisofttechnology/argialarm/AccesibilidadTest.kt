package com.argisofttechnology.argialarm

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * El contrato de accesibilidad que sostiene la app: todo lo que se puede pulsar es un control de
 * verdad, con su nombre escrito, con objetivo tactil de 64 dp y alcanzable con el teclado. Nada
 * funciona de una sola manera.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "es-rES")
class AccesibilidadTest {

    @Before
    fun preparar() {
        val app = RuntimeEnvironment.getApplication()
        Prefs.init(app)
        Prefs.textStep = 0
        Prefs.contrast = 0
        Prefs.timerAt = 0L
        Prefs.timerRestante = 0L
        Prefs.cronoAcumulado = 0L
        Prefs.cronoArranque = 0L
    }

    private fun todasLasVistas(raiz: View): List<View> {
        val lista = mutableListOf<View>()
        lista.add(raiz)
        if (raiz is ViewGroup) {
            for (i in 0 until raiz.childCount) lista.addAll(todasLasVistas(raiz.getChildAt(i)))
        }
        return lista
    }

    private fun vistasDe(activity: Activity): List<View> =
        todasLasVistas(activity.window.decorView)

    private fun tituloDe(activity: Activity): TextView =
        vistasDe(activity).filterIsInstance<TextView>()
            .first { it.text?.toString() == activity.getString(R.string.app_name) }

    private fun dp(activity: Activity, valor: Float): Int =
        (valor * activity.resources.displayMetrics.density).toInt()

    private fun comprobarBotones(activity: Activity) {
        val botones = vistasDe(activity).filterIsInstance<Button>()
        assertTrue("La pantalla no tiene ningun boton", botones.isNotEmpty())
        botones.forEach { boton ->
            assertTrue(
                "Hay un boton sin nombre",
                boton.text?.isNotBlank() == true || boton.contentDescription?.isNotBlank() == true
            )
            assertTrue("Un boton no se puede enfocar con el teclado", boton.isFocusable)
            assertTrue("Un boton no se puede pulsar", boton.isClickable)
            assertTrue(
                "Un boton mide menos de 64 dp de alto: " + boton.text,
                boton.minHeight >= dp(activity, 64f) - 1
            )
        }
    }

    @Test
    fun elInicioTieneBotonesDeVerdadConNombreYTamano() {
        val app = RuntimeEnvironment.getApplication()
        AlarmStore.save(app, Alarm(1, 7, 30, setOf(1), true))
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        comprobarBotones(activity)
    }

    @Test
    fun cadaAlarmaEsUnBotonQueSeLeeEntero() {
        val app = RuntimeEnvironment.getApplication()
        AlarmStore.delete(app, 1)
        AlarmStore.save(app, Alarm(1, 7, 30, setOf(1), true))
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        val textos = vistasDe(activity).filterIsInstance<Button>().map { it.text.toString() }
        val activada = activity.getString(R.string.state_on)
        assertTrue(
            "La alarma no se lee con su hora, sus dias y su estado: " + textos,
            textos.any { it.contains("7:30") && it.contains(activada) }
        )
    }

    @Test
    fun laPantallaDeUnaAlarmaTieneLosSieteDiasComoCasillas() {
        val activity = Robolectric.buildActivity(EditAlarmActivity::class.java).setup().get()
        val casillas = vistasDe(activity).filterIsInstance<CheckBox>()
        val nombres = activity.resources.getStringArray(R.array.days)

        assertEquals(7 + 1, casillas.size)
        nombres.forEach { nombre ->
            assertTrue(
                "Falta la casilla del dia " + nombre,
                casillas.any { it.text.toString() == nombre }
            )
        }
    }

    @Test
    fun laPantallaDeLaAlarmaTieneApagarYPosponer() {
        val app = RuntimeEnvironment.getApplication()
        val intent = RingActivity.intent(app, RingService.TIPO_ALARMA, 1, 7, 30)
        val activity = Robolectric.buildActivity(RingActivity::class.java, intent).setup().get()
        comprobarBotones(activity)

        val textos = vistasDe(activity).filterIsInstance<Button>().map { it.text.toString() }
        assertTrue(textos.any { it == activity.getString(R.string.ring_stop) })
        assertTrue(
            textos.any { it == activity.getString(R.string.ring_snooze, RingService.MINUTOS_POSPONER) }
        )
    }

    @Test
    fun elTemporizadorYElCronometroTambienSonBotones() {
        comprobarBotones(Robolectric.buildActivity(TimerActivity::class.java).setup().get())
        comprobarBotones(Robolectric.buildActivity(StopwatchActivity::class.java).setup().get())
        comprobarBotones(Robolectric.buildActivity(SettingsActivity::class.java).setup().get())
    }

    @Test
    fun elTextoCreceConElAjusteDeLaApp() {
        Prefs.textStep = 0
        val normal = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val tamanoNormal = tituloDe(normal).textSize

        Prefs.textStep = 2
        val grande = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val tamanoGrande = tituloDe(grande).textSize

        assertTrue(
            "El texto no crece con el ajuste: $tamanoNormal y $tamanoGrande",
            tamanoGrande > tamanoNormal
        )
        Prefs.textStep = 0
    }

    @Test
    fun laHoraSeDiceEnPalabrasYNoConDosPuntos() {
        val app = RuntimeEnvironment.getApplication()
        val frase = ClockText.speak(app, 7, 45)
        assertTrue("La frase no dice la hora: $frase", frase.contains("7"))
        assertTrue("La frase no dice los minutos: $frase", frase.contains("45"))
        assertFalse("La frase suena a reloj digital: $frase", frase.contains(":"))
    }
}
