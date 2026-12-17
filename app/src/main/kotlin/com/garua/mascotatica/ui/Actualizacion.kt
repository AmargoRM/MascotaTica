package com.garua.mascotatica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garua.mascotatica.actualizacion.EstadoActualizacion

/** Aviso de arriba: «Hay una versión nueva» con el botón para descargarla e instalarla. */
@Composable
fun BannerActualizacion(
    estado: EstadoActualizacion,
    alDescargar: () -> Unit,
    alReintentar: () -> Unit,
    alCerrar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalSelva.current
    val visible = estado is EstadoActualizacion.Disponible || estado is EstadoActualizacion.Descargando ||
        estado is EstadoActualizacion.Lista || estado is EstadoActualizacion.Fallo
    if (!visible) return
    Column(
        modifier.fillMaxWidth().padding(8.dp).clip(RoundedCornerShape(16.dp)).background(s.acento).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val blanco = s.fondo
        when (estado) {
            is EstadoActualizacion.Disponible -> {
                Text("Hay una versión nueva (${estado.version.nombre})", color = blanco, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = alDescargar,
                        colors = ButtonDefaults.buttonColors(containerColor = blanco, contentColor = s.acento),
                    ) { Text("Descargar e instalar") }
                    TextButton(onClick = alCerrar) { Text("Ahora no", color = blanco) }
                }
            }
            is EstadoActualizacion.Descargando -> {
                Text("Descargando la versión ${estado.version.nombre}… ${(estado.progreso * 100).toInt()} %", color = blanco, fontSize = 15.sp)
                LinearProgressIndicator(progress = { estado.progreso }, modifier = Modifier.fillMaxWidth(), color = blanco, trackColor = s.fondo.copy(alpha = 0.3f))
            }
            is EstadoActualizacion.Lista -> {
                Text(estado.falta ?: "Lista para instalar. Android le va a pedir confirmar.", color = blanco, fontSize = 15.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = alReintentar,
                        colors = ButtonDefaults.buttonColors(containerColor = blanco, contentColor = s.acento),
                    ) { Text("Instalar") }
                    TextButton(onClick = alCerrar) { Text("Cerrar", color = blanco) }
                }
            }
            is EstadoActualizacion.Fallo -> {
                Text(estado.mensaje, color = blanco, fontSize = 15.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = alReintentar,
                        colors = ButtonDefaults.buttonColors(containerColor = blanco, contentColor = s.acento),
                    ) { Text("Reintentar") }
                    TextButton(onClick = alCerrar) { Text("Cerrar", color = blanco) }
                }
            }
            else -> Unit
        }
    }
}
