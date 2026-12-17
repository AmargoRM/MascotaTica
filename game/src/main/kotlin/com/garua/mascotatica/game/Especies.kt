package com.garua.mascotatica.game

enum class EspecieId { PEREZOSO, ZOPILOTE, GATA, RANA }

enum class Barra { HAMBRE, FELICIDAD, LIMPIEZA }

/** Un botón de cuidado: emoji y texto. */
data class Boton(val emoji: String, val texto: String)

data class Especie(
    val id: EspecieId,
    val nombre: String,
    val femenino: Boolean,
    val fraseSelector: String,
    val nombreBarraLimpieza: String,
    val caidaHambre: Double,
    val caidaFelicidad: Double,
    val caidaLimpieza: Double,
    val sueñoInicio: Int,
    val sueñoFin: Int,
    val comida: Boton,
    val felicidad: Boton,
    val limpieza: Boton,
    val dormir: Boton,
    val palabraComida: String,
    val colorTema: Long,
    val nombreSucio: String,
) {
    fun caida(b: Barra): Double = when (b) {
        Barra.HAMBRE -> caidaHambre
        Barra.FELICIDAD -> caidaFelicidad
        Barra.LIMPIEZA -> caidaLimpieza
    }

    fun nombreBarra(b: Barra): String = when (b) {
        Barra.HAMBRE -> "Hambre"
        Barra.FELICIDAD -> "Felicidad"
        Barra.LIMPIEZA -> nombreBarraLimpieza
    }

    /** Lo que se dice en el aviso rojo: «Le falta comida / felicidad / limpieza». */
    fun faltaDe(b: Barra): String = when (b) {
        Barra.HAMBRE -> "comida"
        Barra.FELICIDAD -> "felicidad"
        Barra.LIMPIEZA -> nombreBarraLimpieza.lowercase()
    }

    fun boton(b: Barra): Boton = when (b) {
        Barra.HAMBRE -> comida
        Barra.FELICIDAD -> felicidad
        Barra.LIMPIEZA -> limpieza
    }

    /** ¿Esta hora (0 a 23) cae dentro del horario de sueño de la especie? */
    fun enHorarioDeSueño(hora: Int): Boolean =
        if (sueñoInicio < sueñoFin) hora in sueñoInicio until sueñoFin
        else hora >= sueñoInicio || hora < sueñoFin
}

object Especies {
    val perezoso = Especie(
        id = EspecieId.PEREZOSO, nombre = "Perezoso", femenino = false,
        fraseSelector = "Gallo pinto y siesta", nombreBarraLimpieza = "Limpieza",
        caidaHambre = 5.0, caidaFelicidad = 5.0, caidaLimpieza = 5.0,
        sueñoInicio = 22, sueñoFin = 6,
        comida = Boton("🍛", "Gallo pinto"), felicidad = Boton("🌿", "Pasear"),
        limpieza = Boton("🚿", "Bañar"), dormir = Boton("💤", "A dormir"),
        palabraComida = "gallo pinto", colorTema = 0xFF9C7A55, nombreSucio = "Sucio",
    )
    val zopilote = Especie(
        id = EspecieId.ZOPILOTE, nombre = "Zopilote", femenino = false,
        fraseSelector = "Come de todo", nombreBarraLimpieza = "Limpieza",
        caidaHambre = 6.0, caidaFelicidad = 4.0, caidaLimpieza = 2.0,
        sueñoInicio = 19, sueñoFin = 5,
        comida = Boton("🍗", "Pollo frito"), felicidad = Boton("🪶", "Volar"),
        limpieza = Boton("💦", "Charco"), dormir = Boton("💤", "A dormir"),
        palabraComida = "pollito", colorTema = 0xFF555555, nombreSucio = "Sucio",
    )
    val gata = Especie(
        id = EspecieId.GATA, nombre = "Gata", femenino = true,
        fraseSelector = "Siesta de tarde", nombreBarraLimpieza = "Limpieza",
        caidaHambre = 5.0, caidaFelicidad = 6.0, caidaLimpieza = 3.0,
        sueñoInicio = 13, sueñoFin = 17,
        comida = Boton("🐟", "Atún"), felicidad = Boton("🧶", "Jugar"),
        limpieza = Boton("✨", "Peinar"), dormir = Boton("💤", "Siesta"),
        palabraComida = "atún", colorTema = 0xFFD9862F, nombreSucio = "Sucia",
    )
    val rana = Especie(
        id = EspecieId.RANA, nombre = "Rana", femenino = true,
        fraseSelector = "Vive de noche", nombreBarraLimpieza = "Humedad",
        caidaHambre = 4.0, caidaFelicidad = 4.0, caidaLimpieza = 7.0,
        sueñoInicio = 7, sueñoFin = 17,
        comida = Boton("🪰", "Moscas"), felicidad = Boton("🐸", "Brincar"),
        limpieza = Boton("💧", "Mojar"), dormir = Boton("💤", "A dormir"),
        palabraComida = "moscas", colorTema = 0xFF3E9E2C, nombreSucio = "Reseca",
    )

    val todas: List<Especie> = listOf(perezoso, zopilote, gata, rana)

    fun de(id: EspecieId): Especie = todas.first { it.id == id }
}
