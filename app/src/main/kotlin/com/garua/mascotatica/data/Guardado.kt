package com.garua.mascotatica.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.garua.mascotatica.game.ActividadesDia
import com.garua.mascotatica.game.Ajustes
import com.garua.mascotatica.game.DiaPasos
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Mascota
import com.garua.mascotatica.game.Nota
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.game.Pasos
import com.garua.mascotatica.game.Tumba
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.almacen by preferencesDataStore(name = "mascotica")
private val LLAVE = stringPreferencesKey("partida")

/** Guarda y lee la partida completa como texto JSON dentro de DataStore. */
class Guardado(private val contexto: Context) {

    suspend fun leer(): Partida {
        val texto = contexto.almacen.data.first()[LLAVE] ?: return Partida()
        return try {
            deJson(JSONObject(texto))
        } catch (e: Exception) {
            Partida()
        }
    }

    suspend fun guardar(p: Partida) {
        contexto.almacen.edit { it[LLAVE] = aJson(p).toString() }
    }

    /**
     * Lee, cambia y guarda todo en un solo turno, para que la app, el widget
     * y la tarea periódica no se pisen entre sí.
     */
    suspend fun modificar(cambio: (Partida) -> Partida): Partida {
        var resultado = Partida()
        contexto.almacen.edit { pref ->
            val actual = pref[LLAVE]?.let {
                try { deJson(JSONObject(it)) } catch (e: Exception) { null }
            } ?: Partida()
            resultado = cambio(actual)
            pref[LLAVE] = aJson(resultado).toString()
        }
        return resultado
    }

    companion object {
        fun aJson(p: Partida): JSONObject = JSONObject().apply {
            put("dueno", p.dueno ?: JSONObject.NULL)
            put("ultimaMuerta", p.ultimaMuerta?.name ?: JSONObject.NULL)
            put("sinAvisosDesde", p.ajustes.sinAvisosDesde)
            put("sinAvisosHasta", p.ajustes.sinAvisosHasta)
            put("permisoPedido", p.ajustes.permisoPedido)
            put("widgetEnNotas", p.ajustes.widgetEnNotas)
            put("metaPasos", p.ajustes.metaPasos)
            put("pasos", JSONObject().apply {
                put("premiosDia", p.pasos.premiosDia)
                put("miles", p.pasos.milesPremiados)
                put("reganoDia", p.pasos.reganoAvisadoDia)
                put("metaAvisadaDia", p.pasos.metaAvisadaDia)
                put("metaLogradaMs", p.pasos.metaLogradaMs)
                put("historial", JSONArray().apply {
                    p.pasos.historial.forEach { put(JSONObject().put("dia", it.dia).put("pasos", it.pasos)) }
                })
            })
            put("antojoAvisadoSlot", p.antojoAvisadoSlot)
            put("antojosHoy", p.antojosHoy)
            put("antojosDia", p.antojosDia)
            put("ultimaSacudida", p.ultimaSacudidaMs)
            put("actividades", JSONObject()
                .put("dia", p.actividades.dia).put("cuenta", p.actividades.cuenta).put("total", p.actividades.total))
            put("notas", JSONArray().apply {
                p.notas.forEach { put(JSONObject().put("id", it.id).put("texto", it.texto).put("hecha", it.hechaMs)) }
            })
            put("ultimoAviso", p.ultimoAvisoMs)
            put("avisarMuerte", p.avisarMuerte)
            put("cementerio", JSONArray().apply {
                p.cementerio.forEach {
                    put(JSONObject().put("nombre", it.nombre).put("especie", it.especie.name).put("dias", it.dias))
                }
            })
            p.mascota?.let { m ->
                put("mascota", JSONObject().apply {
                    put("especie", m.especie.name)
                    put("nombre", m.nombre ?: JSONObject.NULL)
                    put("cambios", m.cambiosDeNombre)
                    put("hambre", m.hambre)
                    put("felicidad", m.felicidad)
                    put("limpieza", m.limpieza)
                    put("ultima", m.ultimaActualizacionMs)
                    put("nacio", m.nacioMs)
                    put("duermeHasta", m.duermeHastaMs)
                    put("reaccion", m.reaccion ?: JSONObject.NULL)
                    put("reaccionMs", m.reaccionMs)
                    put("muerta", m.muerta)
                    put("murio", m.murioMs)
                    put("antojoCumplido", m.antojoCumplido)
                    put("cambio", m.cambio ?: JSONObject.NULL)
                })
            }
        }

        private fun JSONObject.texto(k: String): String? = if (isNull(k)) null else getString(k)

        fun deJson(o: JSONObject): Partida {
            val tumbas = o.optJSONArray("cementerio")?.let { a ->
                (0 until a.length()).map {
                    val t = a.getJSONObject(it)
                    Tumba(t.getString("nombre"), EspecieId.valueOf(t.getString("especie")), t.getInt("dias"))
                }
            } ?: emptyList()
            val mascota = o.optJSONObject("mascota")?.let { m ->
                Mascota(
                    especie = EspecieId.valueOf(m.getString("especie")),
                    nombre = m.texto("nombre"),
                    cambiosDeNombre = m.getInt("cambios"),
                    hambre = m.getDouble("hambre"),
                    felicidad = m.getDouble("felicidad"),
                    limpieza = m.getDouble("limpieza"),
                    ultimaActualizacionMs = m.getLong("ultima"),
                    nacioMs = m.getLong("nacio"),
                    duermeHastaMs = m.getLong("duermeHasta"),
                    reaccion = m.texto("reaccion"),
                    reaccionMs = m.getLong("reaccionMs"),
                    muerta = m.getBoolean("muerta"),
                    murioMs = m.getLong("murio"),
                    antojoCumplido = m.optLong("antojoCumplido", -1L),
                    cambio = if (m.isNull("cambio")) null else m.optString("cambio"),
                )
            }
            return Partida(
                dueno = o.texto("dueno"),
                mascota = mascota,
                cementerio = tumbas,
                ultimaMuerta = o.texto("ultimaMuerta")?.let { EspecieId.valueOf(it) },
                ajustes = Ajustes(
                    sinAvisosDesde = o.optInt("sinAvisosDesde", 22),
                    sinAvisosHasta = o.optInt("sinAvisosHasta", 6),
                    permisoPedido = o.optBoolean("permisoPedido", false),
                    widgetEnNotas = o.optBoolean("widgetEnNotas", false),
                    metaPasos = o.optInt("metaPasos", 6000),
                ),
                pasos = o.optJSONObject("pasos")?.let { x ->
                    Pasos(
                        historial = x.optJSONArray("historial")?.let { a ->
                            (0 until a.length()).map { DiaPasos(a.getJSONObject(it).getLong("dia"), a.getJSONObject(it).getInt("pasos")) }
                        } ?: emptyList(),
                        premiosDia = x.optLong("premiosDia", -1L),
                        milesPremiados = x.optInt("miles", 0),
                        reganoAvisadoDia = x.optLong("reganoDia", -1L),
                        metaAvisadaDia = x.optLong("metaAvisadaDia", -1L),
                        metaLogradaMs = x.optLong("metaLogradaMs", 0L),
                    )
                } ?: Pasos(),
                notas = o.optJSONArray("notas")?.let { a ->
                    (0 until a.length()).map {
                        val n = a.getJSONObject(it)
                        Nota(n.getLong("id"), n.getString("texto"), n.optLong("hecha", 0L))
                    }
                } ?: emptyList(),
                antojoAvisadoSlot = o.optLong("antojoAvisadoSlot", -1L),
                antojosHoy = o.optInt("antojosHoy", 0),
                antojosDia = o.optLong("antojosDia", -1L),
                ultimaSacudidaMs = o.optLong("ultimaSacudida", 0L),
                actividades = o.optJSONObject("actividades")?.let {
                    ActividadesDia(it.optLong("dia", -1L), it.optInt("cuenta", 0), it.optInt("total", 0))
                } ?: ActividadesDia(),
                ultimoAvisoMs = o.optLong("ultimoAviso", 0L),
                avisarMuerte = o.optBoolean("avisarMuerte", false),
            )
        }
    }
}
