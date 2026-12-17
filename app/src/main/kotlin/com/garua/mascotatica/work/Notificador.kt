package com.garua.mascotatica.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.garua.mascotatica.MainActivity
import com.garua.mascotatica.R
import com.garua.mascotatica.game.Aviso
import com.garua.mascotatica.game.TipoAviso

/** Manda los avisos al canal «Mascota». Tocar el aviso abre la app. */
object Notificador {
    private const val CANAL = "mascota"

    fun enviar(contexto: Context, aviso: Aviso) {
        val nm = NotificationManagerCompat.from(contexto)
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("Mascota").build(),
        )
        if (!nm.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val abrir = PendingIntent.getActivity(
            contexto, 0,
            Intent(contexto, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(contexto, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        val id = if (aviso.tipo == TipoAviso.MUERTE) 2 else 1
        nm.notify(id, n)
    }
}
