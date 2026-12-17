package com.garua.mascotatica.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.garua.mascotatica.art.DibujoMascota
import com.garua.mascotatica.game.DetectorSaltos
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Estado
import com.garua.mascotatica.game.Movimiento
import kotlinx.coroutines.delay
import kotlin.math.sqrt

private const val GRAVEDAD = 9.80665

/**
 * Escucha el acelerómetro solo mientras la app está abierta y a la vista.
 * Entrega la hora (ms) y la fuerza total en g (en reposo vale cerca de 1).
 */
@Composable
fun EscucharAcelerometro(activo: Boolean, alMedir: (tMs: Long, g: Double) -> Unit) {
    val contexto = LocalContext.current
    val receptor by rememberUpdatedState(alMedir)
    if (!activo) return
    LifecycleResumeEffect(contexto) {
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val oyente = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
                receptor(e.timestamp / 1_000_000L, sqrt((x * x + y * y + z * z).toDouble()) / GRAVEDAD)
            }
            override fun onAccuracyChanged(s: Sensor?, precision: Int) {}
        }
        if (sensor != null) sm.registerListener(oyente, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { sm.unregisterListener(oyente) }
    }
}

/** Modo «Saltos»: 1 minuto contando saltos. Al terminar se avisa cuántos fueron. */
@Composable
fun PantallaSaltos(
    especie: EspecieId,
    alTerminar: (saltos: Int) -> Unit,
    alCerrar: () -> Unit,
) {
    val s = LocalSelva.current
    var fase by remember { mutableIntStateOf(0) }            // 0 listo, 1 contando, 2 terminó
    var inicio by remember { mutableLongStateOf(0L) }
    var restante by remember { mutableIntStateOf((Movimiento.DURACION_SALTOS_MS / 1000).toInt()) }
    var saltos by remember { mutableIntStateOf(0) }
    val detector = remember { DetectorSaltos() }

    EscucharAcelerometro(activo = fase == 1) { t, g ->
        if (detector.muestra(t, g)) saltos = detector.total
    }

    LaunchedEffect(fase) {
        if (fase != 1) return@LaunchedEffect
        inicio = System.currentTimeMillis()
        while (true) {
            val faltan = Movimiento.DURACION_SALTOS_MS - (System.currentTimeMillis() - inicio)
            if (faltan <= 0) break
            restante = ((faltan + 999) / 1000).toInt()
            delay(200)
        }
        restante = 0
        fase = 2
        alTerminar(detector.total)
    }

    Column(
        Modifier.fillMaxSize().background(s.fondo).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        DibujoMascota(especie, if (fase == 1) Estado.FELIZ else Estado.ABURRIDO, Modifier.size(160.dp))
        Spacer(Modifier.height(12.dp))
        when (fase) {
            0 -> {
                Text("Saltos", color = s.texto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Agarre el teléfono bien firme y salte durante 1 minuto. " +
                        "Cada 10 saltos suben 5 de felicidad y bajan 3 de hambre.",
                    color = s.texto, fontSize = 16.sp, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { fase = 1 },
                    colors = ButtonDefaults.buttonColors(containerColor = s.acento, contentColor = s.fondo),
                ) { Text("¡Empezar!", fontSize = 20.sp) }
            }
            1 -> {
                Text("$saltos", color = s.texto, fontSize = 72.sp, fontWeight = FontWeight.Bold)
                Text("saltos", color = s.texto, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("Quedan $restante s", color = s.acento, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            else -> {
                Text("¡Listo!", color = s.texto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("$saltos saltos", color = s.texto, fontSize = 22.sp)
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = alCerrar,
                    colors = ButtonDefaults.buttonColors(containerColor = s.acento, contentColor = s.fondo),
                ) { Text("Ver a la mascota", fontSize = 18.sp) }
            }
        }
        if (fase != 2) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = alCerrar) { Text("Cancelar", color = s.acento) }
        }
    }
}
