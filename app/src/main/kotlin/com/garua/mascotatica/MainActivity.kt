package com.garua.mascotatica

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import android.widget.Toast
import com.garua.mascotatica.widget.WidgetMascotica
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.PermissionController
import com.garua.mascotatica.pasos.FuentePasos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Modifier
import com.garua.mascotatica.game.DetectorSacudida
import com.garua.mascotatica.actualizacion.Actualizador
import com.garua.mascotatica.actualizacion.EstadoActualizacion
import com.garua.mascotatica.ui.BannerActualizacion
import com.garua.mascotatica.ui.DialogoAjustes
import com.garua.mascotatica.ui.EscucharAcelerometro
import com.garua.mascotatica.ui.PantallaSaltos
import com.garua.mascotatica.ui.DialogoDarOHacer
import com.garua.mascotatica.ui.DialogoNota
import com.garua.mascotatica.ui.PantallaNotas
import com.garua.mascotatica.ui.DialogoNombres
import com.garua.mascotatica.ui.LocalSelva
import com.garua.mascotatica.ui.PantallaCementerio
import com.garua.mascotatica.ui.PantallaMascota
import com.garua.mascotatica.ui.PantallaSelector
import com.garua.mascotatica.ui.TemaMascotica
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val modelo: ModeloPrincipal by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) leerDestino(intent)
        setContent { TemaMascotica { Raiz(modelo) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        leerDestino(intent)
    }

    private fun leerDestino(intent: Intent?) {
        val nombre = intent?.getStringExtra(Destino.EXTRA) ?: return
        runCatching { Destino.valueOf(nombre) }.getOrNull()?.let { modelo.pedirDestino(it) }
    }
}

@Composable
private fun Raiz(modelo: ModeloPrincipal) {
    val partida by modelo.partida.collectAsState()
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var verCementerio by remember { mutableStateOf(false) }
    var editarNombres by remember { mutableStateOf(false) }
    var preguntado by remember { mutableStateOf(false) }
    var verAjustes by remember { mutableStateOf(false) }
    var verSaltos by remember { mutableStateOf(false) }
    var sinWidget by remember { mutableStateOf(false) }

    // Sacudir el teléfono cuenta como jugar (solo con la app abierta y sin estar en «Saltos»).
    val detectorSacudida = remember { DetectorSacudida() }
    val hayMascotaViva = partida?.mascota?.let { !it.muerta } == true
    EscucharAcelerometro(activo = hayMascotaViva && !verSaltos) { t, g ->
        if (detectorSacudida.muestra(t, g)) modelo.sacudir()
    }

    // Pasos: Health Connect primero; si no se puede, el sensor del teléfono.
    val contexto = LocalContext.current
    val permisoActividad = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { modelo.leerPasos() }
    val pedirSensor = {
        if (Build.VERSION.SDK_INT >= 29) permisoActividad.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        else modelo.leerPasos()
    }
    val permisoSalud = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { concedidos ->
        if (FuentePasos.pasosConcedidos(concedidos)) modelo.leerPasos() else pedirSensor()
    }
    val activarPasos = {
        if (FuentePasos.healthConnectDisponible(contexto)) permisoSalud.launch(FuentePasos.permisosHealthConnect)
        else pedirSensor()
    }
    var verNotas by remember { mutableStateOf(false) }
    var dialogoNota by remember { mutableStateOf(false) }
    var dialogoDar by remember { mutableStateOf(false) }

    // Si el widget pidió una pantalla concreta, se abre aquí.
    val destino by modelo.destino.collectAsState()
    LaunchedEffect(destino, partida != null) {
        val d = destino
        if (d != null && partida != null) {
            when (d) {
                Destino.NOTAS -> verNotas = true
                Destino.NOTA_NUEVA -> { verNotas = true; dialogoNota = true }
                Destino.DAR -> if (partida?.mascota?.muerta == false) dialogoDar = true
                Destino.SALTOS -> if (partida?.mascota?.muerta == false) verSaltos = true
            }
            modelo.destinoAtendido()
        }
    }

    // Desde Android 13 hay que pedir permiso para mandar avisos; se pide una sola vez.
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val hayMascota = partida?.mascota != null
    val yaPedido = partida?.ajustes?.permisoPedido ?: true
    LaunchedEffect(hayMascota, yaPedido) {
        if (hayMascota && !yaPedido) {
            modelo.permisoPedido()
            if (Build.VERSION.SDK_INT >= 33) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Si se ve la lápida, ya no hace falta el aviso de muerte.
    val muerta = partida?.mascota?.muerta == true
    LaunchedEffect(muerta) { if (muerta) modelo.muerteVista() }

    // Al volver a la app (por ejemplo desde el widget) se relee lo guardado.
    LifecycleResumeEffect(Unit) {
        ahora = System.currentTimeMillis()
        modelo.pasarElTiempo()
        modelo.leerPasos()
        modelo.buscarActualizacion()
        sinWidget = !WidgetMascotica.hayWidgets(contexto)
        onPauseOrDispose { }
    }

    // Cada 15 segundos se recalcula el tiempo y se refresca la pantalla.
    LaunchedEffect(Unit) {
        var vueltas = 0
        while (true) {
            delay(15_000)
            ahora = System.currentTimeMillis()
            modelo.pasarElTiempo()
            vueltas++
            if (vueltas % 4 == 0) modelo.leerPasos()   // los pasos, cada minuto
        }
    }

    val p = partida
    if (p == null) {
        Box(Modifier.fillMaxSize().background(LocalSelva.current.fondo))
        return
    }

    // La primera vez, la mascota pregunta cómo se llama el dueño.
    val mascotaViva = p.mascota?.takeIf { !it.muerta }
    if (!preguntado && mascotaViva != null && (p.dueno == null || mascotaViva.nombre == null)) {
        preguntado = true
        editarNombres = true
    }

    BackHandler(enabled = verSaltos) { verSaltos = false }
    BackHandler(enabled = !verSaltos && (verCementerio || verNotas)) { if (verCementerio) verCementerio = false else verNotas = false }

    val actualizacion by modelo.actualizacion.collectAsState()
    Box(Modifier.fillMaxSize().background(LocalSelva.current.fondo).safeDrawingPadding()) {
    when {
        verSaltos && mascotaViva != null -> PantallaSaltos(
            especie = mascotaViva.especie,
            alTerminar = { modelo.terminarSaltos(it) },
            alCerrar = { verSaltos = false },
        )
        verCementerio -> PantallaCementerio(p.cementerio) { verCementerio = false }
        verNotas -> PantallaNotas(
            notas = p.notas, especie = p.mascota?.takeIf { !it.muerta }?.especie,
            alAlternar = { modelo.alternarNota(it) }, alAgregar = { dialogoNota = true },
            alVolver = { verNotas = false },
        )
        p.mascota == null -> PantallaSelector(p, alElegir = { modelo.elegir(it) }, alVerCementerio = { verCementerio = true })
        else -> PantallaMascota(
            partida = p, ahoraMs = ahora,
            alCuidar = { ahora = System.currentTimeMillis(); modelo.cuidar(it) },
            alDormir = { ahora = System.currentTimeMillis(); modelo.dormir() },
            alEditarNombres = { editarNombres = true },
            alAbrirAjustes = { verAjustes = true },
            alVerNotas = { verNotas = true },
            alDarOHacer = { dialogoDar = true },
            alActivarPasos = activarPasos,
            alSaltar = { verSaltos = true },
            alVerCementerio = { verCementerio = true },
            alElegirOtra = { modelo.otraMascota() },
        )
    }
    if (sinWidget) {
        Button(
            onClick = {
                if (!WidgetMascotica.pedirFijar(contexto)) {
                    Toast.makeText(contexto, "Mantenga presionado el inicio, toque Widgets y busque Mascotica.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        ) { Text("📌 Poner el widget en el inicio") }
    }
    BannerActualizacion(
        estado = actualizacion,
        alDescargar = { modelo.descargarActualizacion() },
        alReintentar = { modelo.reintentarActualizacion() },
        alCerrar = { modelo.descartarActualizacion() },
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }

    if (editarNombres && mascotaViva != null) {
        DialogoNombres(
            partida = p,
            alGuardar = { d, m -> modelo.guardarNombres(d, m).also { ahora = System.currentTimeMillis() } },
            alCerrar = { editarNombres = false },
        )
    }

    if (dialogoNota) DialogoNota(alAgregar = { modelo.agregarNota(it) }, alCerrar = { dialogoNota = false })
    if (dialogoDar && mascotaViva != null) {
        DialogoDarOHacer(
            alDar = { ahora = System.currentTimeMillis(); modelo.darOHacer(it) },
            alCerrar = { dialogoDar = false },
        )
    }

    // Con las notas abiertas, se revisa cada 5 segundos para que las hechas se borren al minuto.
    LaunchedEffect(verNotas) {
        while (verNotas) {
            delay(5_000)
            modelo.pasarElTiempo()
        }
    }

    if (verAjustes) {
        DialogoAjustes(
            desdeInicial = p.ajustes.sinAvisosDesde,
            hastaInicial = p.ajustes.sinAvisosHasta,
            metaInicial = p.ajustes.metaPasos,
            versionTexto = Actualizador.nombreInstalado(contexto),
            estadoActualizacion = when (val a = actualizacion) {
                is EstadoActualizacion.Buscando -> "Buscando…"
                is EstadoActualizacion.AlDia -> "Ya tiene la última versión."
                is EstadoActualizacion.Disponible -> "Hay una versión nueva (${a.version.nombre}). Cierre esto y toque «Descargar e instalar»."
                is EstadoActualizacion.Fallo -> a.mensaje
                else -> null
            },
            alBuscarActualizacion = { modelo.buscarActualizacion(aMano = true) },
            alGuardar = { d, h, m -> modelo.guardarAjustes(d, h, m) },
            alCerrar = { verAjustes = false },
        )
    }
}
