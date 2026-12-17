package com.garua.mascotatica.pasos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import kotlin.coroutines.resume

/** Lee los pasos: primero de Health Connect y, si no se puede, del sensor del teléfono. */
object FuentePasos {

    /** Pasos de hoy y, si la fuente los conoce, los de días anteriores (día → pasos). */
    class Lectura(val hoy: Int, val historial: Map<Long, Int>)

    private const val PERMISO_SEGUNDO_PLANO = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
    private val PERMISO_PASOS = HealthPermission.getReadPermission(StepsRecord::class)

    /** Permisos que se piden a Health Connect: pasos, y leer sin tener la app abierta. */
    val permisosHealthConnect: Set<String> = setOf(PERMISO_PASOS, PERMISO_SEGUNDO_PLANO)

    fun pasosConcedidos(concedidos: Set<String>) = PERMISO_PASOS in concedidos

    fun healthConnectDisponible(contexto: Context): Boolean =
        HealthConnectClient.getSdkStatus(contexto) == HealthConnectClient.SDK_AVAILABLE

    fun puedeLeerSensor(contexto: Context): Boolean {
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) return false
        return Build.VERSION.SDK_INT < 29 ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun leer(contexto: Context): Lectura? = leerHealthConnect(contexto) ?: leerSensor(contexto)

    // ---------------- Health Connect

    private suspend fun leerHealthConnect(contexto: Context): Lectura? {
        if (!healthConnectDisponible(contexto)) return null
        return try {
            val cliente = HealthConnectClient.getOrCreate(contexto)
            if (PERMISO_PASOS !in cliente.permissionController.getGrantedPermissions()) return null
            val zona = ZoneId.systemDefault()
            val hoy = LocalDate.now(zona)
            val respuesta = cliente.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(hoy.minusDays(6).atStartOfDay(), LocalDateTime.now(zona)),
                    timeRangeSlicer = Period.ofDays(1),
                ),
            )
            val porDia = respuesta.associate {
                it.startTime.toLocalDate().toEpochDay() to (it.result[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
            }
            Lectura(porDia[hoy.toEpochDay()] ?: 0, porDia)
        } catch (e: Exception) {
            // Sin permiso (por ejemplo, para leer en segundo plano) o Health Connect falló.
            null
        }
    }

    // ---------------- Sensor del teléfono

    private suspend fun leerSensor(contexto: Context): Lectura? {
        if (!puedeLeerSensor(contexto)) return null
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null

        // El sensor cuenta desde que se prendió el teléfono: se pide una lectura.
        val total = withTimeoutOrNull(4_000) {
            suspendCancellableCoroutine<Float> { cont ->
                val oyente = object : SensorEventListener {
                    override fun onSensorChanged(evento: SensorEvent) {
                        sm.unregisterListener(this)
                        if (cont.isActive) cont.resume(evento.values[0])
                    }
                    override fun onAccuracyChanged(s: Sensor?, precision: Int) {}
                }
                sm.registerListener(oyente, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                cont.invokeOnCancellation { sm.unregisterListener(oyente) }
            }
        } ?: return null

        // Se guarda dónde empezó el día: la última lectura de ayer es lo más cercano a medianoche.
        val prefs = contexto.getSharedPreferences("pasos_sensor", Context.MODE_PRIVATE)
        val hoy = LocalDate.now().toEpochDay()
        val diaGuardado = prefs.getLong("dia", -1L)
        val ultimo = prefs.getFloat("ultimo", -1f)
        var base = prefs.getFloat("base", -1f)
        if (diaGuardado != hoy || base < 0f) {
            base = when {
                diaGuardado == -1L -> total               // primera vez: se cuenta desde ahora
                ultimo in 0f..total -> ultimo              // lo último que se vio ayer
                else -> 0f                                 // el teléfono se reinició
            }
        }
        if (total < base) base = 0f                        // el teléfono se reinició durante el día
        prefs.edit().putLong("dia", hoy).putFloat("base", base).putFloat("ultimo", total).apply()
        val pasos = (total - base).toInt().coerceAtLeast(0)
        return Lectura(pasos, mapOf(hoy to pasos))
    }
}
