package com.argisofttechnology.argialarm

import org.junit.Assert.assertEquals
import org.junit.Test

/** Las dos cuentas del temporizador y del cronometro, sin Android. */
class TiempoTest {

    @Test
    fun laCuentaDelTemporizadorSeLeeEnMinutosYSegundos() {
        assertEquals("00:00", Tiempo.cuenta(0L))
        assertEquals("00:05", Tiempo.cuenta(5_000L))
        assertEquals("01:05", Tiempo.cuenta(65_000L))
        assertEquals("1:01:05", Tiempo.cuenta(3_665_000L))
    }

    @Test
    fun laCuentaNoSeVaANegativo() {
        assertEquals("00:00", Tiempo.cuenta(-5_000L))
    }

    @Test
    fun elCronometroLlevaDecimas() {
        assertEquals("00:00.0", Tiempo.crono(0L))
        assertEquals("00:01.2", Tiempo.crono(1_234L))
        assertEquals("1:00:00.0", Tiempo.crono(3_600_000L))
    }

    @Test
    fun elCronometroSePuedeDecirEnPalabras() {
        assertEquals("0 s", Tiempo.cronoEnPalabras(0L))
        assertEquals("1 min 5 s", Tiempo.cronoEnPalabras(65_000L))
    }
}
