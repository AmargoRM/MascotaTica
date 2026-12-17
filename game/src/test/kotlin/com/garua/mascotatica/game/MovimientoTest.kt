package com.garua.mascotatica.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MovimientoTest {
    private val t0 = 1_800_000_000_000L

    private fun partida(felicidad: Double = 50.0, hambre: Double = 50.0) = Partida(
        dueno = "Esteban",
        mascota = Mascota.nueva(EspecieId.GATA, t0).copy(nombre = "Misha", felicidad = felicidad, hambre = hambre, limpieza = 90.0),
    )

    @Test fun sacudirSuba10() {
        val m = Movimiento.sacudir(partida(), t0).mascota!!
        assertEquals(60.0, m.felicidad, 1e-9)
        assertEquals("¡Qué chiva la bolita!", m.reaccion)
    }

    @Test fun pausaDeUnMinutoEntreSacudidas() {
        var p = Movimiento.sacudir(partida(), t0)
        p = Movimiento.sacudir(p, t0 + 30_000)
        // No sube: solo bajó un poquito por el paso de 30 segundos.
        assertEquals(60.0, p.mascota!!.felicidad, 0.2)
        assertTrue(p.mascota!!.felicidad < 60.0)
        p = Movimiento.sacudir(p, t0 + 60_000)
        assertTrue(p.mascota!!.felicidad > 65.0)
    }

    @Test fun sacudirSinMascotaNoHaceNada() {
        assertEquals(Partida(), Movimiento.sacudir(Partida(), t0))
    }

    @Test fun cada10SaltosSuben5YBajan3() {
        val m = Movimiento.terminarSaltos(partida(), 25, t0).mascota!!
        assertEquals(60.0, m.felicidad, 1e-9)
        assertEquals(44.0, m.hambre, 1e-9)
    }

    @Test fun menosDe10SaltosNoCambianBarras() {
        val m = Movimiento.terminarSaltos(partida(), 9, t0).mascota!!
        assertEquals(50.0, m.felicidad, 1e-9)
        assertEquals(50.0, m.hambre, 1e-9)
        assertTrue(m.reaccion!!.startsWith("Muy pocos saltos, Esteban"))
    }

    @Test fun laMascotaReaccionaAlFinalDeLosSaltos() {
        val m = Movimiento.terminarSaltos(partida(), 40, t0).mascota!!
        assertEquals("¡Qué chiva la bolita!", m.reaccion)
    }

    @Test fun detectorDeSacudida() {
        val d = DetectorSacudida()
        assertFalse(d.muestra(0, 1.0))
        assertFalse(d.muestra(100, 3.0))
        assertFalse(d.muestra(300, 3.2))
        assertTrue(d.muestra(500, 2.9))
        // después de detectar, empieza de cero
        assertFalse(d.muestra(600, 3.0))
    }

    @Test fun golpesLentosNoSonSacudida() {
        val d = DetectorSacudida()
        assertFalse(d.muestra(0, 3.0))
        assertFalse(d.muestra(800, 3.0))
        assertFalse(d.muestra(1600, 3.0))
    }

    @Test fun caminarNoEsSacudida() {
        val d = DetectorSacudida()
        var detectada = false
        for (i in 0 until 500) if (d.muestra(i * 20L, 1.0 + 0.4 * kotlin.math.sin(i / 3.0))) detectada = true
        assertFalse(detectada)
    }

    @Test fun detectorDeSaltosCuentaUnoPorGolpe() {
        val d = DetectorSaltos()
        // un salto dura varias muestras seguidas sobre el umbral
        for (i in 0 until 5) d.muestra(1000L + i * 20, 2.6)
        for (i in 0 until 5) d.muestra(2000L + i * 20, 2.4)
        assertEquals(2, d.total)
    }

    @Test fun saltosMuyJuntosNoSeDuplican() {
        val d = DetectorSaltos()
        d.muestra(0, 3.0)
        d.muestra(200, 3.0)
        d.muestra(450, 3.0)
        assertEquals(2, d.total)
    }
}
