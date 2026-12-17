package com.garua.mascotatica.game

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DarOHacerTest {
    private val zona = ZoneId.of("America/Costa_Rica")
    private fun ms(h: Int, dia: Int = 10) =
        ZonedDateTime.of(2026, 12, dia, h, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun partida(e: EspecieId, t: Long) = Partida(
        dueno = "Esteban",
        mascota = Mascota.nueva(e, t).copy(nombre = "Chepe", hambre = 50.0, felicidad = 50.0, limpieza = 50.0),
    )

    private fun cat(txt: String, e: EspecieId = EspecieId.PEREZOSO) = DarOHacer.categoriaDe(txt, e)

    @Test fun categoriasSinTildesNiMayusculas() {
        assertEquals(DarOHacer.Categoria.MALTRATO, cat("Una PATADA"))
        assertEquals(DarOHacer.Categoria.GUARO, cat("una cerveza"))
        assertEquals(DarOHacer.Categoria.LIMPIEZA, cat("un baño"))
        assertEquals(DarOHacer.Categoria.COMIDA, cat("gallo pinto con huevo"))
        assertEquals(DarOHacer.Categoria.COMIDA, cat("Chicharrón"))
        assertEquals(DarOHacer.Categoria.BEBIDA, cat("un café"))
        assertEquals(DarOHacer.Categoria.DORMIR, cat("la siesta"))
        assertEquals(DarOHacer.Categoria.JUEGO, cat("ir al río"))
        assertEquals(DarOHacer.Categoria.OTRA, cat("un cohete"))
    }

    @Test fun palabrasCompletasNoPedazos() {
        assertEquals(DarOHacer.Categoria.OTRA, cat("una corona"))
        assertEquals(DarOHacer.Categoria.OTRA, cat("aguacate"))
        assertEquals(DarOHacer.Categoria.COMIDA, cat("unas empanadas"))
    }

    @Test fun ganaLaPrimeraCategoria() {
        assertEquals(DarOHacer.Categoria.MALTRATO, cat("patada con cerveza"))
    }

    @Test fun conLaRanaElAguaEsLimpieza() {
        assertEquals(DarOHacer.Categoria.BEBIDA, cat("agua"))
        assertEquals(DarOHacer.Categoria.LIMPIEZA, cat("agua", EspecieId.RANA))
    }

    @Test fun efectosDeComida() {
        val t = ms(12)
        val m = DarOHacer.aplicar(partida(EspecieId.PEREZOSO, t), "pizza", t, zona).mascota!!
        assertEquals(80.0, m.hambre, 1e-9)
        assertEquals(55.0, m.felicidad, 1e-9)
        assertEquals(50.0, m.limpieza, 1e-9)
        assertTrue(m.reaccion!!.contains("pizza"))
    }

    @Test fun efectosDeJuegoYMaltrato() {
        val t = ms(12)
        val j = DarOHacer.aplicar(partida(EspecieId.GATA, t), "bailar", t, zona).mascota!!
        assertEquals(listOf(45.0, 75.0, 45.0), listOf(j.hambre, j.felicidad, j.limpieza))
        val x = DarOHacer.aplicar(partida(EspecieId.GATA, t), "veneno", t, zona).mascota!!
        assertEquals(35.0, x.felicidad, 1e-9)
    }

    @Test fun textoLargoSeDiceEso() {
        val t = ms(12)
        val m = DarOHacer.aplicar(partida(EspecieId.PEREZOSO, t), "una pizza gigante con todo el queso del mundo", t, zona).mascota!!
        assertFalse(m.reaccion!!.contains("queso"))
    }

    @Test fun dormirUsaElBotonDeDormir() {
        val t = ms(23)
        val m = DarOHacer.aplicar(partida(EspecieId.PEREZOSO, t), "a la cama", t, zona).mascota!!
        assertTrue(m.duerme(t))
        val fuera = DarOHacer.aplicar(partida(EspecieId.PEREZOSO, ms(12)), "siesta", ms(12), zona).mascota!!
        assertFalse(fuera.duerme(ms(12)))
    }

    @Test fun darAlgoDespiertaALaMascota() {
        val t = ms(23)
        val dormida = Juego.dormir(partida(EspecieId.PEREZOSO, t), t, zona)
        val m = DarOHacer.aplicar(dormida, "pizza", t + 1000, zona).mascota!!
        assertFalse(m.duerme(t + 1000))
        assertTrue(m.reaccion!!.startsWith("¡Me despertó, jueputa!"))
    }

    @Test fun elAntojoCambiaCada3Horas() {
        val t = ms(0)
        val a = Antojos.actual(EspecieId.PEREZOSO, t)
        val b = Antojos.actual(EspecieId.PEREZOSO, t + Antojos.DURACION_MS)
        assertEquals(a, Antojos.actual(EspecieId.PEREZOSO, t + 60_000))
        assertNotEquals(a, b)
    }

    @Test fun cumplirElAntojoSubeMasYAgradece() {
        val t = ms(12)
        val antojo = Antojos.actual(EspecieId.PEREZOSO, t)
        val p = partida(EspecieId.PEREZOSO, t)
        val m = DarOHacer.aplicar(p, "le doy ${antojo.texto}", t, zona).mascota!!
        assertEquals(listOf(65.0, 75.0, 60.0), listOf(m.hambre, m.felicidad, m.limpieza))
        assertTrue(m.reaccion!!.startsWith("¡Por fin ${antojo.texto}!"))
        assertTrue(m.reaccion!!.endsWith("Lo quiero, Esteban"))
        assertNull(Juego.antojoPendiente(m, t))
        val otra = DarOHacer.aplicar(Partida(dueno = "Esteban", mascota = m), antojo.texto, t + 1000, zona).mascota!!
        assertTrue(otra.hambre < 70.0 + 31.0)
        assertFalse(otra.reaccion!!.startsWith("¡Por fin"))
    }

    @Test fun laFraseMencionaElAntojo() {
        val t = ms(12)
        val m = Mascota.nueva(EspecieId.PEREZOSO, t).copy(nombre = "Chepe")
        val f = Juego.frase(Partida(dueno = "Esteban", mascota = m), t)
        assertTrue(f.startsWith("Tengo antojo de "), f)
    }

    @Test fun notas() {
        var p = Partida()
        p = Notas.agregar(p, "  comprar leche ")
        p = Notas.agregar(p, "   ")
        assertEquals(1, p.notas.size)
        assertEquals("comprar leche", p.notas[0].texto)
        val id = p.notas[0].id
        p = Notas.alternar(p, id, 1000)
        assertEquals(1000, p.notas[0].hechaMs)
        p = Notas.alternar(p, id, 5000)
        assertEquals(0, p.notas[0].hechaMs)
        p = Notas.alternar(p, id, 10_000)
        assertEquals(1, Notas.purgar(p, 10_000 + 59_000).notas.size)
        assertEquals(0, Notas.purgar(p, 10_000 + 60_000).notas.size)
        assertEquals(0, Juego.avanzar(p, 10_000 + 61_000).notas.size)
    }

    @Test fun maximo100Notas() {
        var p = Partida()
        repeat(105) { p = Notas.agregar(p, "nota $it") }
        assertEquals(100, p.notas.size)
    }
}
