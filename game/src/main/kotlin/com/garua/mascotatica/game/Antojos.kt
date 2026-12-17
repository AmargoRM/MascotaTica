package com.garua.mascotatica.game

/** Un antojo: lo que dice la mascota y la palabra clave que lo cumple. */
data class Antojo(val texto: String, val clave: String)

object Antojos {
    const val DURACION_MS = 3 * HORA_MS

    private val porEspecie: Map<EspecieId, List<Antojo>> = mapOf(
        EspecieId.PEREZOSO to listOf(
            Antojo("un vigorón", "vigoron"), Antojo("un chifrijo", "chifrijo"),
            Antojo("una mejenga", "mejenga"), Antojo("ir a la playa", "playa"),
            Antojo("un baño de río", "rio"),
        ),
        EspecieId.ZOPILOTE to listOf(
            Antojo("un chicharrón", "chicharron"), Antojo("volar sobre el estadio", "estadio"),
            Antojo("hurgar en la basura", "basura"), Antojo("un muslo de pollo", "muslo"),
            Antojo("un charco con lodo", "charco"),
        ),
        EspecieId.GATA to listOf(
            Antojo("una caja nueva", "caja"), Antojo("un ratón", "raton"),
            Antojo("leche tibia", "leche"), Antojo("solcito en la ventana", "ventana"),
            Antojo("que le rasquen la panza", "panza"),
        ),
        EspecieId.RANA to listOf(
            Antojo("un zancudo gordo", "zancudo"), Antojo("un aguacero", "aguacero"),
            Antojo("cantar toda la noche", "cantar"), Antojo("una hoja grande", "hoja"),
            Antojo("brincar en un charco", "brincar"),
        ),
    )

    /** Número del turno de 3 horas en que estamos. */
    fun turno(ahoraMs: Long): Long = ahoraMs / DURACION_MS

    /** Uno distinto cada 3 horas, en el orden de la lista. */
    fun actual(especie: EspecieId, ahoraMs: Long): Antojo {
        val lista = porEspecie.getValue(especie)
        return lista[Math.floorMod(turno(ahoraMs), lista.size.toLong()).toInt()]
    }
}
