package com.garua.mascotatica.game

import java.text.Normalizer
import java.time.ZoneId

/** «Dar o hacer»: el dueño escribe algo y se busca la primera categoría que coincida. */
object DarOHacer {

    enum class Categoria { MALTRATO, GUARO, LIMPIEZA, COMIDA, BEBIDA, DORMIR, JUEGO, OTRA }

    private class Regla(val categoria: Categoria, val palabras: List<String>)

    private val reglas = listOf(
        Regla(Categoria.MALTRATO, listOf("patada", "pegar", "golpe", "veneno", "insulto")),
        Regla(Categoria.GUARO, listOf("guaro", "cerveza", "birra", "imperial", "ron", "vino", "trago")),
        Regla(Categoria.LIMPIEZA, listOf("bano", "lavar", "jabon", "peinar", "ducha", "mojar", "lluvia")),
        Regla(
            Categoria.COMIDA,
            listOf("gallo pinto", "casado", "chicharron", "empanada", "pollo", "atun", "moscas", "mosca", "fruta", "pizza", "helado"),
        ),
        Regla(Categoria.BEBIDA, listOf("agua", "fresco", "cafe", "jugo", "refresco")),
        Regla(Categoria.DORMIR, listOf("dormir", "siesta", "cama")),
        Regla(Categoria.JUEGO, listOf("bailar", "jugar", "correr", "nadar", "mejenga", "playa", "rio", "abrazo")),
    )

    /** Cambio en (hambre, felicidad, limpieza). */
    private fun efecto(c: Categoria): Triple<Double, Double, Double> = when (c) {
        Categoria.MALTRATO -> Triple(0.0, -15.0, 0.0)
        Categoria.GUARO -> Triple(5.0, 10.0, -5.0)
        Categoria.LIMPIEZA -> Triple(0.0, 0.0, 30.0)
        Categoria.COMIDA -> Triple(30.0, 5.0, 0.0)
        Categoria.BEBIDA -> Triple(15.0, 5.0, 0.0)
        Categoria.JUEGO -> Triple(-5.0, 25.0, -5.0)
        Categoria.OTRA, Categoria.DORMIR -> Triple(0.0, 5.0, 0.0)
    }

    private val frases: Map<Categoria, List<String>> = mapOf(
        Categoria.MALTRATO to listOf(
            "¡Jueputa, {n}! ¿Por qué me hace eso?", "Qué malparido, {n}, eso no se hace", "Me las va a pagar, {n}, comemierda",
        ),
        Categoria.GUARO to listOf(
            "Hic… qué rico ese trago, {n}", "¡Salud, {n}! Pero no me dé más, que me pongo necio", "Uy… ya veo doble, mae",
        ),
        Categoria.LIMPIEZA to listOf(
            "¡Qué fresco, {n}! Ya no huelo feo", "Ahora sí, todo chineado", "Brrr, qué fría, pero gracias, {n}",
        ),
        Categoria.COMIDA to listOf(
            "¡Uy, {x}! Qué rico, {n}", "Mmm, {x}… ya me siento mejor", "¿{x}? ¡Pura vida, qué chiva!",
        ),
        Categoria.BEBIDA to listOf(
            "Ahh, qué rico, {n}", "Gracias por el {x}, {n}", "Qué sed tenía, mae",
        ),
        Categoria.JUEGO to listOf(
            "¡Qué vacilón, {n}!", "¡Diay sí! Qué chiva, {n}", "Me encanta cuando hacemos esto, {n}",
        ),
        Categoria.OTRA to listOf(
            "¿{x}? Diay, ¿qué es eso, {n}?", "No entendí ni papa, pero gracias, {n}", "¿{x}? Bueno, si usted lo dice, mae",
        ),
    )

    const val GRACIAS_ANTOJO = "¡Por fin {a}! Lo quiero, {n}"
    const val MAX_LARGO_X = 22

    fun normalizar(s: String): String =
        Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase()

    /** ¿La palabra (o frase) aparece completa en el texto? Acepta plural simple. */
    fun contiene(textoNormalizado: String, clave: String): Boolean =
        Regex("(^|[^a-z])" + Regex.escape(clave) + "(s|es)?($|[^a-z])").containsMatchIn(textoNormalizado)

    fun categoriaDe(texto: String, especie: EspecieId): Categoria {
        val t = normalizar(texto)
        for (r in reglas) {
            if (r.palabras.any { contiene(t, it) }) return r.categoria
            // Con la rana, «agua» cuenta como limpieza (Humedad), no como bebida.
            if (r.categoria == Categoria.LIMPIEZA && especie == EspecieId.RANA && contiene(t, "agua")) {
                return Categoria.LIMPIEZA
            }
        }
        return Categoria.OTRA
    }

    fun aplicar(p: Partida, texto: String, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): Partida {
        val escrito = texto.trim()
        if (escrito.isEmpty()) return p
        val avanzada = Juego.avanzar(p, ahoraMs)
        val m0 = avanzada.mascota ?: return avanzada
        if (m0.muerta) return avanzada

        val normal = normalizar(escrito)
        val turno = Antojos.turno(ahoraMs)
        val antojo = Antojos.actual(m0.especie, ahoraMs)
        val cumpleAntojo = m0.antojoCumplido != turno && contiene(normal, antojo.clave)
        val categoria = if (cumpleAntojo) Categoria.OTRA else categoriaDe(escrito, m0.especie)

        // Dormir se comporta como el botón de dormir.
        if (!cumpleAntojo && categoria == Categoria.DORMIR) return Juego.dormir(avanzada, ahoraMs, zona)

        val e = Especies.de(m0.especie)
        var m = m0
        val estabaDormida = m.duerme(ahoraMs)
        if (estabaDormida) m = m.copy(duermeHastaMs = 0L)
        val prefijo = if (estabaDormida) Frases.DESPERTAR else ""

        val dicha: String
        if (cumpleAntojo) {
            m = m.con(Barra.HAMBRE, m.hambre + 15).con(Barra.FELICIDAD, m.felicidad + 25)
                .con(Barra.LIMPIEZA, m.limpieza + 10).copy(antojoCumplido = turno)
            dicha = Juego.rellenar(GRACIAS_ANTOJO.replace("{a}", antojo.texto), e, avanzada.dueno, m.nombre)
        } else {
            val (h, f, l) = efecto(categoria)
            m = m.con(Barra.HAMBRE, m.hambre + h).con(Barra.FELICIDAD, m.felicidad + f).con(Barra.LIMPIEZA, m.limpieza + l)
            val x = if (escrito.length <= MAX_LARGO_X) escrito else "eso"
            val lista = frases.getValue(categoria)
            dicha = Juego.rellenar(Juego.elegirAlAzar(lista, ahoraMs), e, avanzada.dueno, m.nombre, x = x)
        }
        return avanzada.copy(mascota = Juego.conReaccion(m, prefijo + dicha, ahoraMs))
    }
}
