package com.garua.mascotatica.game

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AvisosTest {
    private val zona = ZoneId.of("America/Costa_Rica")
    private fun ms(h: Int, dia: Int = 10) =
        ZonedDateTime.of(2026, 12, dia, h, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun partida(t: Long, hambre: Double = 80.0) = Partida(
        dueno = "Esteban",
        mascota = Mascota.nueva(EspecieId.PEREZOSO, t).copy(nombre = "Chepe", hambre = hambre),
    )

    @Test fun horariosQueCruzanLaMedianoche() {
        assertTrue(dentroDeHorario(22, 6, 23))
        assertTrue(dentroDeHorario(22, 6, 5))
        assertFalse(dentroDeHorario(22, 6, 6))
        assertFalse(dentroDeHorario(22, 6, 12))
        assertFalse(dentroDeHorario(8, 8, 8))
    }

    @Test fun todoBienNoAvisaSalvoElAntojo() {
        val t = ms(12)
        val p = partida(t)
        assertEquals(TipoAviso.ANTOJO, Avisos.decidir(p, t, zona)?.tipo)
        val cumplida = p.copy(mascota = p.mascota!!.copy(antojoCumplido = Antojos.turno(t)))
        assertNull(Avisos.decidir(cumplida, t, zona))
    }

    @Test fun antojosMaximoDosPorDiaYUnoPorTurno() {
        var p = partida(ms(8))
        var avisos = 0
        var t = ms(8)
        while (t < ms(21)) {
            val m = p.mascota!!.copy(hambre = 90.0, felicidad = 90.0, limpieza = 90.0, ultimaActualizacionMs = t)
            p = p.copy(mascota = m)
            val a = Avisos.decidir(p, t, zona)
            if (a != null) { avisos++; p = Avisos.registrar(p, a, t, zona) }
            t += HORA_MS
        }
        assertEquals(2, avisos)
    }

    @Test fun debajoDe25AvisaConNombres() {
        val a = Avisos.decidir(partida(ms(12), hambre = 20.0), ms(12), zona)!!
        assertEquals(TipoAviso.ALERTA, a.tipo)
        assertEquals("⚠️ Chepe tiene hambre, Esteban", a.texto)
    }

    @Test fun debajoDe15EsUrgenteConHoras() {
        val a = Avisos.decidir(partida(ms(12), hambre = 10.0), ms(12), zona)!!
        assertEquals(TipoAviso.URGENCIA, a.tipo)
        assertTrue(a.texto.startsWith("⚠️ Chepe se muere en "))
    }

    @Test fun maximoUnAvisoCada2Horas() {
        val t = ms(12)
        var p = partida(t, hambre = 20.0)
        val a = Avisos.decidir(p, t, zona)!!
        p = Avisos.registrar(p, a, t)
        assertNull(Avisos.decidir(p, t + HORA_MS, zona))
        assertNotNull(Avisos.decidir(p, t + 2 * HORA_MS, zona))
    }

    @Test fun nadaDuranteElHorarioSinAvisos() {
        assertNull(Avisos.decidir(partida(ms(23), hambre = 10.0), ms(23), zona))
        assertNull(Avisos.decidir(partida(ms(3), hambre = 10.0), ms(3), zona))
    }

    @Test fun elHorarioSinAvisosSeAjusta() {
        val p = Juego.guardarAjustes(partida(ms(12), hambre = 10.0), 11, 14)
        assertNull(Avisos.decidir(p, ms(12), zona))
    }

    @Test fun avisoDeMuerteSaleUnaSolaVezYIgnoraElLimite() {
        val t = ms(12)
        var p = Juego.avanzar(partida(t), t + 5 * DIA_MS)
        assertTrue(p.avisarMuerte)
        val tarde = t + 5 * DIA_MS
        val a = Avisos.decidir(p.copy(ultimoAvisoMs = tarde), tarde, zona)
        assertEquals(TipoAviso.MUERTE, a?.tipo)
        assertEquals("Chepe se murió de abandono", a?.texto)
        p = Avisos.registrar(p, a!!, tarde)
        assertNull(Avisos.decidir(p, tarde, zona))
    }

    @Test fun siElDuenoVioLaLapidaNoSeAvisa() {
        val t = ms(12)
        val p = Juego.muerteVista(Juego.avanzar(partida(t), t + 5 * DIA_MS))
        assertNull(Avisos.decidir(p, t + 5 * DIA_MS, zona))
    }
}
