package com.garua.mascotatica.game

/** Pendientes: se marcan con la carita de la mascota y se borran solos al minuto. */
object Notas {
    const val MAXIMO = 100
    const val BORRAR_A_LOS_MS = 60_000L
    const val LARGO_MAXIMO = 200

    fun agregar(p: Partida, texto: String): Partida {
        val t = texto.trim().take(LARGO_MAXIMO)
        if (t.isEmpty() || p.notas.size >= MAXIMO) return p
        val id = (p.notas.maxOfOrNull { it.id } ?: 0L) + 1
        return p.copy(notas = p.notas + Nota(id, t))
    }

    /** Tocar una nota la marca como hecha; tocarla otra vez antes del minuto la recupera. */
    fun alternar(p: Partida, id: Long, ahoraMs: Long): Partida =
        p.copy(
            notas = p.notas.map {
                if (it.id == id) it.copy(hechaMs = if (it.hechaMs == 0L) ahoraMs else 0L) else it
            },
        )

    fun purgar(p: Partida, ahoraMs: Long): Partida {
        if (p.notas.none { it.hechaMs != 0L }) return p
        val quedan = p.notas.filter { it.hechaMs == 0L || ahoraMs - it.hechaMs < BORRAR_A_LOS_MS }
        return if (quedan.size == p.notas.size) p else p.copy(notas = quedan)
    }
}
