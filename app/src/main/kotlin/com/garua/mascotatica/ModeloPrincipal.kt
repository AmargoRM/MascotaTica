package com.garua.mascotatica

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.ResultadoNombre
import com.garua.mascotatica.widget.MascoticaWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ModeloPrincipal(private val app: Application) : AndroidViewModel(app) {
    private val guardado = Guardado(app)
    private val _partida = MutableStateFlow<Partida?>(null)
    val partida: StateFlow<Partida?> = _partida

    init {
        pasarElTiempo()
    }

    private fun ahora() = System.currentTimeMillis()

    /** Todo cambio pasa por el guardado (por turnos) y después refresca el widget. */
    private fun cambiar(f: (Partida) -> Partida) {
        viewModelScope.launch {
            _partida.value = guardado.modificar(f)
            MascoticaWidget().updateAll(app)
        }
    }

    /** Recalcula las barras con la hora de ahora; también relee lo que hizo el widget. */
    fun pasarElTiempo() = cambiar { Juego.avanzar(it, ahora()) }

    fun elegir(id: EspecieId) = cambiar { Juego.elegirMascota(it, id, ahora()) }
    fun cuidar(b: Barra) = cambiar { Juego.cuidar(it, b, ahora()) }
    fun dormir() = cambiar { Juego.dormir(it, ahora()) }
    fun otraMascota() = cambiar { Juego.otraMascota(it) }
    fun muerteVista() = cambiar { Juego.muerteVista(Juego.avanzar(it, ahora())) }
    fun permisoPedido() = cambiar { Juego.permisoPedido(it) }
    fun guardarAjustes(desde: Int, hasta: Int) = cambiar { Juego.guardarAjustes(it, desde, hasta) }

    /** Devuelve null si salió bien, o el mensaje de error para mostrar. */
    fun guardarNombres(dueno: String, mascota: String): String? {
        val p = _partida.value ?: return null
        val t = ahora()
        return when (val r = Juego.guardarNombres(p, dueno, mascota, t)) {
            is ResultadoNombre.Error -> r.mensaje
            is ResultadoNombre.Bien -> {
                cambiar { actual ->
                    when (val x = Juego.guardarNombres(actual, dueno, mascota, t)) {
                        is ResultadoNombre.Bien -> x.partida
                        is ResultadoNombre.Error -> actual
                    }
                }
                null
            }
        }
    }
}
