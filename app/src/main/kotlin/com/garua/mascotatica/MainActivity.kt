package com.garua.mascotatica

import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Modifier
import com.garua.mascotatica.ui.DialogoAjustes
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
        setContent { TemaMascotica { Raiz(modelo) } }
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
        onPauseOrDispose { }
    }

    // Cada 15 segundos se recalcula el tiempo y se refresca la pantalla.
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            ahora = System.currentTimeMillis()
            modelo.pasarElTiempo()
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

    BackHandler(enabled = verCementerio) { verCementerio = false }

    when {
        verCementerio -> PantallaCementerio(p.cementerio) { verCementerio = false }
        p.mascota == null -> PantallaSelector(p, alElegir = { modelo.elegir(it) }, alVerCementerio = { verCementerio = true })
        else -> PantallaMascota(
            partida = p, ahoraMs = ahora,
            alCuidar = { ahora = System.currentTimeMillis(); modelo.cuidar(it) },
            alDormir = { ahora = System.currentTimeMillis(); modelo.dormir() },
            alEditarNombres = { editarNombres = true },
            alAbrirAjustes = { verAjustes = true },
            alVerCementerio = { verCementerio = true },
            alElegirOtra = { modelo.otraMascota() },
        )
    }

    if (editarNombres && mascotaViva != null) {
        DialogoNombres(
            partida = p,
            alGuardar = { d, m -> modelo.guardarNombres(d, m).also { ahora = System.currentTimeMillis() } },
            alCerrar = { editarNombres = false },
        )
    }

    if (verAjustes) {
        DialogoAjustes(
            desdeInicial = p.ajustes.sinAvisosDesde,
            hastaInicial = p.ajustes.sinAvisosHasta,
            alGuardar = { d, h -> modelo.guardarAjustes(d, h) },
            alCerrar = { verAjustes = false },
        )
    }
}
