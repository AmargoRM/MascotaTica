package com.garua.mascotatica.game

import kotlin.math.floor

/** Efectos de sacudir el teléfono y del modo «Saltos». Sin nada de Android. */
object Movimiento {
    const val PAUSA_ENTRE_SACUDIDAS_MS = 60_000L
    const val FELICIDAD_POR_SACUDIDA = 10.0
    const val DURACION_SALTOS_MS = 60_000L
    const val SALTOS_POR_GRUPO = 10
    const val FELICIDAD_POR_GRUPO = 5.0
    const val HAMBRE_POR_GRUPO = 3.0
    const val POCOS_SALTOS = "Muy pocos saltos, {n}. Con 10 ya cuenta"

    /** Sacudir cuenta como jugar: sube 10 de felicidad, con una pausa de 1 minuto entre sacudidas. */
    fun sacudir(p: Partida, ahoraMs: Long): Partida {
        val alDia = Juego.avanzar(p, ahoraMs)
        var m = alDia.mascota ?: return alDia
        if (m.muerta) return alDia
        if (ahoraMs - alDia.ultimaSacudidaMs < PAUSA_ENTRE_SACUDIDAS_MS) return alDia
        val estabaDormida = m.duerme(ahoraMs)
        if (estabaDormida) m = m.copy(duermeHastaMs = 0L)
        m = m.con(Barra.FELICIDAD, m.felicidad + FELICIDAD_POR_SACUDIDA)
        val texto = (if (estabaDormida) Frases.DESPERTAR else "") +
            Juego.rellenar(Frases.reacciones(m.especie).felicidad, Especies.de(m.especie), alDia.dueno, m.nombre)
        return alDia.copy(mascota = Juego.conReaccion(m, texto, ahoraMs), ultimaSacudidaMs = ahoraMs)
    }

    /** Cada 10 saltos suben 5 de felicidad y bajan 3 de hambre. La mascota reacciona al final. */
    fun terminarSaltos(p: Partida, saltos: Int, ahoraMs: Long): Partida {
        val alDia = Juego.avanzar(p, ahoraMs)
        var m = alDia.mascota ?: return alDia
        if (m.muerta) return alDia
        val e = Especies.de(m.especie)
        val grupos = floor(saltos.coerceAtLeast(0).toDouble() / SALTOS_POR_GRUPO).toInt()
        val estabaDormida = m.duerme(ahoraMs)
        if (estabaDormida) m = m.copy(duermeHastaMs = 0L)
        m = m.con(Barra.FELICIDAD, m.felicidad + FELICIDAD_POR_GRUPO * grupos)
            .con(Barra.HAMBRE, m.hambre - HAMBRE_POR_GRUPO * grupos)
        val plantilla = if (grupos > 0) Frases.reacciones(m.especie).felicidad else POCOS_SALTOS
        val texto = (if (estabaDormida) Frases.DESPERTAR else "") + Juego.rellenar(plantilla, e, alDia.dueno, m.nombre)
        return alDia.copy(mascota = Juego.conReaccion(m, texto, ahoraMs))
    }
}

/**
 * Detecta una sacudida: 3 golpes fuertes seguidos en menos de 1 segundo.
 * Recibe la hora (ms) y la fuerza total medida por el acelerómetro, en g (reposo ≈ 1).
 */
class DetectorSacudida(
    private val umbralG: Double = 2.5,
    private val ventanaMs: Long = 1_000,
    private val golpesNecesarios: Int = 3,
    private val separacionMs: Long = 120,
) {
    private val golpes = ArrayDeque<Long>()

    /** Devuelve true cuando se completa una sacudida. */
    fun muestra(tMs: Long, g: Double): Boolean {
        if (g < umbralG) return false
        if (golpes.isNotEmpty() && tMs - golpes.last() < separacionMs) return false
        golpes.addLast(tMs)
        while (golpes.isNotEmpty() && tMs - golpes.first() > ventanaMs) golpes.removeFirst()
        if (golpes.size >= golpesNecesarios) {
            golpes.clear()
            return true
        }
        return false
    }
}

/** Cuenta saltos: un golpe fuerte cuenta como uno, y no se cuenta otro por un ratito. */
class DetectorSaltos(
    private val umbralG: Double = 2.0,
    private val pausaMs: Long = 400,
) {
    var total = 0
        private set
    private var ultimo = Long.MIN_VALUE / 2

    /** Devuelve true si esta muestra fue un salto nuevo. */
    fun muestra(tMs: Long, g: Double): Boolean {
        if (g < umbralG || tMs - ultimo < pausaMs) return false
        ultimo = tMs
        total++
        return true
    }
}
