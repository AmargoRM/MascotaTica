package com.garua.mascotatica.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.garua.mascotatica.Destino
import com.garua.mascotatica.MainActivity
import com.garua.mascotatica.R
import com.garua.mascotatica.VentanaActivity
import com.garua.mascotatica.art.Imagenes
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.Actividades
import com.garua.mascotatica.game.Barra
import com.garua.mascotatica.game.ContadorPasos
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Especies
import com.garua.mascotatica.game.Estado
import com.garua.mascotatica.game.Juego
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.ui.formatoPasos
import java.time.ZoneId
import kotlin.math.max

/** Dibuja el widget con el sistema clásico de Android (RemoteViews): sencillo y confiable. */
object WidgetMascotica {

    const val ACCION = "com.garua.mascotatica.ACCION_WIDGET"
    const val EXTRA_ACCION = "accion"
    const val EXTRA_VALOR = "valor"

    private const val ALTO_GRANDE = 170
    private const val ANCHO_MEDIANO = 200

    /** Recalcula la partida y repinta todos los widgets que haya en el inicio. */
    suspend fun actualizar(ctx: Context) {
        val gestor = AppWidgetManager.getInstance(ctx)
        val ids = gestor.getAppWidgetIds(ComponentName(ctx, MascoticaWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val ahora = System.currentTimeMillis()
        val partida = Guardado(ctx).modificar { Juego.avanzar(it, ahora) }
        for (id in ids) {
            val o: Bundle = gestor.getAppWidgetOptions(id)
            val ancho = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val alto = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200)
            gestor.updateAppWidget(id, construir(ctx, partida, ahora, ancho, alto))
        }
    }

    fun hayWidgets(ctx: Context): Boolean =
        AppWidgetManager.getInstance(ctx)
            .getAppWidgetIds(ComponentName(ctx, MascoticaWidgetReceiver::class.java)).isNotEmpty()

    /** Pide a Android que ponga el widget en el inicio. false si el teléfono no lo permite. */
    fun pedirFijar(ctx: Context): Boolean {
        val g = AppWidgetManager.getInstance(ctx)
        if (!g.isRequestPinAppWidgetSupported) return false
        return g.requestPinAppWidget(ComponentName(ctx, MascoticaWidgetReceiver::class.java), null, null)
    }

    // ---------------------------------------------------------------- Botones

    private fun colorDe(ctx: Context, id: Int) = ContextCompat.getColor(ctx, id)

    /** Un toque que se resuelve sin abrir nada: lo atiende AccionesWidget. */
    fun pendienteAccion(ctx: Context, accion: String, valor: String? = null): PendingIntent {
        val intent = Intent(ctx, AccionesWidget::class.java)
            .setAction(ACCION)
            .putExtra(EXTRA_ACCION, accion)
            .putExtra(EXTRA_VALOR, valor)
        // Datos distintos para que Android no confunda un botón con otro.
        intent.data = Uri.parse("mascotica://accion/$accion/${valor ?: ""}")
        return PendingIntent.getBroadcast(ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Abre la ventanita emergente (nota, nombres, dar, permisos de pasos). */
    fun pendienteVentana(ctx: Context, tipo: String): PendingIntent {
        val intent = Intent(ctx, VentanaActivity::class.java)
            .putExtra(VentanaActivity.EXTRA_TIPO, tipo)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent.data = Uri.parse("mascotica://ventana/$tipo")
        return PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Abre la app completa en una pantalla (solo los saltos lo necesitan). */
    fun pendienteApp(ctx: Context, destino: Destino): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .putExtra(Destino.EXTRA, destino.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        intent.data = Uri.parse("mascotica://app/${destino.name.lowercase()}")
        return PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun RemoteViews.tocar(id: Int, p: PendingIntent) = setOnClickPendingIntent(id, p)
    private fun RemoteViews.texto(id: Int, t: CharSequence) = setTextViewText(id, t)
    private fun RemoteViews.ver(id: Int, visible: Boolean) =
        setViewVisibility(id, if (visible) android.view.View.VISIBLE else android.view.View.GONE)

    // ---------------------------------------------------------------- Construcción

    fun construir(ctx: Context, p: Partida, ahora: Long, ancho: Int, alto: Int): RemoteViews {
        val m = p.mascota
        return when {
            p.ajustes.widgetEnNotas -> vistaNotas(ctx, p, ahora, alto)
            m == null -> vistaSeleccion(ctx, p)
            m.muerta -> vistaMuerta(ctx, p)
            else -> vistaMascota(ctx, p, ahora, ancho, alto)
        }
    }

    private fun vistaSeleccion(ctx: Context, p: Partida): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_seleccion)
        v.texto(R.id.titulo, if (p.ultimaMuerta != null) "Elegí otra mascota" else "Elegí tu mascota")
        val opciones = Juego.especiesParaElegir(p)
        val columnas = intArrayOf(R.id.sel1, R.id.sel2, R.id.sel3, R.id.sel4)
        val imagenes = intArrayOf(R.id.sel_img1, R.id.sel_img2, R.id.sel_img3, R.id.sel_img4)
        val textos = intArrayOf(R.id.sel_txt1, R.id.sel_txt2, R.id.sel_txt3, R.id.sel_txt4)
        for (i in columnas.indices) {
            val e = opciones.getOrNull(i)
            v.ver(columnas[i], e != null)
            if (e != null) {
                v.setImageViewBitmap(imagenes[i], Imagenes.mascota(ctx, e.id, Estado.FELIZ, 200))
                v.texto(textos[i], e.nombre)
                v.tocar(columnas[i], pendienteAccion(ctx, "elegir", e.id.name))
            }
        }
        return v
    }

    private fun vistaMuerta(ctx: Context, p: Partida): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_muerta)
        v.setImageViewBitmap(R.id.lapida, Imagenes.lapida(ctx, 200))
        v.texto(R.id.mensaje, "«${Juego.mensajeDeMuerte(p)}»")
        v.tocar(R.id.b_otra, pendienteAccion(ctx, "otra"))
        return v
    }

    private fun emojiHecha(id: EspecieId) = when (id) {
        EspecieId.PEREZOSO -> "🦥"
        EspecieId.ZOPILOTE -> "🦅"
        EspecieId.GATA -> "😸"
        EspecieId.RANA -> "🐸"
    }

    private fun vistaNotas(ctx: Context, p: Partida, ahora: Long, alto: Int): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_notas)
        val m = p.mascota?.takeIf { !it.muerta }
        v.tocar(R.id.b_volver, pendienteAccion(ctx, "pestana"))
        v.tocar(R.id.b_nueva, pendienteVentana(ctx, VentanaActivity.NOTA))
        v.ver(R.id.cara, m != null)
        v.ver(R.id.comentario, m != null)
        if (m != null) {
            v.setImageViewBitmap(R.id.cara, Imagenes.mascota(ctx, m.especie, Juego.estadoVisual(m, ahora), 120))
            val dicho = if (Juego.reaccionActiva(m, ahora)) Juego.frase(p, ahora) else Juego.fraseDeNotas(p, ahora)
            v.texto(R.id.comentario, "«$dicho»")
        }
        val maximo = when {
            alto >= ALTO_GRANDE -> 6
            alto >= 130 -> 3
            else -> 2
        }
        v.removeAllViews(R.id.lista)
        if (p.notas.isEmpty()) {
            val fila = RemoteViews(ctx.packageName, R.layout.item_nota)
            fila.texto(R.id.item, "Nada pendiente. ¡Toque «＋ Nota»!")
            fila.tocar(R.id.item, pendienteVentana(ctx, VentanaActivity.NOTA))
            v.addView(R.id.lista, fila)
        }
        val verde = colorDe(ctx, R.color.w_acento)
        p.notas.take(maximo).forEach { n ->
            val hecha = n.hechaMs != 0L
            val marca = if (hecha) "${emojiHecha(m?.especie ?: EspecieId.PEREZOSO)}  " else "○  "
            val s = SpannableString(marca + n.texto)
            if (hecha) {
                s.setSpan(StrikethroughSpan(), marca.length, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                s.setSpan(ForegroundColorSpan(verde), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val fila = RemoteViews(ctx.packageName, R.layout.item_nota)
            fila.texto(R.id.item, s)
            fila.tocar(R.id.item, pendienteAccion(ctx, "nota", n.id.toString()))
            v.addView(R.id.lista, fila)
        }
        val resto = p.notas.size - maximo
        v.ver(R.id.mas, resto > 0)
        if (resto > 0) v.texto(R.id.mas, "y $resto más…")
        return v
    }

    private fun vistaMascota(ctx: Context, p: Partida, ahora: Long, ancho: Int, alto: Int): RemoteViews {
        val m = p.mascota!!
        val e = Especies.de(m.especie)
        val zona = ZoneId.systemDefault()
        val grande = alto >= ALTO_GRANDE
        val ancha = ancho >= ANCHO_MEDIANO
        val v = RemoteViews(ctx.packageName, R.layout.widget_mascota)

        val estado = Juego.estadoVisual(m, ahora)
        val dias = m.diasVividos(ahora)
        v.setImageViewBitmap(R.id.imagen, Imagenes.mascota(ctx, m.especie, estado, 256))
        v.texto(R.id.nombre, m.nombre ?: "Sin nombre")
        v.texto(R.id.estado, Juego.palabraDeEstado(e, estado))
        v.texto(R.id.sub, Juego.alerta(m, ahora) ?: if (dias == 1) "1 día vivo" else "$dias días vivo")
        v.texto(R.id.frase, "«${Juego.frase(p, ahora, zona)}»")
        v.setInt(R.id.frase, "setMaxLines", if (grande) 3 else 2)
        val cambio = m.cambio?.takeIf { Juego.reaccionActiva(m, ahora) }
        v.ver(R.id.cambio, cambio != null)
        if (cambio != null) v.texto(R.id.cambio, cambio)

        // Botones de cuidado, con su barrita debajo
        val necesita = Juego.masNecesita(m)
        val botones = mapOf(
            Barra.HAMBRE to (R.id.b_hambre to R.id.barra_hambre),
            Barra.FELICIDAD to (R.id.b_felicidad to R.id.barra_felicidad),
            Barra.LIMPIEZA to (R.id.b_limpieza to R.id.barra_limpieza),
        )
        for ((b, ids) in botones) {
            v.texto(ids.first, e.boton(b).emoji)
            v.tocar(ids.first, pendienteAccion(ctx, "cuidar", b.name))
            v.setImageViewBitmap(ids.second, bitmapBarra(ctx, b, m.valor(b)))
            v.setInt(
                ids.first, "setBackgroundResource",
                if (b == necesita && m.valor(b) < 60) R.drawable.w_circulo_resaltado else R.drawable.w_circulo,
            )
        }
        val puedeDormir = e.enHorarioDeSueño(Juego.hora(ahora, zona))
        v.texto(R.id.b_dormir, e.dormir.emoji)
        v.tocar(R.id.b_dormir, pendienteAccion(ctx, "dormir"))
        v.setInt(R.id.b_dormir, "setBackgroundResource", if (puedeDormir) R.drawable.w_circulo_resaltado else R.drawable.w_circulo_apagado)
        v.tocar(R.id.b_dar, pendienteVentana(ctx, VentanaActivity.DAR))
        v.ver(R.id.col_dormir, ancha)
        v.ver(R.id.col_dar, ancha)

        // Arriba: nombres y notas
        v.tocar(R.id.b_nombres, pendienteVentana(ctx, VentanaActivity.NOMBRES))
        v.tocar(R.id.b_notas, pendienteAccion(ctx, "pestana"))
        v.tocar(R.id.imagen, pendienteAccion(ctx, "cuidar", Barra.FELICIDAD.name))

        // Parte de abajo, solo si el widget es alto
        v.ver(R.id.bloque_grande, grande)
        v.ver(R.id.fila_actividades, grande)
        if (grande) {
            val pasos = ContadorPasos.hoy(p, ahora, zona)
            v.texto(
                R.id.pasos,
                if (pasos != null) "👣 ${formatoPasos(pasos)} de ${formatoPasos(p.ajustes.metaPasos)} pasos"
                else "👣 Toque 👣 para contar sus pasos",
            )
            val antojo = Juego.antojoPendiente(m, ahora)
            v.ver(R.id.antojo, antojo != null)
            if (antojo != null) v.texto(R.id.antojo, "Antojo: ${antojo.texto}")
            val hoy = Actividades.hoy(p, ahora, zona)
            v.texto(R.id.actividades, if (hoy == 0) "🎉 Hoy no han hecho nada absurdo… todavía" else "🎉 Actividades hoy: $hoy")

            val fijas = Actividades.todas.take(4)
            val ids = intArrayOf(R.id.b_act1, R.id.b_act2, R.id.b_act3, R.id.b_act4)
            fijas.forEachIndexed { i, a ->
                v.texto(ids[i], a.emoji)
                v.tocar(ids[i], pendienteAccion(ctx, "actividad", a.id))
            }
            v.tocar(R.id.b_saltos, pendienteApp(ctx, Destino.SALTOS))
            v.tocar(
                R.id.b_pasos,
                if (pasos == null) pendienteVentana(ctx, VentanaActivity.PASOS) else pendienteAccion(ctx, "pasos"),
            )
        }
        return v
    }

    // ---------------------------------------------------------------- Barras

    private fun bitmapBarra(ctx: Context, b: Barra, valor: Double): Bitmap {
        val ancho = 200
        val alto = 26
        val bm = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val c = Canvas(bm)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        pincel.color = colorDe(ctx, R.color.w_apagado)
        c.drawRoundRect(RectF(0f, 0f, ancho.toFloat(), alto.toFloat()), alto / 2f, alto / 2f, pincel)
        pincel.color = colorDe(
            ctx,
            when {
                valor < 25 -> R.color.w_barra_roja
                b == Barra.HAMBRE -> R.color.w_hambre
                b == Barra.FELICIDAD -> R.color.w_felicidad
                else -> R.color.w_limpieza
            },
        )
        val lleno = max(alto.toFloat(), ancho * (valor / 100.0).toFloat().coerceIn(0f, 1f))
        c.drawRoundRect(RectF(0f, 0f, lleno, alto.toFloat()), alto / 2f, alto / 2f, pincel)
        return bm
    }
}
