package com.garua.mascotatica.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Aviso
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.Avisos
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.pasos.FuentePasos
import com.garua.mascotatica.widget.MascoticaWidget
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Cada 30 minutos: recalcula las barras y refresca el widget. */
class TareaPeriodica(contexto: Context, params: WorkerParameters) : CoroutineWorker(contexto, params) {
    override suspend fun doWork(): Result {
        val ahora = System.currentTimeMillis()
        // Pasos: se leen antes de guardar (leer puede tardar un poco).
        val lectura = FuentePasos.leer(applicationContext)
        var aviso: Aviso? = null
        Guardado(applicationContext).modificar { p ->
            val conPasos = if (lectura != null) {
                ContadorPasos.registrar(p, lectura.hoy, lectura.historial, ahora)
            } else p
            val alDia = Juego.avanzar(conPasos, ahora)
            aviso = Avisos.decidir(alDia, ahora, ZoneId.systemDefault())
            aviso?.let { Avisos.registrar(alDia, it, ahora) } ?: alDia
        }
        aviso?.let { Notificador.enviar(applicationContext, it) }
        MascoticaWidget().updateAll(applicationContext)
        return Result.success()
    }
}

object Tareas {
    private const val NOMBRE = "mascotica-cada-30-minutos"

    /** Un refresco suelto, por ejemplo para borrar una nota hecha al cumplirse el minuto. */
    fun refrescarEn(contexto: Context, segundos: Long) {
        val pedido = OneTimeWorkRequestBuilder<TareaPeriodica>()
            .setInitialDelay(segundos, TimeUnit.SECONDS).build()
        WorkManager.getInstance(contexto)
            .enqueueUniqueWork("mascotica-refrescar", ExistingWorkPolicy.REPLACE, pedido)
    }

    fun programar(contexto: Context) {
        val pedido = PeriodicWorkRequestBuilder<TareaPeriodica>(30, TimeUnit.MINUTES).build()
        WorkManager.getInstance(contexto)
            .enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, pedido)
    }
}
