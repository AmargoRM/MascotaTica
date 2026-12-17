package com.garua.mascotatica.actualizacion

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Una versión publicada en GitHub (en «Releases») que se puede instalar. */
data class VersionNueva(val codigo: Int, val nombre: String, val urlApk: String, val bytes: Long)

sealed interface EstadoActualizacion {
    data object Nada : EstadoActualizacion
    data object Buscando : EstadoActualizacion
    data object AlDia : EstadoActualizacion
    data class Disponible(val version: VersionNueva) : EstadoActualizacion
    data class Descargando(val version: VersionNueva, val progreso: Float) : EstadoActualizacion
    data class Lista(val version: VersionNueva, val archivo: File, val falta: String? = null) : EstadoActualizacion
    data class Fallo(val mensaje: String) : EstadoActualizacion
}

/**
 * Busca versiones nuevas en las Releases del repositorio, descarga el APK y abre el instalador.
 * Android solo acepta la actualización si está firmada con la misma llave que la app instalada.
 */
object Actualizador {
    const val REPOSITORIO = "AmargoRM/MascotaTica"
    private const val CARPETA = "actualizaciones"

    @Suppress("DEPRECATION")
    fun versionInstalada(contexto: Context): Int {
        val info = contexto.packageManager.getPackageInfo(contexto.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
    }

    fun nombreInstalado(contexto: Context): String =
        contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName ?: "?"

    /** Devuelve la versión nueva, o null si ya se tiene la última. Lanza una excepción si no hay conexión. */
    suspend fun buscar(contexto: Context): VersionNueva? = withContext(Dispatchers.IO) {
        val conexion = (URL("https://api.github.com/repos/$REPOSITORIO/releases/latest").openConnection() as HttpURLConnection)
        try {
            conexion.connectTimeout = 10_000
            conexion.readTimeout = 10_000
            conexion.setRequestProperty("Accept", "application/vnd.github+json")
            conexion.setRequestProperty("User-Agent", "Mascotica")
            if (conexion.responseCode == 404) return@withContext null   // todavía no hay versiones publicadas
            if (conexion.responseCode != 200) error("GitHub respondió ${conexion.responseCode}")
            val json = JSONObject(conexion.inputStream.bufferedReader().use { it.readText() })
            val etiqueta = json.getString("tag_name")                   // por ejemplo v0.1.12
            val codigo = etiqueta.substringAfterLast('.').toIntOrNull() ?: return@withContext null
            if (codigo <= versionInstalada(contexto)) return@withContext null
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val url = a.getString("browser_download_url")
                if (a.getString("name").endsWith(".apk") && url.startsWith("https://")) {
                    return@withContext VersionNueva(codigo, etiqueta.removePrefix("v"), url, a.optLong("size", 0L))
                }
            }
            null
        } finally {
            conexion.disconnect()
        }
    }

    suspend fun descargar(contexto: Context, version: VersionNueva, alProgreso: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val carpeta = File(contexto.cacheDir, CARPETA).apply { mkdirs() }
            carpeta.listFiles()?.forEach { it.delete() }
            val destino = File(carpeta, "mascotatica-${version.nombre}.apk")
            val conexion = URL(version.urlApk).openConnection() as HttpURLConnection
            try {
                conexion.connectTimeout = 15_000
                conexion.readTimeout = 30_000
                conexion.setRequestProperty("User-Agent", "Mascotica")
                if (conexion.responseCode != 200) error("La descarga falló (${conexion.responseCode})")
                val total = conexion.contentLengthLong.takeIf { it > 0 } ?: version.bytes
                var leidos = 0L
                conexion.inputStream.use { entrada ->
                    destino.outputStream().use { salida ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val n = entrada.read(buffer)
                            if (n < 0) break
                            salida.write(buffer, 0, n)
                            leidos += n
                            if (total > 0) alProgreso((leidos.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                if (total > 0 && leidos != total) {
                    destino.delete()
                    error("La descarga quedó incompleta")
                }
                destino
            } finally {
                conexion.disconnect()
            }
        }

    /**
     * Abre el instalador de Android. Devuelve un texto si falta algo (el permiso de instalar apps desconocidas),
     * o null si ya se abrió el instalador.
     */
    fun instalar(contexto: Context, archivo: File): String? {
        if (!contexto.packageManager.canRequestPackageInstalls()) {
            contexto.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${contexto.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return "Permita «instalar apps desconocidas» para Mascotica, vuelva y toque «Instalar»."
        }
        val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
        contexto.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return null
    }
}
