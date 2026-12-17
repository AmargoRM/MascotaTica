package com.garua.mascotatica.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Notas
import com.garua.mascotatica.work.Tareas

val ClaveBarra = ActionParameters.Key<String>("barra")
val ClaveEspecie = ActionParameters.Key<String>("especie")
val ClaveNota = ActionParameters.Key<String>("nota")

private fun ahora() = System.currentTimeMillis()

class AccionCuidar : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val barra = parameters[ClaveBarra]?.let { Barra.valueOf(it) } ?: return
        Guardado(context).modificar { Juego.cuidar(it, barra, ahora()) }
        MascoticaWidget().updateAll(context)
    }
}

class AccionDormir : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Guardado(context).modificar { Juego.dormir(it, ahora()) }
        MascoticaWidget().updateAll(context)
    }
}

class AccionElegir : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ClaveEspecie]?.let { EspecieId.valueOf(it) } ?: return
        Guardado(context).modificar { Juego.elegirMascota(it, id, ahora()) }
        MascoticaWidget().updateAll(context)
    }
}

class AccionOtraMascota : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Guardado(context).modificar { Juego.otraMascota(it) }
        MascoticaWidget().updateAll(context)
    }
}

/** El botón de lista: cambia el widget entre la mascota y las notas. */
class AccionPestana : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Guardado(context).modificar { Juego.alternarPestanaDelWidget(it) }
        MascoticaWidget().updateAll(context)
    }
}

/** Tocar una nota la marca como hecha; al minuto se borra sola. */
class AccionNota : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ClaveNota]?.toLongOrNull() ?: return
        Guardado(context).modificar { Notas.alternar(Juego.avanzar(it, ahora()), id, ahora()) }
        MascoticaWidget().updateAll(context)
        // Un rato después de que se cumpla el minuto, se refresca para borrarla.
        Tareas.refrescarEn(context, 65)
    }
}
