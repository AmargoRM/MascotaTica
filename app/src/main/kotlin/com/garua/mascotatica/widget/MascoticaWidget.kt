package com.garua.mascotatica.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextDecoration
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.garua.mascotatica.Destino
import com.garua.mascotatica.MainActivity
import com.garua.mascotatica.art.bitmapLapida
import com.garua.mascotatica.art.bitmapMascota
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.ui.formatoPasos
import com.garua.mascotatica.game.Especies
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.Estado
import com.garua.mascotatica.work.Tareas
import kotlin.math.max

private val PEQUENO = DpSize(110.dp, 110.dp)
private val MEDIANO = DpSize(250.dp, 110.dp)
private val GRANDE = DpSize(250.dp, 250.dp)

// Colores de selva (día, noche)
private fun cp(dia: Long, noche: Long) = ColorProvider(day = Color(dia), night = Color(noche))
private val FONDO = cp(0xFFE4EFD9, 0xFF14261A)
private val CAJA = cp(0xFFC9DDB9, 0xFF24402C)
private val APAGADO = cp(0xFFDCE8D0, 0xFF1D3324)
private val ACENTO = cp(0xFF2F6B3A, 0xFF3F8F4F)
private val TEXTO = cp(0xFF1F3A22, 0xFFFFFFFF)
private val ROJO = cp(0xFFB3261E, 0xFFFF6B60)
private val HAMBRE = cp(0xFF8A5A2B, 0xFFB7803F)
private val FELICIDAD = cp(0xFF2F7D3A, 0xFF4FA85B)
private val LIMPIEZA = cp(0xFF2C7487, 0xFF4B9DB3)
private val BARRA_ROJA = cp(0xFFB3261E, 0xFFE0453B)

private fun colorBarra(b: Barra, v: Double) = when {
    v < 25 -> BARRA_ROJA
    b == Barra.HAMBRE -> HAMBRE
    b == Barra.FELICIDAD -> FELICIDAD
    else -> LIMPIEZA
}

private fun estilo(tam: Float, negrita: Boolean = false, color: androidx.glance.unit.ColorProvider = TEXTO, centro: Boolean = false) =
    TextStyle(
        color = color, fontSize = tam.sp,
        fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal,
        textAlign = if (centro) TextAlign.Center else TextAlign.Start,
    )

class MascoticaWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(PEQUENO, MEDIANO, GRANDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ahora = System.currentTimeMillis()
        val partida = Guardado(context).modificar { Juego.avanzar(it, ahora) }
        provideContent { Raiz(partida, ahora) }
    }
}

class MascoticaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MascoticaWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Tareas.programar(context)
    }
}

@Composable
private fun Raiz(partida: Partida, ahora: Long) {
    val tam = LocalSize.current
    val grande = tam.height >= 200.dp
    val mediano = tam.width >= 200.dp
    Box(
        GlanceModifier.fillMaxSize().background(FONDO).cornerRadius(18.dp).padding(8.dp)
            .clickable(abrirApp()),
    ) {
        val m = partida.mascota
        when {
            partida.ajustes.widgetEnNotas -> VistaNotas(partida, if (grande) Tamano.GRANDE else if (mediano) Tamano.MEDIANO else Tamano.PEQUENO)
            m == null -> Selector(partida, mediano)
            m.muerta -> Muerta(partida, mediano)
            grande -> Viva(partida, ahora, Tamano.GRANDE)
            mediano -> Viva(partida, ahora, Tamano.MEDIANO)
            else -> Viva(partida, ahora, Tamano.PEQUENO)
        }
    }
}

@Composable
private fun abrirApp(destino: Destino? = null): Action {
    val intent = Intent(LocalContext.current, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (destino != null) {
        intent.putExtra(Destino.EXTRA, destino.name)
        // Datos distintos para que Android no confunda un botón con otro.
        intent.data = android.net.Uri.parse("mascotica://${destino.name.lowercase()}")
    }
    return actionStartActivity(intent)
}

private enum class Tamano { PEQUENO, MEDIANO, GRANDE }

// ---------------------------------------------------------------- Selector y muerte

@Composable
private fun Selector(partida: Partida, ancho: Boolean) {
    val lado = if (ancho) 52 else 30
    Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (partida.ultimaMuerta != null) "Elegí otra mascota" else "Elegí tu mascota",
            style = estilo(if (ancho) 15f else 11f, negrita = true, centro = true), maxLines = 1,
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val opciones = Juego.especiesParaElegir(partida)
            opciones.forEachIndexed { i, e ->
                if (i > 0) Spacer(GlanceModifier.defaultWeight())
                Column(
                    GlanceModifier.clickable(
                        actionRunCallback<AccionElegir>(actionParametersOf(ClaveEspecie to e.id.name)),
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        ImageProvider(bitmapMascota(e.id, Estado.FELIZ, 160)), null,
                        GlanceModifier.size(lado.dp), contentScale = ContentScale.Fit,
                    )
                    if (ancho) Text(e.nombre, style = estilo(11f, negrita = true), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Muerta(partida: Partida, ancho: Boolean) {
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(bitmapLapida(160)), null, GlanceModifier.size(if (ancho) 70.dp else 44.dp))
        Spacer(GlanceModifier.width(8.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text("¡Se murió!", style = estilo(if (ancho) 20f else 14f, negrita = true, color = ROJO), maxLines = 1)
            if (ancho) Text("«${Juego.mensajeDeMuerte(partida)}»", style = estilo(11f), maxLines = 3)
            Spacer(GlanceModifier.height(6.dp))
            Box(
                GlanceModifier.cornerRadius(14.dp).background(ACENTO).padding(horizontal = 12.dp, vertical = 5.dp)
                    .clickable(actionRunCallback<AccionOtraMascota>()),
            ) { Text("Otra mascota", style = estilo(12f, negrita = true, color = cp(0xFFFFFFFF, 0xFFFFFFFF)), maxLines = 1) }
        }
    }
}

// ---------------------------------------------------------------- Mascota viva

@Composable
private fun Viva(partida: Partida, ahora: Long, tamano: Tamano) {
    val m = partida.mascota!!
    val e = Especies.de(m.especie)
    val estado = Juego.estado(m, ahora)
    val alerta = Juego.alerta(m, ahora)
    val necesita = Juego.masNecesita(m)
    val imagen = ImageProvider(bitmapMascota(m.especie, estado, 220))
    val nombre = m.nombre ?: "Sin nombre"
    val falta = partida.dueno == null || m.nombre == null
    val dias = m.diasVividos(ahora)
    val textoDias = if (dias == 1) "1 día vivo" else "$dias días vivo"
    val puedeDormir = e.enHorarioDeSueño(Juego.hora(ahora, java.time.ZoneId.systemDefault()))

    if (tamano == Tamano.PEQUENO) {
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                Image(imagen, null, GlanceModifier.size(44.dp), contentScale = ContentScale.Fit)
                Spacer(GlanceModifier.width(4.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(nombre, style = estilo(11f, negrita = true), maxLines = 1)
                    Text(Juego.palabraDeEstado(e, estado), style = estilo(13f, negrita = true), maxLines = 1)
                }
            }
            Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Barra.entries.forEachIndexed { i, b ->
                    if (i > 0) Spacer(GlanceModifier.width(3.dp))
                    BarraWidget(b, m.valor(b), 100.dp / 3f - 3.dp, 4.dp)
                }
            }
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BotonCuidado(e.boton(necesita).emoji, null, null, true, false, 34.dp, accionCuidar(necesita))
                Spacer(GlanceModifier.defaultWeight())
                BotonCuidado("📝", null, null, false, false, 34.dp, actionRunCallback<AccionPestana>())
            }
        }
        return
    }

    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(imagen, null, GlanceModifier.size(if (tamano == Tamano.GRANDE) 76.dp else 58.dp), contentScale = ContentScale.Fit)
                Text(nombre, style = estilo(11f, negrita = true, centro = true), maxLines = 1)
            }
            Spacer(GlanceModifier.width(6.dp))
            Column(GlanceModifier.defaultWeight()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Juego.palabraDeEstado(e, estado), style = estilo(21f, negrita = true),
                        modifier = GlanceModifier.defaultWeight(), maxLines = 1,
                    )
                    Box(
                        GlanceModifier.size(26.dp).cornerRadius(13.dp).background(if (falta) ACENTO else CAJA)
                            .clickable(abrirApp()),
                        contentAlignment = Alignment.Center,
                    ) { Text("✏️", style = estilo(12f)) }
                    Spacer(GlanceModifier.width(4.dp))
                    Box(
                        GlanceModifier.size(26.dp).cornerRadius(13.dp).background(CAJA)
                            .clickable(actionRunCallback<AccionPestana>()),
                        contentAlignment = Alignment.Center,
                    ) { Text("📝", style = estilo(12f)) }
                }
                if (alerta != null) Text(alerta, style = estilo(11f, negrita = true, color = ROJO), maxLines = 1)
                else Text(textoDias, style = estilo(11f), maxLines = 1)
                Text("«${Juego.frase(partida, ahora)}»", style = estilo(11f), maxLines = if (tamano == Tamano.GRANDE) 3 else 2)
            }
        }

        if (tamano == Tamano.GRANDE) {
            Spacer(GlanceModifier.height(4.dp))
            ContadorPasos.hoy(partida, ahora, java.time.ZoneId.systemDefault())?.let {
                Text(
                    "👣 ${formatoPasos(it)} de ${formatoPasos(partida.ajustes.metaPasos)} pasos",
                    style = estilo(11f, negrita = true), maxLines = 1,
                )
            }
            Juego.antojoPendiente(m, ahora)?.let {
                Text("Antojo: ${it.texto}", style = estilo(11f, negrita = true, color = ACENTO), maxLines = 1)
            }
            Barra.entries.forEach { b ->
                Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.nombreBarra(b), style = estilo(11f), modifier = GlanceModifier.width(70.dp), maxLines = 1)
                    BarraWidget(b, m.valor(b), 110.dp, 7.dp)
                    Spacer(GlanceModifier.defaultWeight())
                    Text("${m.valor(b).toInt()}", style = estilo(11f, negrita = true), maxLines = 1)
                }
            }
            Spacer(GlanceModifier.height(4.dp))
        }

        Row(GlanceModifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.Top) {
            Barra.entries.forEach { b ->
                val boton = e.boton(b)
                BotonCuidado(boton.emoji, b, m.valor(b), b == necesita, false, 34.dp, accionCuidar(b))
                Spacer(GlanceModifier.defaultWeight())
            }
            BotonCuidado(e.dormir.emoji, null, null, false, !puedeDormir, 34.dp, actionRunCallback<AccionDormir>())
            Spacer(GlanceModifier.defaultWeight())
            BotonCuidado("🎁", null, null, false, false, 34.dp, abrirApp(Destino.DAR))
        }

        if (tamano == Tamano.GRANDE && partida.cementerio.isNotEmpty()) {
            Spacer(GlanceModifier.height(4.dp))
            Text("🪦 Cementerio: ${partida.cementerio.size}", style = estilo(11f), maxLines = 1)
        }
    }
}

private fun accionCuidar(b: Barra): Action =
    actionRunCallback<AccionCuidar>(actionParametersOf(ClaveBarra to b.name))

@Composable
private fun BarraWidget(b: Barra, valor: Double, ancho: androidx.compose.ui.unit.Dp, alto: androidx.compose.ui.unit.Dp) {
    val relleno = max(1f, ancho.value * (valor / 100.0).toFloat().coerceIn(0f, 1f))
    Box(GlanceModifier.width(ancho).height(alto).cornerRadius(alto / 2).background(CAJA)) {
        Box(GlanceModifier.width(relleno.dp).height(alto).cornerRadius(alto / 2).background(colorBarra(b, valor))) {}
    }
}

@Composable
private fun BotonCuidado(
    emoji: String, barra: Barra?, valor: Double?, resaltado: Boolean, apagado: Boolean,
    tam: androidx.compose.ui.unit.Dp, accion: Action,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            GlanceModifier.size(tam).cornerRadius(tam / 2)
                .background(if (resaltado) ACENTO else if (apagado) APAGADO else CAJA)
                .clickable(accion),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, style = estilo(tam.value * 0.5f)) }
        if (barra != null && valor != null) {
            Spacer(GlanceModifier.height(2.dp))
            BarraWidget(barra, valor, 26.dp, 3.dp)
        }
    }
}

// ---------------------------------------------------------------- Notas

@Composable
private fun VistaNotas(partida: Partida, tamano: Tamano) {
    val m = partida.mascota?.takeIf { !it.muerta }
    val tema = m?.let { ColorProvider(day = Color(Especies.de(it.especie).colorTema), night = Color(Especies.de(it.especie).colorTema)) } ?: ACENTO
    val caraFeliz = m?.let { ImageProvider(bitmapMascota(it.especie, Estado.FELIZ, 80)) }
    val maximo = when (tamano) {
        Tamano.PEQUENO -> 2
        Tamano.MEDIANO -> 3
        Tamano.GRANDE -> 9
    }
    val ancho = tamano != Tamano.PEQUENO
    Column(GlanceModifier.fillMaxSize()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (ancho) "Pendientes" else "Notas", style = estilo(if (ancho) 16f else 13f, negrita = true),
                modifier = GlanceModifier.defaultWeight(), maxLines = 1,
            )
            Box(
                GlanceModifier.cornerRadius(13.dp).background(ACENTO).padding(horizontal = 8.dp, vertical = 4.dp)
                    .clickable(abrirApp(Destino.NOTA_NUEVA)),
            ) { Text("+", style = estilo(13f, negrita = true, color = cp(0xFFFFFFFF, 0xFFFFFFFF)), maxLines = 1) }
            Spacer(GlanceModifier.width(4.dp))
            Box(
                GlanceModifier.size(26.dp).cornerRadius(13.dp).background(CAJA)
                    .clickable(actionRunCallback<AccionPestana>()),
                contentAlignment = Alignment.Center,
            ) { Text("🐾", style = estilo(12f)) }
        }
        Spacer(GlanceModifier.height(4.dp))
        if (partida.notas.isEmpty()) {
            Text("Nada pendiente", style = estilo(12f), maxLines = 1)
        }
        partida.notas.take(maximo).forEach { n ->
            val hecha = n.hechaMs != 0L
            Row(
                GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)
                    .clickable(actionRunCallback<AccionNota>(actionParametersOf(ClaveNota to n.id.toString()))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hecha && caraFeliz != null) {
                    Image(caraFeliz, null, GlanceModifier.size(22.dp), contentScale = ContentScale.Fit)
                } else if (hecha) {
                    Text("✅", style = estilo(14f))
                } else {
                    Box(GlanceModifier.size(20.dp).cornerRadius(10.dp).background(tema), contentAlignment = Alignment.Center) {
                        Box(GlanceModifier.size(13.dp).cornerRadius(7.dp).background(FONDO)) {}
                    }
                }
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    n.texto,
                    style = TextStyle(
                        color = TEXTO, fontSize = 12.sp,
                        textDecoration = if (hecha) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 1,
                )
            }
        }
        if (partida.notas.size > maximo) {
            Text("y ${partida.notas.size - maximo} más…", style = estilo(11f), maxLines = 1)
        }
    }
}
