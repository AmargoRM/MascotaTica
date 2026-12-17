package com.garua.mascotatica.game

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActividadesTest {
    private val zona = ZoneId.of("America/Costa_Rica")
    private fun ms(h: Int, dia: Int = 10) =
        ZonedDateTime.of(2026, 12, dia, h, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun partida(t: Long) = Partida(
        dueno = "Esteban",
        mascota = Mascota.nueva(EspecieId.RANA, t).copy(nombre = "Pepa", hambre = 50.0, felicidad = 50.0, limpieza = 50.0),
    )

    @Test fun cadaActividadCambiaLasBarras() {
        val t = ms(12)
        val m = Actividades.aplicar(partida(t), "mejenga", t, zona).mascota!!
        assertEquals(listOf(42.0, 75.0, 40.0), listOf(m.hambre, m.felicidad, m.limpieza))
        assertTrue(m.reaccion!!.isNotBlank())
    }

    @Test fun lasActividadesSeCuentanPorDia() {
        val t = ms(12)
        var p = Actividades.aplicar(partida(t), "cerveza", t, zona)
        p = Actividades.aplicar(p, "fumada", t + 1000, zona)
        assertEquals(2, Actividades.hoy(p, t + 2000, zona))
        assertEquals(0, Actividades.hoy(p, ms(12, 11), zona))
        assertEquals(2, p.actividades.total)
    }

    @Test fun actividadDesconocidaNoHaceNada() {
        val p = partida(ms(12))
        assertEquals(p, Actividades.aplicar(p, "inexistente", ms(12), zona))
    }

    @Test fun despiertaALaDormida() {
        val t = ms(10)
        val dormida = Juego.dormir(partida(t), t, zona)
        val m = Actividades.aplicar(dormida, "karaoke", t + 1000, zona).mascota!!
        assertTrue(!m.duerme(t + 1000))
    }

    @Test fun elResumenMuestraSoloLoQueCambio() {
        val t = ms(12)
        val antes = partida(t)
        val comida = Juego.conResumen(antes, Juego.cuidar(antes, Barra.HAMBRE, t))
        assertEquals("🪰 +35", comida.mascota!!.cambio)
        val juego = Juego.conResumen(antes, Juego.cuidar(antes, Barra.FELICIDAD, t))
        assertEquals("🪰 -3   🐸 +35   💧 -3", juego.mascota!!.cambio)
    }

    @Test fun laCaraSeAlegraDespuesDeUnaAccion() {
        val t = ms(12)
        val p = partida(t).let { it.copy(mascota = it.mascota!!.copy(hambre = 30.0, felicidad = 90.0, limpieza = 90.0)) }
        assertEquals(Estado.HAMBRE, Juego.estadoVisual(p.mascota!!, t))
        val servida = Juego.cuidar(p, Barra.FELICIDAD, t)
        assertEquals(Estado.FELIZ, Juego.estadoVisual(servida.mascota!!, t + 1000))
        assertEquals(Estado.HAMBRE, Juego.estadoVisual(servida.mascota!!, t + 5 * 60_000))
    }

    @Test fun lasNotasTienenComentarioDeLaMascota() {
        val t = ms(12)
        var p = Juego.notaAgregada(partida(t), "comprar leche", t)
        assertEquals(1, p.notas.size)
        assertNotNull(p.mascota!!.reaccion)
        val antes = p.mascota!!.reaccion
        p = Juego.notaAlternada(p, p.notas[0].id, t + 5000)
        assertTrue(p.notas[0].hechaMs != 0L)
        assertTrue(p.mascota!!.reaccion != antes)
        // desmarcar no celebra
        val r = p.mascota!!.reaccion
        p = Juego.notaAlternada(p, p.notas[0].id, t + 8000)
        assertEquals(r, p.mascota!!.reaccion)
    }

    @Test fun notaVaciaNoHaceNada() {
        val t = ms(12)
        val p = partida(t)
        assertEquals(0, Juego.notaAgregada(p, "   ", t).notas.size)
        assertNull(Juego.notaAgregada(p, "   ", t).mascota!!.reaccion)
    }

    @Test fun laMascotaComentaLasNotas() {
        val t = ms(12)
        var p = partida(t)
        assertTrue(Juego.fraseDeNotas(p, t).isNotBlank())
        p = Notas.agregar(p, "a")
        p = Notas.agregar(p, "b")
        assertTrue(Juego.fraseDeNotas(p, t).contains("2"), Juego.fraseDeNotas(p, t))
    }
}
