package com.garua.mascotatica

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.ResultadoNombre
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ModeloPrincipal(app: Application) : AndroidViewModel(app) {
    private val guardado = Guardado(app)
    private val _partida = MutableStateFlow<Partida?>(null)
    val partida: StateFlow<Partida?> = _partida

    init {
        viewModelScope.launch {
            val leida = Juego.avanzar(guardado.leer(), ahora())
            _partida.value = leida
            guardado.guardar(leida)
        }
    }

    private fun ahora() = System.currentTimeMillis()

    private fun cambiar(f: (Partida) -> Partida) {
        val actual = _partida.value ?: Partida()
        val nueva = f(actual)
        _partida.value = nueva
        viewModelScope.launch { guardado.guardar(nueva) }
    }

    /** Recalcula las barras con la hora de ahora (se llama cada rato mientras la app está abierta). */
    fun pasarElTiempo() {
        if (_partida.value == null) return
        cambiar { Juego.avanzar(it, ahora()) }
    }

    fun elegir(id: EspecieId) = cambiar { Juego.elegirMascota(it, id, ahora()) }
    fun cuidar(b: Barra) = cambiar { Juego.cuidar(it, b, ahora()) }
    fun dormir() = cambiar { Juego.dormir(it, ahora()) }
    fun otraMascota() = cambiar { Juego.otraMascota(it) }

    /** Devuelve null si salió bien, o el mensaje de error para mostrar. */
    fun guardarNombres(dueno: String, mascota: String): String? {
        val p = _partida.value ?: return null
        return when (val r = Juego.guardarNombres(p, dueno, mascota, ahora())) {
            is ResultadoNombre.Bien -> { cambiar { r.partida }; null }
            is ResultadoNombre.Error -> r.mensaje
        }
    }
}
