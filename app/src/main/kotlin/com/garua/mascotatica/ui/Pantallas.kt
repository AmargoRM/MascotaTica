package com.garua.mascotatica.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.garua.mascotatica.art.DibujoLapida
import com.garua.mascotatica.art.DibujoMascota
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.Especie
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Especies
import com.garua.mascotatica.game.Estado
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Mascota
import com.garua.mascotatica.game.Nota
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.Tumba
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.max

@Composable
private fun colorBarra(b: Barra, valor: Double): Color {
    val s = LocalSelva.current
    if (valor < 25) return s.rojo
    return when (b) {
        Barra.HAMBRE -> s.hambre
        Barra.FELICIDAD -> s.felicidad
        Barra.LIMPIEZA -> s.limpieza
    }
}

// ---------------------------------------------------------------- Selector

@Composable
fun PantallaSelector(partida: Partida, alElegir: (EspecieId) -> Unit, alVerCementerio: () -> Unit) {
    val s = LocalSelva.current
    val despuesDeMuerte = partida.ultimaMuerta != null
    Column(
        Modifier.fillMaxSize().background(s.fondo).verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            if (despuesDeMuerte) "Elegí otra mascota" else "Elegí tu mascota",
            color = s.texto, fontSize = 26.sp, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        Juego.especiesParaElegir(partida).chunked(2).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { e -> TarjetaEspecie(e, Modifier.weight(1f)) { alElegir(e.id) } }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
        if (partida.cementerio.isNotEmpty()) {
            TextButton(onClick = alVerCementerio) { Text("🪦 Cementerio", color = s.acento) }
        }
    }
}

@Composable
private fun TarjetaEspecie(e: Especie, modifier: Modifier, onClick: () -> Unit) {
    val s = LocalSelva.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(s.caja).clickable(onClick = onClick).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DibujoMascota(e.id, Estado.FELIZ, Modifier.size(96.dp))
        Spacer(Modifier.height(8.dp))
        Text(e.nombre, color = s.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(e.fraseSelector, color = s.texto, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- Mascota

@Composable
fun PantallaMascota(
    partida: Partida,
    ahoraMs: Long,
    alCuidar: (Barra) -> Unit,
    alDormir: () -> Unit,
    alEditarNombres: () -> Unit,
    alAbrirAjustes: () -> Unit,
    alVerNotas: () -> Unit,
    alDarOHacer: () -> Unit,
    alActivarPasos: () -> Unit,
    alSaltar: () -> Unit,
    alVerCementerio: () -> Unit,
    alElegirOtra: () -> Unit,
) {
    val m = partida.mascota ?: return
    if (m.muerta) {
        PantallaMuerta(partida, alVerCementerio, alElegirOtra)
        return
    }
    val s = LocalSelva.current
    val e = Especies.de(m.especie)
    val estado = Juego.estado(m, ahoraMs)
    val alerta = Juego.alerta(m, ahoraMs)
    val falta = partida.dueno == null || m.nombre == null
    val necesita = Juego.masNecesita(m)
    val horaActual = Juego.hora(ahoraMs, ZoneId.systemDefault())
    val puedeDormir = e.enHorarioDeSueño(horaActual)

    Column(
        Modifier.fillMaxSize().background(s.fondo).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                m.nombre ?: "Sin nombre", color = s.texto, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
            )
            BotonChico("✏️", if (falta) s.acento else s.caja, onClick = alEditarNombres)
            Spacer(Modifier.width(8.dp))
            BotonChico("📝", s.caja, onClick = alVerNotas)
            Spacer(Modifier.width(8.dp))
            BotonChico("⚙️", s.caja, onClick = alAbrirAjustes)
            Spacer(Modifier.width(8.dp))
            BotonChico("🪦", s.caja, onClick = alVerCementerio)
        }
        Spacer(Modifier.height(8.dp))
        DibujoMascota(m.especie, estado, Modifier.size(200.dp))
        Text(Juego.palabraDeEstado(e, estado), color = s.texto, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        if (alerta != null) {
            Text(alerta, color = s.rojo, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        } else {
            val dias = m.diasVividos(ahoraMs)
            Text(if (dias == 1) "1 día vivo" else "$dias días vivo", color = s.texto, fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "«${Juego.frase(partida, ahoraMs)}»", color = s.texto, fontSize = 18.sp,
            fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
        val antojo = Juego.antojoPendiente(m, ahoraMs)
        if (antojo != null) {
            Spacer(Modifier.height(8.dp))
            Text("Antojo: ${antojo.texto}", color = s.acento, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(s.caja).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Barra.entries.forEach { b -> FilaBarra(e.nombreBarra(b), b, m.valor(b)) }
        }
        Spacer(Modifier.height(12.dp))
        TarjetaPasos(partida, ahoraMs, alActivarPasos)
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = alSaltar,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = s.caja, contentColor = s.texto),
        ) { Text("🦘 Saltos (1 minuto)", fontSize = 16.sp) }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Barra.entries.forEach { b ->
                val boton = e.boton(b)
                BotonCuidado(boton.emoji, boton.texto, m.valor(b), b, resaltado = b == necesita, apagado = false) {
                    alCuidar(b)
                }
            }
            BotonCuidado(e.dormir.emoji, e.dormir.texto, null, null, resaltado = false, apagado = !puedeDormir) {
                alDormir()
            }
            BotonCuidado("🎁", "Dar o hacer", null, null, resaltado = false, apagado = false) { alDarOHacer() }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BotonChico(emoji: String, fondo: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(fondo).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = 18.sp) }
}

@Composable
private fun FilaBarra(nombre: String, b: Barra, valor: Double) {
    val s = LocalSelva.current
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(nombre, color = s.texto, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text("${valor.toInt()}", color = s.texto, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        BarraFina(b, valor, Modifier.fillMaxWidth().height(10.dp))
    }
}

@Composable
private fun BarraFina(b: Barra, valor: Double, modifier: Modifier) {
    val s = LocalSelva.current
    Box(modifier.clip(RoundedCornerShape(50)).background(s.fondo)) {
        Box(
            Modifier.fillMaxSize().fillAncho((valor / 100.0).toFloat().coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50)).background(colorBarra(b, valor)),
        )
    }
}

private fun Modifier.fillAncho(fraccion: Float) = this.then(Modifier.fillMaxWidth(fraccion))

@Composable
private fun BotonCuidado(
    emoji: String, texto: String, valor: Double?, barra: Barra?,
    resaltado: Boolean, apagado: Boolean, onClick: () -> Unit,
) {
    val s = LocalSelva.current
    Column(
        Modifier.width(62.dp).alpha(if (apagado) 0.45f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape)
                .background(if (resaltado) s.acento else s.caja)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 24.sp) }
        Spacer(Modifier.height(4.dp))
        if (valor != null && barra != null) {
            BarraFina(barra, valor, Modifier.width(44.dp).height(5.dp))
        } else Spacer(Modifier.height(5.dp))
        Spacer(Modifier.height(4.dp))
        Text(texto, color = s.texto, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

// ---------------------------------------------------------------- Muerte y cementerio

@Composable
private fun PantallaMuerta(partida: Partida, alVerCementerio: () -> Unit, alElegirOtra: () -> Unit) {
    val s = LocalSelva.current
    Column(
        Modifier.fillMaxSize().background(s.fondo).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        DibujoLapida(Modifier.size(220.dp))
        Spacer(Modifier.height(12.dp))
        Text("¡Se murió!", color = s.rojo, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            Juego.mensajeDeMuerte(partida), color = s.texto, fontSize = 18.sp,
            textAlign = TextAlign.Center, fontStyle = FontStyle.Italic,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = alElegirOtra,
            colors = ButtonDefaults.buttonColors(containerColor = s.acento, contentColor = s.fondo),
        ) { Text("Otra mascota", fontSize = 18.sp) }
        TextButton(onClick = alVerCementerio) { Text("🪦 Cementerio", color = s.acento) }
    }
}

@Composable
fun PantallaCementerio(cementerio: List<Tumba>, alVolver: () -> Unit) {
    val s = LocalSelva.current
    Column(Modifier.fillMaxSize().background(s.fondo).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = alVolver) { Text("← Volver", color = s.acento, fontSize = 16.sp) }
        }
        Text("Descansan en paz", color = s.texto, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (cementerio.isEmpty()) {
            Text("Todavía no se ha muerto nadie.", color = s.texto, fontSize = 16.sp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cementerio.asReversed().forEach { t ->
                val e = Especies.de(t.especie)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(s.caja).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🪦", fontSize = 26.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, color = s.texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(e.nombre, color = s.texto, fontSize = 13.sp)
                    }
                    Text(
                        if (t.dias == 1) "1 día" else "${t.dias} días", color = s.texto, fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Nombres

@Composable
fun DialogoNombres(
    partida: Partida,
    alGuardar: (dueno: String, mascota: String) -> String?,
    alCerrar: () -> Unit,
) {
    val m: Mascota? = partida.mascota?.takeIf { !it.muerta }
    var dueno by remember { mutableStateOf(partida.dueno ?: "") }
    var mascota by remember { mutableStateOf(m?.nombre ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val pideDueno = partida.dueno == null
    val queda = m?.let { 2 - it.cambiosDeNombre }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(if (pideDueno) "Diay, ¿y usted cómo se llama?" else "Nombres") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dueno, onValueChange = { dueno = it.take(18); error = null },
                    label = { Text("Su nombre") }, singleLine = true,
                )
                if (m != null) {
                    OutlinedTextField(
                        value = mascota, onValueChange = { mascota = it.take(18); error = null },
                        label = { Text("Nombre de la mascota") }, singleLine = true,
                        supportingText = {
                            if (m.nombre != null && queda != null) {
                                Text(if (queda > 0) "Se puede cambiar $queda ${if (queda == 1) "vez" else "veces"} más" else "Ya no se puede cambiar")
                            }
                        },
                    )
                }
                if (error != null) Text(error!!, color = LocalSelva.current.rojo)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val r = alGuardar(dueno, mascota)
                if (r == null) alCerrar() else error = r
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Después") } },
    )
}

// ---------------------------------------------------------------- Pasos

fun formatoPasos(n: Int): String = "%,d".format(Locale.US, n).replace(',', '.')

@Composable
private fun TarjetaPasos(partida: Partida, ahoraMs: Long, alActivar: () -> Unit) {
    val s = LocalSelva.current
    val zona = ZoneId.systemDefault()
    val hoy = ContadorPasos.hoy(partida, ahoraMs, zona)
    val meta = partida.ajustes.metaPasos
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(s.caja).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("👣 Pasos de hoy", color = s.texto, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (hoy == null) {
            Text(
                "Todavía no se leen los pasos. Active el contador para que la mascota camine con usted.",
                color = s.texto, fontSize = 14.sp,
            )
            Button(
                onClick = alActivar,
                colors = ButtonDefaults.buttonColors(containerColor = s.acento, contentColor = s.fondo),
            ) { Text("Activar contador de pasos") }
            return@Column
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(formatoPasos(hoy), color = s.texto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("  de ${formatoPasos(meta)}", color = s.texto, fontSize = 15.sp)
        }
        val fraccion = (hoy.toFloat() / meta).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(s.fondo)) {
            Box(
                Modifier.fillMaxSize().then(Modifier.fillMaxWidth(max(0.01f, fraccion)))
                    .clip(RoundedCornerShape(50)).background(if (hoy >= meta) s.felicidad else s.limpieza),
            )
        }
        Text("Últimos 7 días", color = s.texto, fontSize = 13.sp)
        GraficoSemana(ContadorPasos.ultimos7(partida, ahoraMs, zona).map { it.dia to it.pasos }, meta)
    }
}

@Composable
private fun GraficoSemana(dias: List<Pair<Long, Int>>, meta: Int) {
    val s = LocalSelva.current
    val tope = max(meta, dias.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(90.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom,
    ) {
        dias.forEach { (dia, pasos) ->
            val letra = "LMMJVSD"[LocalDate.ofEpochDay(dia).dayOfWeek.value - 1]
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(
                    Modifier.fillMaxWidth().height(max(3f, 60f * pasos / tope).dp)
                        .clip(RoundedCornerShape(4.dp)).background(if (pasos >= meta) s.felicidad else s.limpieza),
                )
                Spacer(Modifier.height(2.dp))
                Text("$letra", color = s.texto, fontSize = 11.sp)
            }
        }
    }
}

// ---------------------------------------------------------------- Ajustes

@Composable
fun DialogoAjustes(
    desdeInicial: Int,
    hastaInicial: Int,
    metaInicial: Int,
    versionTexto: String,
    estadoActualizacion: String?,
    alBuscarActualizacion: () -> Unit,
    alGuardar: (desde: Int, hasta: Int, meta: Int) -> Unit,
    alCerrar: () -> Unit,
) {
    var desde by remember { mutableStateOf(desdeInicial) }
    var hasta by remember { mutableStateOf(hastaInicial) }
    var meta by remember { mutableStateOf(metaInicial) }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Ajustes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Meta de pasos por día")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { meta = (meta - 500).coerceAtLeast(ContadorPasos.META_MINIMA) }) { Text("−", fontSize = 22.sp) }
                    Text(formatoPasos(meta), fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp), textAlign = TextAlign.Center)
                    TextButton(onClick = { meta = (meta + 500).coerceAtMost(ContadorPasos.META_MAXIMA) }) { Text("+", fontSize = 22.sp) }
                }
                Text("Horario sin avisos: la mascota no manda notificaciones en esas horas.")
                SelectorDeHora("Desde", desde) { desde = it }
                SelectorDeHora("Hasta", hasta) { hasta = it }
                if (desde == hasta) Text("Si las dos horas son iguales, avisa a toda hora.")
                Text("Versión $versionTexto", fontWeight = FontWeight.Bold)
                TextButton(onClick = alBuscarActualizacion) { Text("Buscar actualización") }
                if (estadoActualizacion != null) Text(estadoActualizacion)
            }
        },
        confirmButton = { TextButton(onClick = { alGuardar(desde, hasta, meta); alCerrar() }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

private fun textoDeHora(h: Int): String {
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12 ${if (h < 12) "a. m." else "p. m."}"
}

@Composable
private fun SelectorDeHora(titulo: String, hora: Int, alCambiar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, modifier = Modifier.width(60.dp))
        TextButton(onClick = { alCambiar((hora + 23) % 24) }) { Text("−", fontSize = 22.sp) }
        Text(textoDeHora(hora), fontWeight = FontWeight.Bold, modifier = Modifier.width(72.dp), textAlign = TextAlign.Center)
        TextButton(onClick = { alCambiar((hora + 1) % 24) }) { Text("+", fontSize = 22.sp) }
    }
}

// ---------------------------------------------------------------- Dar o hacer

@Composable
fun DialogoDarOHacer(alDar: (String) -> Unit, alCerrar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Dar o hacer") },
        text = {
            OutlinedTextField(
                value = texto, onValueChange = { texto = it.take(60) },
                label = { Text("¿Qué le da o qué le pone a hacer?") },
                placeholder = { Text("una pizza, bailar, un baño…") },
            )
        },
        confirmButton = {
            TextButton(onClick = { if (texto.isNotBlank()) { alDar(texto); alCerrar() } }) { Text("Dar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Notas

@Composable
fun PantallaNotas(
    notas: List<Nota>,
    especie: EspecieId?,
    alAlternar: (Long) -> Unit,
    alAgregar: () -> Unit,
    alVolver: () -> Unit,
) {
    val s = LocalSelva.current
    val colorMascota = especie?.let { Color(Especies.de(it).colorTema) } ?: s.acento
    Column(Modifier.fillMaxSize().background(s.fondo).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = alVolver) { Text("← Mascota", color = s.acento, fontSize = 16.sp) }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = alAgregar,
                colors = ButtonDefaults.buttonColors(containerColor = s.acento, contentColor = s.fondo),
            ) { Text("+ Nota") }
        }
        Text("Pendientes", color = s.texto, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (notas.isEmpty()) {
            Text("No hay nada pendiente. Toque «+ Nota» para agregar.", color = s.texto, fontSize = 16.sp)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            notas.forEach { n ->
                val hecha = n.hechaMs != 0L
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(s.caja)
                        .clickable { alAlternar(n.id) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hecha && especie != null) {
                        DibujoMascota(especie, Estado.FELIZ, Modifier.size(32.dp))
                    } else if (hecha) {
                        Text("✅", fontSize = 24.sp)
                    } else {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(colorMascota),
                            contentAlignment = Alignment.Center,
                        ) { Box(Modifier.size(20.dp).clip(CircleShape).background(s.caja)) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        n.texto, color = s.texto, fontSize = 17.sp,
                        textDecoration = if (hecha) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun DialogoNota(alAgregar: (String) -> Unit, alCerrar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Nueva nota") },
        text = {
            OutlinedTextField(
                value = texto, onValueChange = { texto = it.take(200) },
                label = { Text("Pendiente") },
            )
        },
        confirmButton = {
            TextButton(onClick = { if (texto.isNotBlank()) { alAgregar(texto); alCerrar() } }) { Text("Agregar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
