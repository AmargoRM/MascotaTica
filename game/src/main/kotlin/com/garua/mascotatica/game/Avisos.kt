package com.garua.mascotatica.game

import java.time.ZoneId

enum class TipoAviso { MUERTE, URGENCIA, ALERTA, PASOS_POCOS, PASOS_META, ANTOJO }

data class Aviso(val tipo: TipoAviso, val titulo: String, val texto: String)

/** Decide qué aviso (si alguno) hay que mandar ahora. No usa nada de Android. */
object Avisos {
    const val ENTRE_AVISOS_MS = 2 * HORA_MS

    fun enSilencio(p: Partida, ahoraMs: Long, zona: ZoneId): Boolean =
        dentroDeHorario(p.ajustes.sinAvisosDesde, p.ajustes.sinAvisosHasta, Juego.hora(ahoraMs, zona))

    fun decidir(p: Partida, ahoraMs: Long, zona: ZoneId): Aviso? {
        val m = p.mascota ?: return null
        if (enSilencio(p, ahoraMs, zona)) return null
        val e = Especies.de(m.especie)
        val nombre = m.nombre ?: "Tu mascota"
        val dueno = p.dueno ?: "mae"

        // La muerte no cuenta para el límite de un aviso cada 2 horas.
        if (m.muerta) {
            return if (p.avisarMuerte) Aviso(TipoAviso.MUERTE, "Mascotica", "$nombre se murió de abandono") else null
        }
        if (ahoraMs - p.ultimoAvisoMs < ENTRE_AVISOS_MS) return null

        val barra = m.barraMasBaja()
        val valor = m.valor(barra)
        if (valor < 15) {
            val horas = Juego.horasParaMorir(m, ahoraMs)
            val texto = if (horas != null) "⚠️ $nombre se muere en $horas h, $dueno" else "⚠️ $nombre está grave, $dueno"
            return Aviso(TipoAviso.URGENCIA, "¡Urgente!", texto)
        }
        if (valor < 25) {
            val que = when (barra) {
                Barra.HAMBRE -> "tiene hambre"
                Barra.FELICIDAD -> if (e.femenino) "está aburrida" else "está aburrido"
                Barra.LIMPIEZA -> "está ${e.nombreSucio.lowercase()}"
            }
            return Aviso(TipoAviso.ALERTA, "Mascotica", "⚠️ $nombre $que, $dueno")
        }

        // Pasos: un regaño y un elogio por día, como máximo.
        val pasosHoy = ContadorPasos.hoy(p, ahoraMs, zona)
        if (pasosHoy != null) {
            val dia = diaLocal(ahoraMs, zona)
            val meta = p.ajustes.metaPasos
            if (pasosHoy >= meta && p.pasos.metaAvisadaDia != dia) {
                val t = Juego.rellenar(Frases.pasosMeta[0], e, p.dueno, m.nombre, pasos = pasosHoy)
                return Aviso(TipoAviso.PASOS_META, "¡Meta cumplida!", t)
            }
            if (ContadorPasos.debeRegañar(pasosHoy, meta, Juego.hora(ahoraMs, zona)) && p.pasos.reganoAvisadoDia != dia) {
                val t = Juego.rellenar(Frases.pasosPocos[0], e, p.dueno, m.nombre, pasos = pasosHoy)
                return Aviso(TipoAviso.PASOS_POCOS, "Mascotica", t)
            }
        }

        // Antojo nuevo: máximo 2 avisos al día.
        val turno = Antojos.turno(ahoraMs)
        if (!m.duerme(ahoraMs) && m.antojoCumplido != turno && p.antojoAvisadoSlot != turno) {
            val hoy = if (p.antojosDia == diaLocal(ahoraMs, zona)) p.antojosHoy else 0
            if (hoy < MAX_ANTOJOS_POR_DIA) {
                val a = Antojos.actual(m.especie, ahoraMs)
                return Aviso(TipoAviso.ANTOJO, "Mascotica", "$nombre tiene antojo de ${a.texto}, $dueno")
            }
        }
        return null
    }

    const val MAX_ANTOJOS_POR_DIA = 2

    private fun diaLocal(ahoraMs: Long, zona: ZoneId): Long =
        java.time.Instant.ofEpochMilli(ahoraMs).atZone(zona).toLocalDate().toEpochDay()

    /** Anota en la partida que el aviso salió. */
    fun registrar(p: Partida, aviso: Aviso, ahoraMs: Long, zona: ZoneId = ZoneId.systemDefault()): Partida =
        when (aviso.tipo) {
            TipoAviso.MUERTE -> p.copy(avisarMuerte = false)
            TipoAviso.ANTOJO -> {
                val dia = diaLocal(ahoraMs, zona)
                val hoy = if (p.antojosDia == dia) p.antojosHoy else 0
                p.copy(
                    ultimoAvisoMs = ahoraMs, antojoAvisadoSlot = Antojos.turno(ahoraMs),
                    antojosDia = dia, antojosHoy = hoy + 1,
                )
            }
            TipoAviso.PASOS_META -> p.copy(
                ultimoAvisoMs = ahoraMs,
                pasos = p.pasos.copy(metaAvisadaDia = diaLocal(ahoraMs, zona)),
            )
            TipoAviso.PASOS_POCOS -> p.copy(
                ultimoAvisoMs = ahoraMs,
                pasos = p.pasos.copy(reganoAvisadoDia = diaLocal(ahoraMs, zona)),
            )
            else -> p.copy(ultimoAvisoMs = ahoraMs)
        }
}
