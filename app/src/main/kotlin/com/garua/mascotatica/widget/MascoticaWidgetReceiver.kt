package com.garua.mascotatica.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.os.Bundle
import com.garua.mascotatica.work.Tareas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Trabajo que debe terminar aunque la pantalla que lo pidió ya se haya cerrado. */
val ScopeApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Hace el trabajo en segundo plano y le avisa a Android cuando termina. */
fun BroadcastReceiver.enSegundoPlano(bloque: suspend () -> Unit) {
    val pendiente = goAsync()
    ScopeApp.launch {
        try {
            bloque()
        } finally {
            pendiente?.finish()
        }
    }
}

class MascoticaWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, gestor: AppWidgetManager, ids: IntArray) {
        enSegundoPlano { WidgetMascotica.actualizar(context) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, gestor: AppWidgetManager, id: Int, opciones: Bundle) {
        enSegundoPlano { WidgetMascotica.actualizar(context) }
    }

    override fun onEnabled(context: Context) {
        Tareas.programar(context)
    }
}
