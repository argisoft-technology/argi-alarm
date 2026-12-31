package com.argisofttechnology.argialarm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * La cuenta que decide cuando suena una alarma. Es la pieza que, si se equivoca, hace que la
 * alarma no suene o suene el dia que no es, asi que se prueba sin telefono y con casos concretos.
 *
 * El 31 de diciembre de 2026 es jueves, y el 4 de enero de 2026, domingo.
 */
class AlarmaTest {

    private fun calendario(ano: Int, mes: Int, dia: Int, hora: Int, minuto: Int): Calendar =
        Calendar.getInstance().apply {
            set(ano, mes, dia, hora, minuto, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun elJuevesEsElCuartoDiaDeLaSemana() {
        assertEquals(4, Alarm.isoDay(calendario(2026, Calendar.DECEMBER, 31, 12, 0)))
        assertEquals(7, Alarm.isoDay(calendario(2026, Calendar.JANUARY, 4, 12, 0)))
        assertEquals(1, Alarm.isoDay(calendario(2026, Calendar.JANUARY, 5, 12, 0)))
    }

    @Test
    fun unaAlarmaDeUnaSolaVezSuenaHoySiAunNoEsLaHora() {
        val alarma = Alarm(1, 7, 0, emptySet(), true)
        val desde = calendario(2026, Calendar.DECEMBER, 31, 6, 0)
        val cuando = Calendar.getInstance().apply { timeInMillis = alarma.nextTrigger(desde) }

        assertEquals(Calendar.THURSDAY, cuando.get(Calendar.DAY_OF_WEEK))
        assertEquals(7, cuando.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cuando.get(Calendar.MINUTE))
        assertTrue(cuando.timeInMillis > desde.timeInMillis)
    }

    @Test
    fun unaAlarmaDeUnaSolaVezSuenaMananaSiYaPasoLaHora() {
        val alarma = Alarm(1, 7, 0, emptySet(), true)
        val desde = calendario(2026, Calendar.DECEMBER, 31, 8, 0)
        val cuando = Calendar.getInstance().apply { timeInMillis = alarma.nextTrigger(desde) }

        assertEquals(Calendar.FRIDAY, cuando.get(Calendar.DAY_OF_WEEK))
        assertEquals(7, cuando.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun unaAlarmaDeLosLunesSuenaElLunesSiguiente() {
        val alarma = Alarm(1, 7, 0, setOf(1), true)
        val desde = calendario(2026, Calendar.DECEMBER, 31, 6, 0)
        val cuando = Calendar.getInstance().apply { timeInMillis = alarma.nextTrigger(desde) }

        assertEquals(Calendar.MONDAY, cuando.get(Calendar.DAY_OF_WEEK))
        assertEquals(7, cuando.get(Calendar.HOUR_OF_DAY))
        assertTrue(cuando.timeInMillis > desde.timeInMillis)
        assertTrue(cuando.timeInMillis - desde.timeInMillis < 8L * 24L * 60L * 60L * 1000L)
    }

    @Test
    fun unaAlarmaDeLosJuevesSuenaLaSemanaSiguienteSiHoyYaPaso() {
        val alarma = Alarm(1, 7, 0, setOf(4), true)
        val desde = calendario(2026, Calendar.DECEMBER, 31, 8, 0)
        val cuando = Calendar.getInstance().apply { timeInMillis = alarma.nextTrigger(desde) }

        assertEquals(Calendar.THURSDAY, cuando.get(Calendar.DAY_OF_WEEK))
        assertTrue(cuando.timeInMillis - desde.timeInMillis > 6L * 24L * 60L * 60L * 1000L)
    }

    @Test
    fun unaAlarmaDeFinDeSemanaSuenaElSabado() {
        val alarma = Alarm(1, 9, 30, setOf(6, 7), true)
        val desde = calendario(2026, Calendar.DECEMBER, 31, 8, 0)
        val cuando = Calendar.getInstance().apply { timeInMillis = alarma.nextTrigger(desde) }

        assertEquals(Calendar.SATURDAY, cuando.get(Calendar.DAY_OF_WEEK))
        assertEquals(9, cuando.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cuando.get(Calendar.MINUTE))
    }

    @Test
    fun laAlarmaSeGuardaYSeVuelveALeerIgual() {
        val original = Alarm(7, 6, 45, setOf(1, 3, 5), true)
        val copia = Alarm.fromJson(JSONObject(original.toJson().toString()))

        assertEquals(original, copia)
    }

    @Test
    fun unaAlarmaSinDiasSeGuardaSinDias() {
        val original = Alarm(8, 22, 15, emptySet(), false)
        val copia = Alarm.fromJson(JSONObject(original.toJson().toString()))

        assertTrue(copia.days.isEmpty())
        assertFalse(copia.enabled)
    }
}
