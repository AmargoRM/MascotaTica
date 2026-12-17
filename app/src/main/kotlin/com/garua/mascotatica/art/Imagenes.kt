package com.garua.mascotatica.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.garua.mascotatica.game.Estado
import com.garua.mascotatica.game.EspecieId

/**
 * Imagen de la mascota: si en res/drawable-nodpi existe el PNG `mascota_<especie>_<estado>`
 * (por ejemplo mascota_rana_feliz.png) se usa ese; si no, el dibujo hecho con código.
 */
object Imagenes {
    private fun idRecurso(ctx: Context, nombre: String): Int =
        ctx.resources.getIdentifier(nombre, "drawable", ctx.packageName)

    private fun png(ctx: Context, nombre: String, px: Int): Bitmap? {
        val id = idRecurso(ctx, nombre)
        if (id == 0) return null
        val original = BitmapFactory.decodeResource(ctx.resources, id) ?: return null
        return if (original.width == px) original else Bitmap.createScaledBitmap(original, px, px, true)
    }

    fun mascota(ctx: Context, especie: EspecieId, estado: Estado, px: Int): Bitmap =
        png(ctx, "mascota_${especie.name.lowercase()}_${estado.name.lowercase()}", px)
            ?: bitmapMascota(especie, estado, px)

    fun lapida(ctx: Context, px: Int): Bitmap = png(ctx, "mascota_lapida", px) ?: bitmapLapida(px)
}
