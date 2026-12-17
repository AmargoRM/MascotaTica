package com.garua.mascotatica.game

import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

const val HORA_MS = 3_600_000L
const val DIA_MS = 24 * HORA_MS
const val PASO_MS = 30 * 60_000L
const val REACCION_MS = 60_000L

enum class Estado { DORMIDO, GRAVE, FELIZ, HAMBRE, ABURRIDO, SUCIO }

data class Mascota(
    val especie: EspecieId,
    val nombre: String?,
    val cambiosDeNombre: Int,
    val hambre: Double,
    val felicidad: Double,
    val limpieza: Double,
    val ultimaActualizacionMs: Long,
    val nacioMs: Long,
    val duermeHastaMs: Long,
    val reaccion: String?,
    val reaccionMs: Long,
    val muerta: Boolean,
    val murioMs: Long,
    /** Número del antojo (turno de 3 horas) que ya se le cumplió; -1 si ninguno. */
    val antojoCumplido: Long = -1L,
    /** Lo que cambió en la última acción, por ejemplo «🍛 +35  🚿 -3». Se ve junto a la reacción. */
    val cambio: String? = null,
) {
    fun valor(b: Barra): Double = when (b) {
        Barra.HAMBRE -> hambre
        Barra.FELICIDAD -> felicidad
        Barra.LIMPIEZA -> limpieza
    }

    fun con(b: Barra, v: Double): Mascota {
        val x = v.coerceIn(0.0, 100.0)
        return when (b) {
            Barra.HAMBRE -> copy(hambre = x)
            Barra.FELICIDAD -> copy(felicidad = x)
            Barra.LIMPIEZA -> copy(limpieza = x)
        }
    }

    fun duerme(ahoraMs: Long): Boolean = !muerta && ahoraMs < duermeHastaMs

    /** La barra más baja; en empate manda hambre, luego felicidad, luego limpieza. */
    fun barraMasBaja(): Barra = Barra.entries.minByOrNull { valor(it) }!!

    fun diasVividos(ahoraMs: Long): Int {
        val fin = if (muerta) murioMs else ahoraMs
        return max(0L, (fin - nacioMs) / DIA_MS).toInt()
    }

    companion object {
        fun nueva(especie: EspecieId, ahoraMs: Long) = Mascota(
            especie = especie, nombre = null, cambiosDeNombre = 0,
            hambre = 80.0, felicidad = 80.0, limpieza = 80.0,
            ultimaActualizacionMs = ahoraMs, nacioMs = ahoraMs, duermeHastaMs = 0L,
            reaccion = null, reaccionMs = 0L, muerta = false, murioMs = 0L,
        )
    }
}

data class Tumba(val nombre: String, val especie: EspecieId, val dias: Int)

/** Horario del dueño en que no se mandan avisos (por defecto de 10 p. m. a 6 a. m.). */
data class Ajustes(
    val sinAvisosDesde: Int = 22,
    val sinAvisosHasta: Int = 6,
    val permisoPedido: Boolean = false,
    /** El widget muestra las notas en lugar de la mascota. */
    val widgetEnNotas: Boolean = false,
    val metaPasos: Int = 6000,
)

data class Partida(
    val dueno: String? = null,
    val mascota: Mascota? = null,
    val cementerio: List<Tumba> = emptyList(),
    /** Especie de la última mascota muerta: el selector no la ofrece. */
    val ultimaMuerta: EspecieId? = null,
    val ajustes: Ajustes = Ajustes(),
    val ultimoAvisoMs: Long = 0L,
    /** Verdadero desde que la mascota muere hasta que se avisa o el dueño ve la lápida. */
    val avisarMuerte: Boolean = false,
    val notas: List<Nota> = emptyList(),
    val antojoAvisadoSlot: Long = -1L,
    val antojosHoy: Int = 0,
    val antojosDia: Long = -1L,
    val pasos: Pasos = Pasos(),
    val ultimaSacudidaMs: Long = 0L,
    val actividades: ActividadesDia = ActividadesDia(),
)

/** Un pendiente. hechaMs = 0 mientras no esté hecho; si no, la hora en que se marcó. */
data class Nota(val id: Long, val texto: String, val hechaMs: Long = 0L)

/** ¿Esta hora (0 a 23) está dentro de [desde, hasta)? Sirve para horarios que cruzan la medianoche. */
fun dentroDeHorario(desde: Int, hasta: Int, hora: Int): Boolean = when {
    desde == hasta -> false
    desde < hasta -> hora in desde until hasta
    else -> hora >= desde || hora < hasta
}

sealed interface ResultadoNombre {
    data class Bien(val partida: Partida) : ResultadoNombre
    data class Error(val mensaje: String) : ResultadoNombre
}

object Juego {

    // ---------- Tiempo ----------

    fun hora(ahoraMs: Long, zona: ZoneId): Int =
        Instant.ofEpochMilli(ahoraMs).atZone(zona).hour

    /** Fin del horario de sueño que está corriendo (o el próximo) a partir de ahora. */
    fun finDelSueño(e: Especie, ahoraMs: Long, zona: ZoneId): Long {
        val ahora = Instant.ofEpochMilli(ahoraMs).atZone(zona)
        var fin: ZonedDateTime = ahora.withHour(e.sueñoFin).withMinute(0).withSecond(0).withNano(0)
        if (!fin.toInstant().isAfter(ahora.toInstant())) fin = fin.plusDays(1)
        return fin.toInstant().toEpochMilli()
    }

    // ---------- Simulación ----------

    /**
     * Recalcula las barras desde la hora guardada, por tramos de 30 minutos.
     * Si las tres llegan a 0, la mascota muere.
     */
    fun simular(m: Mascota, ahoraMs: Long): Mascota {
        if (m.muerta || ahoraMs <= m.ultimaActualizacionMs) return m
        val e = Especies.de(m.especie)
        var h = m.hambre
        var f = m.felicidad
        var l = m.limpieza
        var t = m.ultimaActualizacionMs
        while (t < ahoraMs) {
            val paso = min(PASO_MS, ahoraMs - t)
            val durmiendo = t < m.duermeHastaMs
            val factorSueño = if (durmiendo) 0.3 else 1.0
            val ceros = listOf(h, f, l).count { it <= 0.0 }
            val factorCeros = when (ceros) {
                0 -> 1.0
                1 -> 1.5
                else -> 2.0
            }
            val horas = paso.toDouble() / HORA_MS
            val k = factorSueño * factorCeros * horas
            h = max(0.0, h - e.caidaHambre * k)
            f = max(0.0, f - e.caidaFelicidad * k)
            l = max(0.0, l - e.caidaLimpieza * k)
            t += paso
            if (h <= 0.0 && f <= 0.0 && l <= 0.0) {
                return m.copy(
                    hambre = 0.0, felicidad = 0.0, limpieza = 0.0,
                    ultimaActualizacionMs = t, muerta = true, murioMs = t,
                )
            }
        }
        return m.copy(hambre = h, felicidad = f, limpieza = l, ultimaActualizacionMs = ahoraMs)
    }

    /** Pasa el tiempo en toda la partida; si la mascota murió, la manda al cementerio. */
    fun avanzar(partida: Partida, ahoraMs: Long): Partida {
        val p = Notas.purgar(partida, ahoraMs)
        val m = p.mascota ?: return p
        if (m.muerta) return p
        val s = simular(m, ahoraMs)
        if (!s.muerta) return p.copy(mascota = s)
        val tumba = Tumba(s.nombre ?: "Sin nombre", s.especie, s.diasVividos(ahoraMs))
        return p.copy(
            mascota = s, cementerio = p.cementerio + tumba, ultimaMuerta = s.especie,
            avisarMuerte = true,
        )
    }

    /** Horas que le quedan antes de morir, según la misma simulación. Null si no se va a morir en 2 semanas. */
    fun horasParaMorir(m: Mascota, ahoraMs: Long): Int? {
        if (m.muerta) return 0
        var s = simular(m, ahoraMs)
        var t = ahoraMs
        val limite = ahoraMs + 14 * DIA_MS
        while (!s.muerta && t < limite) {
            t += PASO_MS
            s = simular(s, t)
        }
        if (!s.muerta) return null
        return max(1, ceil((s.murioMs - ahoraMs).toDouble() / HORA_MS).toInt())
    }

    // ---------- Estado de ánimo ----------

    fun estado(m: Mascota, ahoraMs: Long): Estado {
        if (m.duerme(ahoraMs)) return Estado.DORMIDO
        val minimo = Barra.entries.minOf { m.valor(it) }
        if (minimo < 15) return Estado.GRAVE
        if (minimo >= 40) return Estado.FELIZ
        return when (m.barraMasBaja()) {
            Barra.HAMBRE -> Estado.HAMBRE
            Barra.FELICIDAD -> Estado.ABURRIDO
            Barra.LIMPIEZA -> Estado.SUCIO
        }
    }

    fun palabraDeEstado(e: Especie, s: Estado): String = when (s) {
        Estado.DORMIDO -> if (e.femenino) "Dormida" else "Dormido"
        Estado.GRAVE -> "¡Grave!"
        Estado.FELIZ -> "Feliz"
        Estado.HAMBRE -> "Con hambre"
        Estado.ABURRIDO -> if (e.femenino) "Aburrida" else "Aburrido"
        Estado.SUCIO -> e.nombreSucio
    }

    /** Barra que más le falta (la más baja). */
    fun masNecesita(m: Mascota): Barra = m.barraMasBaja()

    /** Aviso rojo: «⚠️ Se muere en X h» o «⚠️ Le falta comida». Null si todo va bien. */
    fun alerta(m: Mascota, ahoraMs: Long): String? {
        if (m.muerta) return null
        val e = Especies.de(m.especie)
        val b = m.barraMasBaja()
        val v = m.valor(b)
        if (v < 15) {
            val h = horasParaMorir(m, ahoraMs)
            return if (h != null) "⚠️ Se muere en $h h" else "⚠️ Le falta ${e.faltaDe(b)}"
        }
        if (v < 25) return "⚠️ Le falta ${e.faltaDe(b)}"
        return null
    }

    // ---------- Frases ----------

    fun rellenar(
        texto: String, e: Especie, dueno: String?, nombreMascota: String?,
        pasos: Int? = null, x: String? = null,
    ): String = texto
        .replace("{n}", dueno ?: "mae")
        .replace("{c}", e.palabraComida)
        .replace("{o}", if (e.femenino) "a" else "o")
        .replace("{p}", pasos?.let { "%,d".format(java.util.Locale.US, it).replace(',', '.') } ?: "0")
        .replace("{x}", x ?: "eso")
        .replace("{f}", nombreMascota ?: "Sin nombre")

    internal fun elegir(lista: List<String>, ahoraMs: Long, semilla: Int): String {
        // La frase cambia cada media hora (cuando corre la tarea periódica).
        val turno = (ahoraMs / PASO_MS).toInt()
        return lista[Math.floorMod(turno + semilla * 7 + lista.size, lista.size)]
    }

    /** Para reacciones: una frase distinta cada vez que se toca. */
    internal fun elegirAlAzar(lista: List<String>, ahoraMs: Long): String =
        lista[Math.floorMod((ahoraMs / 1000).toInt(), lista.size)]

    fun reaccionActiva(m: Mascota, ahoraMs: Long): Boolean =
        m.reaccion != null && ahoraMs - m.reaccionMs < REACCION_MS

    /** La cara que se dibuja: justo después de una acción buena, la mascota se ve contenta. */
    fun estadoVisual(m: Mascota, ahoraMs: Long): Estado {
        val e = estado(m, ahoraMs)
        return if (reaccionActiva(m, ahoraMs) && (e == Estado.HAMBRE || e == Estado.ABURRIDO || e == Estado.SUCIO)) Estado.FELIZ else e
    }

    /** Anota en la mascota lo que cambió entre [antes] y [despues], para mostrarlo grande. */
    fun conResumen(antes: Partida, despues: Partida): Partida {
        val a = antes.mascota ?: return despues
        val d = despues.mascota ?: return despues
        if (d.muerta || a.especie != d.especie) return despues
        val e = Especies.de(d.especie)
        fun parte(emoji: String, x: Double, y: Double): String? {
            val delta = Math.round(y - x).toInt()
            return if (delta == 0) null else "$emoji ${if (delta > 0) "+" else ""}$delta"
        }
        val texto = listOfNotNull(
            parte(e.comida.emoji, a.hambre, d.hambre),
            parte(e.felicidad.emoji, a.felicidad, d.felicidad),
            parte(e.limpieza.emoji, a.limpieza, d.limpieza),
        ).joinToString("   ")
        return despues.copy(mascota = d.copy(cambio = texto.ifEmpty { null }))
    }

    /**
     * La frase de ahora. Prioridad: reacción reciente, pedir nombres, dormida,
     * se está muriendo, queja fuerte, regaño de pasos, queja, antojo, frase normal.
     */
    fun frase(p: Partida, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): String {
        val m = p.mascota ?: return ""
        val e = Especies.de(m.especie)
        val pasosHoy = ContadorPasos.hoy(p, ahoraMs, zona)
        fun r(t: String) = rellenar(t, e, p.dueno, m.nombre, pasos = pasosHoy)

        if (m.reaccion != null && ahoraMs - m.reaccionMs < REACCION_MS) return m.reaccion
        if (p.dueno == null) return r(Frases.PEDIR_DUENO)
        if (m.nombre == null) return r(elegir(Frases.pedirNombreMascota, ahoraMs, 1))
        val estado = estado(m, ahoraMs)
        val semilla = m.especie.ordinal
        if (estado == Estado.DORMIDO) return r(elegir(Frases.normal(m.especie, estado), ahoraMs, semilla))

        val b = m.barraMasBaja()
        val minimo = m.valor(b)
        if (minimo < 15) return r(elegir(Frases.muriendose, ahoraMs, semilla))
        if (minimo < 20) return r(elegir(Frases.queja(b, fuerte = true), ahoraMs, semilla))
        if (pasosHoy != null) {
            val meta = p.ajustes.metaPasos
            if (ContadorPasos.elogioVigente(p, ahoraMs, zona)) return r(elegir(Frases.pasosMeta, ahoraMs, semilla))
            if (ContadorPasos.debeRegañar(pasosHoy, meta, hora(ahoraMs, zona))) {
                return r(elegir(Frases.pasosPocos, ahoraMs, semilla))
            }
        }
        if (minimo < 40) return r(elegir(Frases.queja(b, fuerte = false), ahoraMs, semilla))
        val antojo = antojoPendiente(m, ahoraMs)
        if (antojo != null) return r("Tengo antojo de ${antojo.texto}, {n}")
        return r(elegir(Frases.normal(m.especie, estado), ahoraMs, semilla))
    }

    /** El antojo de ahora, o null si ya se le cumplió o está dormida. */
    fun antojoPendiente(m: Mascota, ahoraMs: Long): Antojo? {
        if (m.muerta || m.duerme(ahoraMs)) return null
        if (m.antojoCumplido == Antojos.turno(ahoraMs)) return null
        return Antojos.actual(m.especie, ahoraMs)
    }

    fun alternarPestanaDelWidget(p: Partida): Partida =
        p.copy(ajustes = p.ajustes.copy(widgetEnNotas = !p.ajustes.widgetEnNotas))

    // ---------- Acciones ----------

    fun mensajeDeMuerte(p: Partida): String {
        val m = p.mascota ?: return ""
        return rellenar(Frases.MUERTE, Especies.de(m.especie), p.dueno, m.nombre)
    }

    internal fun conReaccion(m: Mascota, texto: String, ahoraMs: Long) =
        m.copy(reaccion = texto, reaccionMs = ahoraMs, cambio = null)

    /**
     * Botón de cuidado de comida, felicidad o limpieza.
     */
    fun cuidar(p: Partida, barra: Barra, ahoraMs: Long): Partida {
        val avanzada = avanzar(p, ahoraMs)
        var m = avanzada.mascota ?: return avanzada
        if (m.muerta) return avanzada
        val e = Especies.de(m.especie)
        val estabaDormida = m.duerme(ahoraMs)
        if (estabaDormida) m = m.copy(duermeHastaMs = 0L)
        val prefijo = if (estabaDormida) Frases.DESPERTAR else ""
        val semilla = (ahoraMs / 1000).toInt()

        val texto: String
        if (m.valor(barra) >= 95) {
            // Darle de más: no sube nada, se queja y otra barra baja 5.
            val castigada = when (barra) {
                Barra.HAMBRE -> Barra.FELICIDAD
                Barra.FELICIDAD -> Barra.HAMBRE
                Barra.LIMPIEZA -> Barra.FELICIDAD
            }
            m = m.con(castigada, m.valor(castigada) - 5)
            texto = elegirAlAzar(Frases.deMas(barra), ahoraMs)
        } else {
            m = m.con(barra, m.valor(barra) + 35)
            if (barra == Barra.FELICIDAD) {
                m = m.con(Barra.HAMBRE, m.hambre - 3).con(Barra.LIMPIEZA, m.limpieza - 3)
            }
            val re = Frases.reacciones(m.especie)
            texto = when (barra) {
                Barra.HAMBRE -> re.comida
                Barra.FELICIDAD -> re.felicidad
                Barra.LIMPIEZA -> re.limpieza
            }
        }
        val dicha = prefijo + rellenar(texto, e, avanzada.dueno, m.nombre)
        return avanzada.copy(mascota = conReaccion(m, dicha, ahoraMs))
    }

    /** Botón de dormir: solo funciona dentro del horario de la especie. */
    fun dormir(p: Partida, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): Partida {
        val avanzada = avanzar(p, ahoraMs)
        val m = avanzada.mascota ?: return avanzada
        if (m.muerta) return avanzada
        val e = Especies.de(m.especie)
        val re = Frases.reacciones(m.especie)
        if (!e.enHorarioDeSueño(hora(ahoraMs, zona))) {
            val t = rellenar(re.fuera, e, avanzada.dueno, m.nombre)
            return avanzada.copy(mascota = conReaccion(m, t, ahoraMs))
        }
        if (m.duerme(ahoraMs)) return avanzada
        val t = rellenar(re.dormir, e, avanzada.dueno, m.nombre)
        val dormida = m.copy(duermeHastaMs = finDelSueño(e, ahoraMs, zona))
        return avanzada.copy(mascota = conReaccion(dormida, t, ahoraMs))
    }

    // ---------- Notas con comentario de la mascota ----------

    fun notaAgregada(p: Partida, texto: String, ahoraMs: Long): Partida {
        val alDia = avanzar(p, ahoraMs)
        val conNota = Notas.agregar(alDia, texto)
        if (conNota.notas.size == alDia.notas.size) return conNota
        val m = conNota.mascota?.takeIf { !it.muerta } ?: return conNota
        val t = rellenar(elegirAlAzar(Frases.notaNueva, ahoraMs), Especies.de(m.especie), conNota.dueno, m.nombre)
        return conNota.copy(mascota = conReaccion(m, t, ahoraMs))
    }

    /** Marca o desmarca una nota; si queda hecha, la mascota lo celebra. */
    fun notaAlternada(p: Partida, id: Long, ahoraMs: Long): Partida {
        val alDia = avanzar(p, ahoraMs)
        val antes = alDia.notas.firstOrNull { it.id == id } ?: return alDia
        val nueva = Notas.alternar(alDia, id, ahoraMs)
        val m = nueva.mascota?.takeIf { !it.muerta } ?: return nueva
        if (antes.hechaMs != 0L) return nueva
        val t = rellenar(elegirAlAzar(Frases.notaHecha, ahoraMs), Especies.de(m.especie), nueva.dueno, m.nombre)
        return nueva.copy(mascota = conReaccion(m, t, ahoraMs))
    }

    /** Lo que dice la mascota en la pestaña de notas. */
    fun fraseDeNotas(p: Partida, ahoraMs: Long): String {
        val m = p.mascota?.takeIf { !it.muerta } ?: return ""
        val e = Especies.de(m.especie)
        if (reaccionActiva(m, ahoraMs)) return m.reaccion!!
        val pendientes = p.notas.count { it.hechaMs == 0L }
        val plantilla = if (pendientes == 0) elegir(Frases.notasVacias, ahoraMs, 0)
        else elegir(Frases.notasPendientes, ahoraMs, 0).replace("{k}", pendientes.toString())
        return rellenar(plantilla, e, p.dueno, m.nombre)
    }

    // ---------- Selección de mascota ----------

    fun especiesParaElegir(p: Partida): List<Especie> =
        Especies.todas.filter { it.id != p.ultimaMuerta }

    fun elegirMascota(p: Partida, id: EspecieId, ahoraMs: Long): Partida {
        if (p.mascota != null && !p.mascota.muerta) return p
        if (id == p.ultimaMuerta) return p
        return p.copy(mascota = Mascota.nueva(id, ahoraMs), avisarMuerte = false)
    }

    /** Después de una muerte: borra la mascota muerta y deja elegir otra. */
    fun otraMascota(p: Partida): Partida =
        if (p.mascota?.muerta == true) p.copy(mascota = null) else p

    /** El dueño ya vio la lápida: no hace falta mandarle el aviso de muerte. */
    fun muerteVista(p: Partida): Partida = if (p.avisarMuerte) p.copy(avisarMuerte = false) else p

    fun guardarAjustes(p: Partida, desde: Int, hasta: Int, meta: Int = p.ajustes.metaPasos): Partida =
        p.copy(
            ajustes = p.ajustes.copy(
                sinAvisosDesde = desde.coerceIn(0, 23), sinAvisosHasta = hasta.coerceIn(0, 23),
                metaPasos = meta.coerceIn(ContadorPasos.META_MINIMA, ContadorPasos.META_MAXIMA),
            ),
        )

    fun permisoPedido(p: Partida): Partida =
        if (p.ajustes.permisoPedido) p else p.copy(ajustes = p.ajustes.copy(permisoPedido = true))

    // ---------- Nombres ----------

    const val MENSAJE_NOMBRE_INVALIDO = "El nombre tiene que tener de 1 a 18 letras"
    const val MAX_CAMBIOS_NOMBRE = 2

    private val soloLetras = Regex("^\\p{L}[\\p{L} ]*$")

    fun nombreValido(s: String): Boolean {
        val t = s.trim()
        return t.length in 1..18 && soloLetras.matches(t)
    }

    private fun limpiar(s: String): String =
        Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase()

    /** Guarda el nombre del dueño (cuando quiera) y el de la mascota (máximo 2 cambios). */
    fun guardarNombres(p: Partida, dueno: String, mascota: String, ahoraMs: Long): ResultadoNombre {
        var r = p
        val d = dueno.trim()
        if (d.isNotEmpty() || p.dueno == null) {
            if (!nombreValido(d)) return ResultadoNombre.Error(MENSAJE_NOMBRE_INVALIDO)
            r = r.copy(dueno = d)
        }
        val m = r.mascota
        val nuevo = mascota.trim()
        if (m != null && !m.muerta && nuevo.isNotEmpty() && nuevo != m.nombre) {
            val e = Especies.de(m.especie)
            if (!nombreValido(nuevo)) return ResultadoNombre.Error(MENSAJE_NOMBRE_INVALIDO)
            if (m.nombre != null && m.cambiosDeNombre >= MAX_CAMBIOS_NOMBRE) {
                return ResultadoNombre.Error(rellenar(Frases.LIMITE_NOMBRE, e, r.dueno, m.nombre))
            }
            val muerto = r.cementerio.firstOrNull { limpiar(it.nombre) == limpiar(nuevo) }
            if (muerto != null) {
                return ResultadoNombre.Error(rellenar(Frases.NOMBRE_DE_MUERTO, e, r.dueno, muerto.nombre))
            }
            val cambios = if (m.nombre == null) 0 else m.cambiosDeNombre + 1
            val renombrada = m.copy(nombre = nuevo, cambiosDeNombre = cambios)
            val dicha = rellenar(Frases.NOMBRE_NUEVO, e, r.dueno, nuevo)
            r = r.copy(mascota = conReaccion(renombrada, dicha, ahoraMs))
        }
        return ResultadoNombre.Bien(r)
    }
}
