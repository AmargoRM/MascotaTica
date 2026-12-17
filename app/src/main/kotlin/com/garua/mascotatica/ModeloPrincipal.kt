package com.garua.mascotatica

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.DarOHacer
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Movimiento
import com.garua.mascotatica.game.Notas
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.ResultadoNombre
import com.garua.mascotatica.pasos.FuentePasos
import com.garua.mascotatica.widget.MascoticaWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ModeloPrincipal(private val app: Application) : AndroidViewModel(app) {
    private val guardado = Guardado(app)
    private val _partida = MutableStateFlow<Partida?>(null)
    val partida: StateFlow<Partida?> = _partida

    /** Pantalla a la que pidió ir el widget (notas, nota nueva o «Dar o hacer»). */
    private val _destino = MutableStateFlow<Destino?>(null)
    val destino: StateFlow<Destino?> = _destino
    fun pedirDestino(d: Destino) { _destino.value = d }
    fun destinoAtendido() { _destino.value = null }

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
    fun darOHacer(texto: String) = cambiar { DarOHacer.aplicar(it, texto, ahora()) }
    fun agregarNota(texto: String) = cambiar { Notas.agregar(Juego.avanzar(it, ahora()), texto) }
    fun alternarNota(id: Long) = cambiar { Notas.alternar(Juego.avanzar(it, ahora()), id, ahora()) }
    fun sacudir() = cambiar { Movimiento.sacudir(it, ahora()) }
    fun terminarSaltos(saltos: Int) = cambiar { Movimiento.terminarSaltos(it, saltos, ahora()) }
    fun muerteVista() = cambiar { Juego.muerteVista(Juego.avanzar(it, ahora())) }
    fun permisoPedido() = cambiar { Juego.permisoPedido(it) }
    fun guardarAjustes(desde: Int, hasta: Int, meta: Int) = cambiar { Juego.guardarAjustes(it, desde, hasta, meta) }

    /** Lee los pasos de Health Connect o del sensor y los anota (suben la felicidad). */
    fun leerPasos() {
        viewModelScope.launch {
            val lectura = FuentePasos.leer(app) ?: return@launch
            cambiar { ContadorPasos.registrar(it, lectura.hoy, lectura.historial, ahora()) }
        }
    }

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
