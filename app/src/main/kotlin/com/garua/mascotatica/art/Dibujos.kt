package com.garua.mascotatica.art

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Estado

/** Piezas de dibujo en un lienzo de 100 × 100. */
sealed interface Pieza
class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val color: Color, val radio: Float = 0f) : Pieza
class Ovalo(val x: Float, val y: Float, val w: Float, val h: Float, val color: Color) : Pieza
class Trazo(val d: String, val color: Color, val grosor: Float? = null) : Pieza

private fun c(hex: String) = Color(android.graphics.Color.parseColor(hex))
private fun rect(x: Number, y: Number, w: Number, h: Number, color: String, r: Number = 0) =
    Rect(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), c(color), r.toFloat())
private fun oval(x: Number, y: Number, w: Number, h: Number, color: String) =
    Ovalo(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), c(color))
private fun pth(d: String, color: String, line: Number? = null) = Trazo(d, c(color), line?.toFloat())

private val SOFT = "#7C8C8C"

class Cara(
    val partes: List<Pieza>,
    val ojos: List<Pair<Float, Float>>,
    val er: Float, val lr: Float,
    val ojo: String, val parpado: String, val brillo: String?,
    val boca: Pair<Float, Float>?, val colorBoca: String?,
    val barro: List<Pair<Float, Float>>,
)

private val CARAS: Map<EspecieId, Cara> = mapOf(
    EspecieId.PEREZOSO to Cara(
        partes = listOf(
            rect(0, 2, 100, 10, "#6B4A2B", 5), rect(20, 4, 15, 44, "#8C6B48", 8), rect(65, 4, 15, 44, "#8C6B48", 8),
            oval(16, 24, 68, 66, "#9C7A55"), oval(25, 40, 50, 44, "#EBDCC2"),
            pth("M25 56Q29 45 47 49Q49 59 40 61Q29 63 25 56Z", "#4A3424"),
            pth("M75 56Q71 45 53 49Q51 59 60 61Q71 63 75 56Z", "#4A3424"),
            oval(45, 63, 10, 7, "#3A2618"),
        ),
        ojos = listOf(38f to 54f, 62f to 54f), er = 4f, lr = 6f,
        ojo = "#FFF3DC", parpado = "#4A3424", brillo = null,
        boca = 50f to 76f, colorBoca = "#3A2618",
        barro = listOf(32f to 34f, 68f to 32f, 60f to 84f),
    ),
    EspecieId.GATA to Cara(
        partes = listOf(
            pth("M16 46L20 8L46 28Z", "#E39A45"), pth("M84 46L80 8L54 28Z", "#E39A45"),
            pth("M23 38L25 17L38 28Z", "#F5B7B1"), pth("M77 38L75 17L62 28Z", "#F5B7B1"),
            oval(12, 22, 76, 68, "#E39A45"), pth("M44 24L50 34L56 24Z", "#C97A2C"),
            oval(34, 58, 32, 22, "#F7DDB4"), pth("M46 61L54 61L50 66Z", "#E07A7A"),
            pth("M30 66L12 62M30 70L12 73M70 66L88 62M70 70L88 73", "#6B4A2B", 1.5),
        ),
        ojos = listOf(37f to 47f, 63f to 47f), er = 4.5f, lr = 7f,
        ojo = "#2B1A0E", parpado = "#E39A45", brillo = "#FFFFFF",
        boca = 50f to 73f, colorBoca = "#6B3A1E",
        barro = listOf(24f to 40f, 74f to 38f, 50f to 84f),
    ),
    EspecieId.ZOPILOTE to Cara(
        partes = listOf(
            rect(0, 92, 100, 7, "#6B4A2B", 4),
            pth("M22 62Q6 76 12 94L30 92Q22 78 32 64Z", "#151515"),
            pth("M78 62Q94 76 88 94L70 92Q78 78 68 64Z", "#151515"),
            oval(10, 85, 15, 9, "#EDEDED"), oval(75, 85, 15, 9, "#EDEDED"),
            oval(20, 54, 60, 44, "#242424"),
            pth("M26 60Q34 52 42 58Q50 50 58 58Q66 52 74 60Q50 72 26 60Z", "#3A3A3A"),
            rect(38, 89, 8, 6, "#8A8A8A", 2), rect(54, 89, 8, 6, "#8A8A8A", 2),
            oval(24, 4, 52, 52, "#6B6B6B"),
            pth("M34 12Q40 8 46 12M54 12Q60 8 66 12M30 32Q33 36 31 41M70 32Q67 36 69 41M40 48Q50 52 60 48", "#555555", 2),
            rect(40, 29, 20, 9, "#3B3B3B", 4),
            pth("M41 36Q50 32 59 36Q60 43 54 48Q51 50 50 47Q46 46 44 42Q41 40 41 36Z", "#EFE8D8"),
            oval(45, 32, 4, 3, "#1E1E1E"), oval(51, 32, 4, 3, "#1E1E1E"),
        ),
        ojos = listOf(38f to 22f, 62f to 22f), er = 4.5f, lr = 7f,
        ojo = "#111111", parpado = "#6B6B6B", brillo = "#FFFFFF",
        boca = null, colorBoca = null,
        barro = listOf(34f to 76f, 64f to 80f, 50f to 66f),
    ),
    EspecieId.RANA to Cara(
        partes = listOf(
            oval(10, 18, 36, 36, "#5DBB46"), oval(54, 18, 36, 36, "#5DBB46"), oval(6, 34, 88, 56, "#5DBB46"),
            oval(22, 64, 56, 22, "#CDEBAF"), oval(16, 24, 24, 24, "#E2382B"), oval(60, 24, 24, 24, "#E2382B"),
        ),
        ojos = listOf(28f to 36f, 72f to 36f), er = 4.5f, lr = 13f,
        ojo = "#1A1A1A", parpado = "#5DBB46", brillo = "#FFFFFF",
        boca = 50f to 60f, colorBoca = "#24551A",
        barro = listOf(22f to 52f, 78f to 54f, 50f to 84f),
    ),
)

private val LAPIDA: List<Pieza> = listOf(
    rect(0, 88, 100, 12, "#6B8F4E", 6),
    pth("M28 92L28 40Q28 16 50 16Q72 16 72 40L72 92Z", "#A3A3A3"),
    rect(46, 28, 8, 34, "#6E6E6E", 2), rect(36, 36, 28, 8, "#6E6E6E", 2),
    oval(12, 76, 10, 10, "#F2C14E"), oval(80, 76, 10, 10, "#E07A7A"),
    rect(16, 84, 2, 8, "#3F6B2E"), rect(84, 84, 2, 8, "#3F6B2E"),
)

private fun ojos(f: Cara, estado: Estado): List<Pieza> = f.ojos.flatMap { (x, y) ->
    val r = if (estado == Estado.HAMBRE) f.er * 1.3f else f.er
    val l = f.lr
    when (estado) {
        Estado.GRAVE -> listOf(
            oval(x - l, y - l, 2 * l, 2 * l, f.parpado),
            pth("M${x - 5} ${y - 5}L${x + 5} ${y + 5}M${x + 5} ${y - 5}L${x - 5} ${y + 5}", f.ojo, 3),
        )
        Estado.FELIZ, Estado.DORMIDO -> listOf(
            oval(x - l, y - l, 2 * l, 2 * l, f.parpado),
            pth(
                if (estado == Estado.FELIZ) "M${x - 6} ${y + 2}Q$x ${y - 6} ${x + 6} ${y + 2}"
                else "M${x - 6} ${y - 1}Q$x ${y + 5} ${x + 6} ${y - 1}",
                f.ojo, 3,
            ),
        )
        else -> {
            val base = oval(x - r, y - r, 2 * r, 2 * r, f.ojo)
            when {
                estado == Estado.ABURRIDO -> listOf(base, rect(x - l, y - l, 2 * l, l, f.parpado))
                f.brillo != null -> listOf(base, oval(x + r * 0.1f, y - r * 0.8f, r * 0.6f, r * 0.6f, f.brillo))
                else -> listOf(base)
            }
        }
    }
}

private fun boca(f: Cara, estado: Estado): Pieza? {
    val (x, y) = f.boca ?: return null
    val col = f.colorBoca ?: return null
    return when (estado) {
        Estado.FELIZ -> pth("M${x - 8} ${y - 2}Q$x ${y + 7} ${x + 8} ${y - 2}", col, 3)
        Estado.HAMBRE -> oval(x - 5, y - 4, 10, 10, col)
        Estado.ABURRIDO -> pth("M${x - 7} ${y}L${x + 7} ${y}", col, 3)
        Estado.SUCIO, Estado.GRAVE ->
            pth("M${x - 8} ${y + 1}Q${x - 4} ${y - 4} $x ${y + 1}Q${x + 4} ${y + 6} ${x + 8} ${y + 1}", col, 2.5)
        Estado.DORMIDO -> oval(x - 3, y - 2, 6, 5, col)
    }
}

private fun extras(f: Cara, estado: Estado): List<Pieza> = when (estado) {
    Estado.SUCIO -> f.barro.map { (x, y) -> oval(x - 5, y - 4, 11, 8, "#6B4A2B") } +
        pth("M88 34Q92 28 88 22Q84 16 88 10M96 40Q99 34 96 28", SOFT, 2)
    Estado.GRAVE -> listOf(
        oval(f.ojos[1].first + 7, f.ojos[1].second + 6, 6, 9, "#4FA3D9"),
        pth("M88 30Q92 24 88 18M95 36Q98 30 95 24", SOFT, 2),
    )
    Estado.DORMIDO -> listOf(
        pth("M76 8L86 8L76 18L86 18", SOFT, 2.5),
        pth("M90 22L96 22L90 28L96 28", SOFT, 2),
    )
    else -> emptyList()
}

private fun piezasDe(especie: EspecieId, estado: Estado): List<Pieza> {
    val f = CARAS.getValue(especie)
    return f.partes + ojos(f, estado) + listOfNotNull(boca(f, estado)) + extras(f, estado)
}

private fun DrawScope.dibujar(piezas: List<Pieza>) {
    val s = size.minDimension / 100f
    scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
        for (p in piezas) {
            when (p) {
                is Rect -> if (p.radio > 0f)
                    drawRoundRect(p.color, Offset(p.x, p.y), Size(p.w, p.h), CornerRadius(p.radio))
                else drawRect(p.color, Offset(p.x, p.y), Size(p.w, p.h))
                is Ovalo -> drawOval(p.color, Offset(p.x, p.y), Size(p.w, p.h))
                is Trazo -> {
                    val path = PathParser().parsePathString(p.d).toPath()
                    if (p.grosor != null) {
                        drawPath(path, p.color, style = Stroke(p.grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    } else drawPath(path, p.color)
                }
            }
        }
    }
}

@Composable
fun DibujoMascota(especie: EspecieId, estado: Estado, modifier: Modifier = Modifier) {
    val piezas = piezasDe(especie, estado)
    Canvas(modifier) { dibujar(piezas) }
}

@Composable
fun DibujoLapida(modifier: Modifier = Modifier) {
    Canvas(modifier) { dibujar(LAPIDA) }
}

private fun aBitmap(piezas: List<Pieza>, px: Int): Bitmap {
    val imagen = ImageBitmap(px, px)
    val lienzo = androidx.compose.ui.graphics.Canvas(imagen)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, lienzo, Size(px.toFloat(), px.toFloat())) {
        dibujar(piezas)
    }
    return imagen.asAndroidBitmap()
}

/** Para el widget, que no puede usar Canvas: el mismo dibujo convertido en imagen. */
fun bitmapMascota(especie: EspecieId, estado: Estado, px: Int): Bitmap = aBitmap(piezasDe(especie, estado), px)

fun bitmapLapida(px: Int): Bitmap = aBitmap(LAPIDA, px)
