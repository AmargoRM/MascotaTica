package com.garua.mascotatica.game

import java.time.ZoneId

enum class TipoAviso { MUERTE, URGENCIA, ALERTA }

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
        return null
    }

    /** Anota en la partida que el aviso salió. */
    fun registrar(p: Partida, aviso: Aviso, ahoraMs: Long): Partida = when (aviso.tipo) {
        TipoAviso.MUERTE -> p.copy(avisarMuerte = false)
        else -> p.copy(ultimoAvisoMs = ahoraMs)
    }
}
