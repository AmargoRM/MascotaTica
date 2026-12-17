package com.garua.mascotatica

/** A qué pantalla abrir cuando la app se abre desde el widget. */
enum class Destino {
    NOTAS, NOTA_NUEVA, DAR, SALTOS;

    companion object {
        const val EXTRA = "destino"
    }
}
