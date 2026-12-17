package com.garua.mascotatica.game

import java.time.ZoneId

/** Una actividad absurda para hacer con la mascota, con un solo toque en el widget. */
data class Actividad(
    val id: String,
    val emoji: String,
    val texto: String,
    val hambre: Double,
    val felicidad: Double,
    val limpieza: Double,
    val frases: List<String>,
)

data class ActividadesDia(val dia: Long = -1L, val cuenta: Int = 0, val total: Int = 0)

object Actividades {
    val todas: List<Actividad> = listOf(
        Actividad(
            "cerveza", "🍺", "Una cerveza", 5.0, 10.0, -5.0,
            listOf("Hic… qué rica esa birra, {n}", "¡Salud, {n}! Pero la próxima la paga usted", "Una más y me pongo a cantar, mae"),
        ),
        Actividad(
            "fumada", "🚬", "Una fumada", -8.0, 20.0, -5.0,
            listOf("Uy… qué relajado todo, {n}", "Jeje, ¿y esa risa, {n}?", "Me dio un hambre, mae… tráigame algo"),
        ),
        Actividad(
            "mejenga", "⚽", "Una mejenga", -8.0, 25.0, -10.0,
            listOf("¡Gol, {n}! ¡Qué golazo!", "Qué mejenga tan chiva, {n}", "Me quedé sin aire, jueputa. ¡Otra!"),
        ),
        Actividad(
            "karaoke", "🎤", "Karaoke", -3.0, 20.0, 0.0,
            listOf("¡Qué voz la mía, {n}!", "Ahora cante usted, {n}, no sea tímido", "Un bis, un bis, ¡dijeron los vecinos!"),
        ),
        Actividad(
            "bailar", "🕺", "Bailar un rato", -5.0, 20.0, -5.0,
            listOf("¡Ese meneíto, {n}!", "Pura vida y a bailar, mae", "Qué bien me muevo, ¿verdad, {n}?"),
        ),
        Actividad(
            "tacos", "🌮", "Tacos de medianoche", 20.0, 10.0, -5.0,
            listOf("¡Tacos, {n}! Usted sí me quiere", "Mmm, con todo y chile, {n}", "Dieta mañana, mae"),
        ),
    )

    fun porId(id: String): Actividad? = todas.firstOrNull { it.id == id }

    /** Cuántas actividades se han hecho hoy. */
    fun hoy(p: Partida, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): Int =
        if (p.actividades.dia == ContadorPasos.dia(ahoraMs, zona)) p.actividades.cuenta else 0

    fun aplicar(p: Partida, id: String, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): Partida {
        val actividad = porId(id) ?: return p
        val alDia = Juego.avanzar(p, ahoraMs)
        var m = alDia.mascota ?: return alDia
        if (m.muerta) return alDia
        val e = Especies.de(m.especie)
        val estabaDormida = m.duerme(ahoraMs)
        if (estabaDormida) m = m.copy(duermeHastaMs = 0L)
        m = m.con(Barra.HAMBRE, m.hambre + actividad.hambre)
            .con(Barra.FELICIDAD, m.felicidad + actividad.felicidad)
            .con(Barra.LIMPIEZA, m.limpieza + actividad.limpieza)
        val texto = (if (estabaDormida) Frases.DESPERTAR else "") +
            Juego.rellenar(Juego.elegirAlAzar(actividad.frases, ahoraMs), e, alDia.dueno, m.nombre)
        val dia = ContadorPasos.dia(ahoraMs, zona)
        val hoy = hoy(alDia, ahoraMs, zona)
        return alDia.copy(
            mascota = Juego.conReaccion(m, texto, ahoraMs),
            actividades = ActividadesDia(dia, hoy + 1, alDia.actividades.total + 1),
        )
    }
}
