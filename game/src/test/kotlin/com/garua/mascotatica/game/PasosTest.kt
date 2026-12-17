package com.garua.mascotatica.game

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PasosTest {
    private val zona = ZoneId.of("America/Costa_Rica")
    private fun ms(h: Int, dia: Int = 10) =
        ZonedDateTime.of(2026, 12, dia, h, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun partida(t: Long, felicidad: Double = 50.0) = Partida(
        dueno = "Esteban",
        mascota = Mascota.nueva(EspecieId.PEREZOSO, t)
            .copy(nombre = "Chepe", felicidad = felicidad, hambre = 90.0, limpieza = 90.0),
    )

    @Test fun sinLecturaNoHayPasos() {
        assertNull(ContadorPasos.hoy(partida(ms(12)), ms(12), zona))
    }

    @Test fun cada1000PasosSuben8() {
        val t = ms(12)
        val p = ContadorPasos.registrar(partida(t), 2500, emptyMap(), t, zona)
        assertEquals(2500, ContadorPasos.hoy(p, t, zona))
        assertEquals(66.0, p.mascota!!.felicidad, 1e-9)
    }

    @Test fun noSePremiaDosVecesLoMismo() {
        val t = ms(12)
        var p = ContadorPasos.registrar(partida(t), 2000, emptyMap(), t, zona)
        p = ContadorPasos.registrar(p, 2400, emptyMap(), t, zona)
        assertEquals(66.0, p.mascota!!.felicidad, 1e-9)
        p = ContadorPasos.registrar(p, 3100, emptyMap(), t, zona)
        assertEquals(74.0, p.mascota!!.felicidad, 1e-9)
    }

    @Test fun topeDe40PuntosPorDia() {
        val t = ms(12)
        val p = ContadorPasos.registrar(partida(t, felicidad = 10.0), 20_000, emptyMap(), t, zona)
        assertEquals(50.0, p.mascota!!.felicidad, 1e-9)
    }

    @Test fun otroDiaVuelveAPremiar() {
        val t = ms(12)
        var p = ContadorPasos.registrar(partida(t, felicidad = 10.0), 6000, emptyMap(), t, zona)
        val manana = ms(12, 11)
        p = p.copy(mascota = p.mascota!!.copy(felicidad = 10.0, ultimaActualizacionMs = manana))
        p = ContadorPasos.registrar(p, 1000, emptyMap(), manana, zona)
        assertEquals(18.0, p.mascota!!.felicidad, 1e-9)
        assertEquals(1000, ContadorPasos.hoy(p, manana, zona))
        assertEquals(6000, ContadorPasos.ultimos7(p, manana, zona)[5].pasos)
    }

    @Test fun elHistorialDeLaFuenteSeFusiona() {
        val t = ms(12)
        val hoy = ContadorPasos.dia(t, zona)
        val p = ContadorPasos.registrar(partida(t), 500, mapOf(hoy - 1 to 4000, hoy - 2 to 7000), t, zona)
        val dias = ContadorPasos.ultimos7(p, t, zona)
        assertEquals(7, dias.size)
        assertEquals(listOf(0, 0, 0, 0, 7000, 4000, 500), dias.map { it.pasos })
    }

    @Test fun elPasoDeHoyNuncaBaja() {
        val t = ms(12)
        var p = ContadorPasos.registrar(partida(t), 3000, emptyMap(), t, zona)
        p = ContadorPasos.registrar(p, 2000, emptyMap(), t, zona)
        assertEquals(3000, ContadorPasos.hoy(p, t, zona))
    }

    @Test fun regañoSoloDespuesDeLas2YConMenosDel40() {
        assertFalse(ContadorPasos.debeRegañar(1000, 6000, 13))
        assertTrue(ContadorPasos.debeRegañar(1000, 6000, 14))
        assertTrue(ContadorPasos.debeRegañar(2399, 6000, 15))
        assertFalse(ContadorPasos.debeRegañar(2400, 6000, 15))
    }

    @Test fun laFraseRegañaConNombreYNumero() {
        val t = ms(15)
        val p = ContadorPasos.registrar(partida(t), 1200, emptyMap(), t, zona)
        val f = Juego.frase(p, t, zona)
        assertTrue(
            f.contains("1.200") || f.contains("mueva el culo") || f.contains("menos que un perezoso") || f.contains("echado"),
            f,
        )
    }

    @Test fun sinLecturaLaFraseNoRegaña() {
        val t = ms(15)
        val f = Juego.frase(partida(t), t, zona)
        assertFalse(f.contains("pasos"), f)
    }

    @Test fun alLlegarALaMetaHayElogioPorUnaHora() {
        val t = ms(15)
        val p = ContadorPasos.registrar(partida(t), 6500, emptyMap(), t, zona)
        assertTrue(ContadorPasos.elogioVigente(p, t + 60_000, zona))
        assertFalse(ContadorPasos.elogioVigente(p, t + 2 * HORA_MS, zona))
        val f = Juego.frase(p, t + 60_000, zona)
        assertTrue(f.contains("Caminamos un montón") || f.contains("6.500"), f)
    }

    @Test fun lasMetasSeAjustan() {
        val p = Juego.guardarAjustes(partida(ms(12)), 22, 6, 8000)
        assertEquals(8000, p.ajustes.metaPasos)
        assertEquals(ContadorPasos.META_MINIMA, Juego.guardarAjustes(p, 22, 6, 5).ajustes.metaPasos)
    }

    // ---- Avisos de pasos ----

    private fun sinAntojo(p: Partida, t: Long) =
        p.copy(mascota = p.mascota!!.copy(antojoCumplido = Antojos.turno(t)))

    @Test fun avisoDeRegañoUnaVezAlDia() {
        val t = ms(15)
        var p = sinAntojo(ContadorPasos.registrar(partida(t), 1200, emptyMap(), t, zona), t)
        val a = Avisos.decidir(p, t, zona)!!
        assertEquals(TipoAviso.PASOS_POCOS, a.tipo)
        assertEquals("Esteban, apenas 1.200 pasos hoy, qué vergüenza", a.texto)
        p = Avisos.registrar(p, a, t, zona)
        assertNull(Avisos.decidir(sinAntojo(p, t + 3 * HORA_MS), t + 3 * HORA_MS, zona))
    }

    @Test fun sinLecturaNoHayAvisoDePasos() {
        val t = ms(15)
        assertNull(Avisos.decidir(sinAntojo(partida(t), t), t, zona))
    }

    @Test fun noRegañaAntesDeLas2() {
        val t = ms(11)
        val p = sinAntojo(ContadorPasos.registrar(partida(t), 100, emptyMap(), t, zona), t)
        assertNull(Avisos.decidir(p, t, zona))
    }

    @Test fun avisoDeMetaCumplida() {
        val t = ms(16)
        var p = sinAntojo(ContadorPasos.registrar(partida(t), 6100, emptyMap(), t, zona), t)
        val a = Avisos.decidir(p, t, zona)
        assertNotNull(a)
        assertEquals(TipoAviso.PASOS_META, a.tipo)
        assertEquals("¡Qué chiva, Esteban! Caminamos un montón", a.texto)
        p = Avisos.registrar(p, a, t, zona)
        assertNull(Avisos.decidir(sinAntojo(p, t + 3 * HORA_MS), t + 3 * HORA_MS, zona))
    }

    @Test fun losAvisosDePasosRespetanElHorarioSinAvisos() {
        val t = ms(23)
        val p = sinAntojo(ContadorPasos.registrar(partida(t), 6100, emptyMap(), t, zona), t)
        assertNull(Avisos.decidir(p, t, zona))
    }
}
