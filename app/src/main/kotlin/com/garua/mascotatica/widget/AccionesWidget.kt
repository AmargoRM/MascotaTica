package com.garua.mascotatica.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Actividades
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.pasos.FuentePasos
import com.garua.mascotatica.work.Tareas

/** Recibe los toques de los botones del widget y los aplica sin abrir la app. */
class AccionesWidget : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val accion = intent.getStringExtra(WidgetMascotica.EXTRA_ACCION) ?: return
        val valor = intent.getStringExtra(WidgetMascotica.EXTRA_VALOR)
        enSegundoPlano { ejecutar(context.applicationContext, accion, valor) }
    }

    companion object {
        /** Aplica una acción, repinta el widget y programa el refresco que borra reacciones viejas. */
        suspend fun ejecutar(ctx: Context, accion: String, valor: String?, ahora: Long = System.currentTimeMillis()) {
            val guardado = Guardado(ctx)
            if (accion == "pasos") {
                FuentePasos.leer(ctx)?.let { l ->
                    guardado.modificar { ContadorPasos.registrar(it, l.hoy, l.historial, ahora) }
                }
            } else {
                guardado.modificar { aplicar(it, accion, valor, ahora) }
            }
            WidgetMascotica.actualizar(ctx)
            if (accion != "pestana" && accion != "elegir" && accion != "otra") {
                // Pasado un minuto, la carita feliz y las notas hechas se limpian solas.
                runCatching { Tareas.refrescarEn(ctx, 65) }
            }
        }

        /** La parte pura (sin Android): qué le pasa a la partida con cada botón. */
        fun aplicar(p: Partida, accion: String, valor: String?, ahora: Long): Partida {
            val antes = Juego.avanzar(p, ahora)
            return try {
                when (accion) {
                    "cuidar" -> Juego.conResumen(antes, Juego.cuidar(antes, Barra.valueOf(valor!!), ahora))
                    "dormir" -> Juego.dormir(antes, ahora)
                    "actividad" -> Juego.conResumen(antes, Actividades.aplicar(antes, valor!!, ahora))
                    "elegir" -> Juego.elegirMascota(antes, EspecieId.valueOf(valor!!), ahora)
                    "otra" -> Juego.otraMascota(antes)
                    "pestana" -> Juego.alternarPestanaDelWidget(antes)
                    "nota" -> Juego.notaAlternada(antes, valor!!.toLong(), ahora)
                    else -> antes
                }
            } catch (e: Exception) {
                antes
            }
        }
    }
}
