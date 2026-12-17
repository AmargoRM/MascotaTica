package com.garua.mascotatica.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.widget.MascoticaWidget
import java.util.concurrent.TimeUnit

/** Cada 30 minutos: recalcula las barras y refresca el widget. */
class TareaPeriodica(contexto: Context, params: WorkerParameters) : CoroutineWorker(contexto, params) {
    override suspend fun doWork(): Result {
        Guardado(applicationContext).modificar { Juego.avanzar(it, System.currentTimeMillis()) }
        MascoticaWidget().updateAll(applicationContext)
        return Result.success()
    }
}

object Tareas {
    private const val NOMBRE = "mascotica-cada-30-minutos"

    fun programar(contexto: Context) {
        val pedido = PeriodicWorkRequestBuilder<TareaPeriodica>(30, TimeUnit.MINUTES).build()
        WorkManager.getInstance(contexto)
            .enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, pedido)
    }
}
