package com.garua.mascotatica

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Actividades
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.DarOHacer
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.ResultadoNombre
import com.garua.mascotatica.pasos.FuentePasos
import com.garua.mascotatica.ui.DialogoNombres
import com.garua.mascotatica.ui.DialogoNota
import com.garua.mascotatica.ui.LocalSelva
import com.garua.mascotatica.ui.TemaMascotica
import com.garua.mascotatica.widget.AccionesWidget
import com.garua.mascotatica.widget.ScopeApp
import com.garua.mascotatica.widget.WidgetMascotica
import com.garua.mascotatica.work.Tareas
import kotlinx.coroutines.launch

/**
 * Ventanita emergente que se abre encima del inicio cuando el widget necesita que se escriba algo
 * o que se den permisos. Así no hace falta abrir la app completa.
 */
class VentanaActivity : ComponentActivity() {

    private var tipo by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tipo = intent.getStringExtra(EXTRA_TIPO) ?: ""
        setContent { TemaMascotica { Contenido() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tipo = intent.getStringExtra(EXTRA_TIPO) ?: ""
    }

    private fun ahora() = System.currentTimeMillis()

    /** Cambia la partida y repinta el widget; sigue aunque la ventana se cierre enseguida. */
    private fun hacer(cambio: (Partida) -> Partida) {
        val ctx = applicationContext
        ScopeApp.launch {
            Guardado(ctx).modificar { cambio(Juego.avanzar(it, ahora())) }
            WidgetMascotica.actualizar(ctx)
            runCatching { Tareas.refrescarEn(ctx, 65) }
        }
    }

    private fun leerPasos() {
        val ctx = applicationContext
        ScopeApp.launch { AccionesWidget.ejecutar(ctx, "pasos", null) }
    }

    @Composable
    private fun Contenido() {
        val guardado = remember { Guardado(applicationContext) }
        val partida by produceState<Partida?>(null, tipo) { value = guardado.leer() }
        when (tipo) {
            NOTA -> DialogoNota(
                alAgregar = { texto -> hacer { Juego.notaAgregada(it, texto, ahora()) } },
                alCerrar = { finish() },
            )
            NOMBRES -> partida?.let { p ->
                DialogoNombres(
                    partida = p,
                    alGuardar = { dueno, mascota ->
                        when (val r = Juego.guardarNombres(p, dueno, mascota, ahora())) {
                            is ResultadoNombre.Error -> r.mensaje
                            is ResultadoNombre.Bien -> {
                                hacer { actual ->
                                    (Juego.guardarNombres(actual, dueno, mascota, ahora()) as? ResultadoNombre.Bien)?.partida ?: actual
                                }
                                null
                            }
                        }
                    },
                    alCerrar = { finish() },
                )
            }
            DAR -> DialogoDar(
                alActividad = { id -> hacer { Juego.conResumen(it, Actividades.aplicar(it, id, ahora())) } },
                alDar = { texto -> hacer { DarOHacer.aplicar(it, texto, ahora()) } },
                alCerrar = { finish() },
            )
            PASOS -> PedirPasos()
            else -> LaunchedEffect(Unit) { finish() }
        }
    }

    @Composable
    private fun PedirPasos() {
        val contexto = this
        val permisoActividad = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            leerPasos(); finish()
        }
        val pedirSensor = {
            if (Build.VERSION.SDK_INT >= 29) permisoActividad.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            else { leerPasos(); finish() }
        }
        val permisoSalud = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { concedidos ->
            if (FuentePasos.pasosConcedidos(concedidos)) { leerPasos(); finish() } else pedirSensor()
        }
        LaunchedEffect(Unit) {
            if (FuentePasos.healthConnectDisponible(contexto)) permisoSalud.launch(FuentePasos.permisosHealthConnect)
            else pedirSensor()
        }
    }

    companion object {
        const val EXTRA_TIPO = "tipo"
        const val NOTA = "NOTA"
        const val NOMBRES = "NOMBRES"
        const val DAR = "DAR"
        const val PASOS = "PASOS"
    }
}

/** «Dar o hacer»: seis actividades absurdas con un toque, o escribir lo que sea. */
@Composable
private fun DialogoDar(alActividad: (String) -> Unit, alDar: (String) -> Unit, alCerrar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("¿Qué hacemos?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Actividades.todas.chunked(3).forEach { fila ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fila.forEach { a ->
                            Button(
                                onClick = { alActividad(a.id); alCerrar() },
                                modifier = Modifier.weight(1f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LocalSelva.current.acento),
                            ) {
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                    Text(a.emoji, fontSize = 24.sp)
                                    Text(a.texto, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = texto, onValueChange = { texto = it.take(60) },
                    label = { Text("O escriba qué le da o qué le pone a hacer") },
                    placeholder = { Text("una pizza, un baño…") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (texto.isNotBlank()) { alDar(texto); alCerrar() } }) { Text("Dar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
