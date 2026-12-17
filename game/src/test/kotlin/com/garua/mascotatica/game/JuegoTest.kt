package com.garua.mascotatica.game

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JuegoTest {
    private val zona = ZoneId.of("America/Costa_Rica")
    private fun ms(h: Int, dia: Int = 10) =
        ZonedDateTime.of(2026, 12, dia, h, 0, 0, 0, zona).toInstant().toEpochMilli()

    private fun partida(e: EspecieId, t: Long) =
        Partida(dueno = "Esteban", mascota = Mascota.nueva(e, t).copy(nombre = "Chepe"))

    @Test fun mascotaNuevaEmpiezaEn80() {
        val m = Mascota.nueva(EspecieId.RANA, 0)
        assertEquals(listOf(80.0, 80.0, 80.0), listOf(m.hambre, m.felicidad, m.limpieza))
    }

    @Test fun unaHoraDespiertoBajaSegunLaEspecie() {
        val t = ms(10)
        val m = Juego.simular(Mascota.nueva(EspecieId.ZOPILOTE, t), t + HORA_MS)
        assertEquals(74.0, m.hambre, 1e-9)
        assertEquals(76.0, m.felicidad, 1e-9)
        assertEquals(78.0, m.limpieza, 1e-9)
    }

    @Test fun durmiendoBajaAl30() {
        val t = ms(23)
        val m = Mascota.nueva(EspecieId.PEREZOSO, t).copy(duermeHastaMs = ms(6, 11))
        val s = Juego.simular(m, t + HORA_MS)
        assertEquals(80 - 1.5, s.hambre, 1e-9)
    }

    @Test fun barraEnCeroAceleraLasOtras() {
        val t = ms(10)
        val m = Mascota.nueva(EspecieId.PEREZOSO, t).copy(hambre = 0.0)
        val s = Juego.simular(m, t + HORA_MS)
        assertEquals(80 - 7.5, s.felicidad, 1e-9)
    }

    @Test fun dosBarrasEnCeroLaQuedaBajaElDoble() {
        val t = ms(10)
        val m = Mascota.nueva(EspecieId.PEREZOSO, t).copy(hambre = 0.0, felicidad = 0.0)
        val s = Juego.simular(m, t + HORA_MS)
        assertEquals(80 - 10.0, s.limpieza, 1e-9)
    }

    @Test fun calculaDesdeLaHoraGuardadaAunqueNoSeAbraPorDias() {
        val t = ms(10)
        val s = Juego.simular(Mascota.nueva(EspecieId.RANA, t), t + 3 * DIA_MS)
        assertTrue(s.muerta)
    }

    @Test fun muereCuandoLasTresLlegaACero() {
        val t = ms(10)
        val p = Juego.avanzar(partida(EspecieId.PEREZOSO, t), t + 5 * DIA_MS)
        assertTrue(p.mascota!!.muerta)
        assertEquals(1, p.cementerio.size)
        assertEquals("Chepe", p.cementerio[0].nombre)
        assertEquals(EspecieId.PEREZOSO, p.ultimaMuerta)
    }

    @Test fun elSelectorNoOfreceLaQueMurio() {
        val p = Partida(ultimaMuerta = EspecieId.GATA)
        assertFalse(Juego.especiesParaElegir(p).any { it.id == EspecieId.GATA })
        assertEquals(3, Juego.especiesParaElegir(p).size)
    }

    @Test fun cuidarSube35() {
        val t = ms(10)
        val p0 = partida(EspecieId.PEREZOSO, t)
        val p = p0.copy(mascota = p0.mascota!!.copy(hambre = 40.0))
        val r = Juego.cuidar(p, Barra.HAMBRE, t)
        assertEquals(75.0, r.mascota!!.hambre, 1e-9)
    }

    @Test fun cuidarTopeEn100() {
        val t = ms(10)
        val p0 = partida(EspecieId.PEREZOSO, t)
        val p = p0.copy(mascota = p0.mascota!!.copy(hambre = 90.0))
        assertEquals(100.0, Juego.cuidar(p, Barra.HAMBRE, t).mascota!!.hambre, 1e-9)
    }

    @Test fun jugarBajaHambreYLimpiezaEn3() {
        val t = ms(10)
        val r = Juego.cuidar(partida(EspecieId.PEREZOSO, t), Barra.FELICIDAD, t).mascota!!
        assertEquals(100.0, r.felicidad, 1e-9)
        assertEquals(77.0, r.hambre, 1e-9)
        assertEquals(77.0, r.limpieza, 1e-9)
    }

    @Test fun darDeMasNoSubeYBajaOtraBarra() {
        val t = ms(10)
        val p0 = partida(EspecieId.GATA, t)
        val p = p0.copy(mascota = p0.mascota!!.copy(hambre = 96.0))
        val r = Juego.cuidar(p, Barra.HAMBRE, t).mascota!!
        assertEquals(96.0, r.hambre, 1e-9)
        assertEquals(75.0, r.felicidad, 1e-9)
    }

    @Test fun dormirSoloEnHorario() {
        val t = ms(10)
        val r = Juego.dormir(partida(EspecieId.PEREZOSO, t), t, zona)
        assertFalse(r.mascota!!.duerme(t))
        assertEquals("Diay, todavía no tengo sueño", r.mascota!!.reaccion)
    }

    @Test fun dormirEnHorarioDuermeHastaElFinYCualquierAccionLaDespierta() {
        val t = ms(23)
        val r = Juego.dormir(partida(EspecieId.PEREZOSO, t), t, zona)
        assertTrue(r.mascota!!.duerme(t))
        assertEquals(ms(6, 11), r.mascota!!.duermeHastaMs)
        assertEquals(Estado.DORMIDO, Juego.estado(r.mascota!!, t))
        val d = Juego.cuidar(r, Barra.HAMBRE, t + 1000).mascota!!
        assertFalse(d.duerme(t + 1000))
        assertTrue(d.reaccion!!.startsWith("¡Me despertó, jueputa!"))
    }

    @Test fun horariosDeSueno() {
        assertTrue(Especies.perezoso.enHorarioDeSueño(23))
        assertTrue(Especies.perezoso.enHorarioDeSueño(5))
        assertFalse(Especies.perezoso.enHorarioDeSueño(6))
        assertTrue(Especies.gata.enHorarioDeSueño(13))
        assertFalse(Especies.gata.enHorarioDeSueño(17))
        assertTrue(Especies.rana.enHorarioDeSueño(9))
    }

    @Test fun estados() {
        val t = ms(10)
        val base = Mascota.nueva(EspecieId.PEREZOSO, t)
        assertEquals(Estado.FELIZ, Juego.estado(base, t))
        assertEquals(Estado.GRAVE, Juego.estado(base.copy(limpieza = 10.0), t))
        assertEquals(Estado.HAMBRE, Juego.estado(base.copy(hambre = 30.0), t))
        assertEquals(Estado.ABURRIDO, Juego.estado(base.copy(felicidad = 30.0), t))
        assertEquals(Estado.SUCIO, Juego.estado(base.copy(limpieza = 30.0), t))
        assertEquals("Reseca", Juego.palabraDeEstado(Especies.rana, Estado.SUCIO))
        assertEquals("Aburrida", Juego.palabraDeEstado(Especies.gata, Estado.ABURRIDO))
    }

    @Test fun alertas() {
        val t = ms(10)
        val base = Mascota.nueva(EspecieId.PEREZOSO, t)
        assertNull(Juego.alerta(base, t))
        assertEquals("⚠️ Le falta comida", Juego.alerta(base.copy(hambre = 20.0), t))
        assertEquals("⚠️ Le falta humedad", Juego.alerta(Mascota.nueva(EspecieId.RANA, t).copy(limpieza = 20.0), t))
        val grave = Juego.alerta(base.copy(hambre = 10.0), t)
        assertNotNull(grave)
        assertTrue(grave.startsWith("⚠️ Se muere en "))
    }

    @Test fun horasParaMorirUsaLaSimulacion() {
        val t = ms(10)
        val m = Mascota.nueva(EspecieId.PEREZOSO, t).copy(hambre = 5.0, felicidad = 5.0, limpieza = 5.0)
        val h = Juego.horasParaMorir(m, t)!!
        assertTrue(h in 1..2, "horas=$h")
    }

    @Test fun nombres() {
        assertTrue(Juego.nombreValido("Chepe"))
        assertTrue(Juego.nombreValido("María José"))
        assertFalse(Juego.nombreValido(""))
        assertFalse(Juego.nombreValido("   "))
        assertFalse(Juego.nombreValido("a".repeat(19)))
        assertTrue(Juego.nombreValido("a".repeat(18)))
        assertFalse(Juego.nombreValido("Chepe123"))
    }

    @Test fun primerNombreYMaximoDosCambios() {
        val t = ms(10)
        var p = Partida(dueno = "Esteban", mascota = Mascota.nueva(EspecieId.GATA, t))
        fun ir(n: String) = Juego.guardarNombres(p, "Esteban", n, t)
        p = (ir("Misha") as ResultadoNombre.Bien).partida
        assertEquals(0, p.mascota!!.cambiosDeNombre)
        p = (ir("Luna") as ResultadoNombre.Bien).partida
        p = (ir("Nube") as ResultadoNombre.Bien).partida
        assertEquals(2, p.mascota!!.cambiosDeNombre)
        val e = ir("Otra") as ResultadoNombre.Error
        assertTrue(e.mensaje.startsWith("Ya me cambió el nombre 2 veces, Esteban"))
    }

    @Test fun noSePuedeUsarNombreDeMuerta() {
        val t = ms(10)
        val p = Partida(
            dueno = "Esteban", mascota = Mascota.nueva(EspecieId.GATA, t),
            cementerio = listOf(Tumba("Chépito", EspecieId.PEREZOSO, 3)),
        )
        val r = Juego.guardarNombres(p, "Esteban", "chepito", t)
        assertTrue(r is ResultadoNombre.Error)
    }

    @Test fun nombreDelDuenoSeUsaEnLasFrases() {
        val t = ms(10)
        val p = partida(EspecieId.PEREZOSO, t)
        val f = Juego.frase(p, t)
        assertFalse(f.contains("{"))
        val sin = Juego.frase(Partida(mascota = Mascota.nueva(EspecieId.PEREZOSO, t)), t)
        assertEquals("Diay, ¿y usted cómo se llama?", sin)
    }

    @Test fun mensajeDeMuerte() {
        val t = ms(10)
        val p = Juego.avanzar(partida(EspecieId.RANA, t), t + 5 * DIA_MS)
        assertEquals("Chepe se murió de abandono, Esteban. Qué vergüenza", Juego.mensajeDeMuerte(p))
    }

    @Test fun otraMascotaLimpiaLaMuertaYNoRepiteEspecie() {
        val t = ms(10)
        var p = Juego.avanzar(partida(EspecieId.RANA, t), t + 5 * DIA_MS)
        p = Juego.otraMascota(p)
        assertNull(p.mascota)
        assertEquals(p, Juego.elegirMascota(p, EspecieId.RANA, t))
        assertNotNull(Juego.elegirMascota(p, EspecieId.GATA, t).mascota)
    }
}
