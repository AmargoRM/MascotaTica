package com.garua.mascotatica.game

import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

data class DiaPasos(val dia: Long, val pasos: Int)

data class Pasos(
    val historial: List<DiaPasos> = emptyList(),
    /** Día en que se cuentan los miles ya premiados. */
    val premiosDia: Long = -1L,
    val milesPremiados: Int = 0,
    val reganoAvisadoDia: Long = -1L,
    val metaAvisadaDia: Long = -1L,
    /** Hora en que se alcanzó la meta hoy (0 si no). */
    val metaLogradaMs: Long = 0L,
)

/** Pasos del día, premio de felicidad, regaño y elogio. Sin nada de Android. */
object ContadorPasos {
    const val META_POR_DEFECTO = 6000
    const val META_MINIMA = 1000
    const val META_MAXIMA = 50_000
    const val FELICIDAD_POR_MIL = 8.0
    const val MAX_MILES_POR_DIA = 5          // 5 × 8 = 40 puntos por día
    const val HORA_DEL_REGANO = 14
    const val FRACCION_DEL_REGANO = 0.4
    private const val DIAS_GUARDADOS = 14

    fun dia(ahoraMs: Long, zona: ZoneId): Long =
        Instant.ofEpochMilli(ahoraMs).atZone(zona).toLocalDate().toEpochDay()

    /** Pasos de hoy, o null si todavía no se ha podido leer ninguna fuente. */
    fun hoy(p: Partida, ahoraMs: Long, zona: ZoneId): Int? {
        val d = dia(ahoraMs, zona)
        return p.pasos.historial.firstOrNull { it.dia == d }?.pasos
    }

    /** Los últimos 7 días, del más viejo al de hoy (0 donde no hay dato). */
    fun ultimos7(p: Partida, ahoraMs: Long, zona: ZoneId): List<DiaPasos> {
        val d = dia(ahoraMs, zona)
        return (6 downTo 0).map { atras ->
            DiaPasos(d - atras, p.pasos.historial.firstOrNull { it.dia == d - atras }?.pasos ?: 0)
        }
    }

    fun debeRegañar(pasos: Int, meta: Int, hora: Int): Boolean =
        hora >= HORA_DEL_REGANO && pasos < meta * FRACCION_DEL_REGANO

    /** El elogio por llegar a la meta se oye durante la hora siguiente. */
    fun elogioVigente(p: Partida, ahoraMs: Long, zona: ZoneId): Boolean {
        val hoy = hoy(p, ahoraMs, zona) ?: return false
        val logro = p.pasos.metaLogradaMs
        return hoy >= p.ajustes.metaPasos && logro != 0L &&
            dia(logro, zona) == dia(ahoraMs, zona) && ahoraMs - logro < HORA_MS
    }

    /**
     * Anota los pasos leídos. [historial] trae los días anteriores si la fuente los conoce.
     * Cada 1.000 pasos nuevos suben 8 de felicidad, hasta 40 por día.
     */
    fun registrar(
        p: Partida, pasosHoy: Int, historial: Map<Long, Int>, ahoraMs: Long,
        zona: ZoneId = ZoneId.systemDefault(),
    ): Partida {
        val alDia = Juego.avanzar(p, ahoraMs)
        val hoy = dia(ahoraMs, zona)
        val mapa = alDia.pasos.historial.associate { it.dia to it.pasos }.toMutableMap()
        for ((d, v) in historial) mapa[d] = max(mapa[d] ?: 0, v)
        mapa[hoy] = max(mapa[hoy] ?: 0, pasosHoy)
        val total = mapa.getValue(hoy)

        var pasos = alDia.pasos.copy(
            historial = mapa.filterKeys { it > hoy - DIAS_GUARDADOS }.entries.sortedBy { it.key }
                .map { DiaPasos(it.key, it.value) },
        )
        var miles = pasos.milesPremiados
        if (pasos.premiosDia != hoy) { pasos = pasos.copy(premiosDia = hoy); miles = 0 }
        val objetivo = min(total / 1000, MAX_MILES_POR_DIA)
        val nuevos = objetivo - miles
        var mascota = alDia.mascota
        if (nuevos > 0) {
            miles = objetivo
            if (mascota != null && !mascota.muerta) {
                mascota = mascota.con(Barra.FELICIDAD, mascota.felicidad + FELICIDAD_POR_MIL * nuevos)
            }
        }
        pasos = pasos.copy(milesPremiados = miles)
        val yaLogrado = pasos.metaLogradaMs != 0L && dia(pasos.metaLogradaMs, zona) == hoy
        if (total >= alDia.ajustes.metaPasos && !yaLogrado) pasos = pasos.copy(metaLogradaMs = ahoraMs)
        return alDia.copy(mascota = mascota, pasos = pasos)
    }
}
