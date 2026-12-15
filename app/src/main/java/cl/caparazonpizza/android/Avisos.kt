package cl.caparazonpizza.android

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import cl.caparazonpizza.R
import cl.caparazonpizza.ui.ConfirmacionActivity
import cl.caparazonpizza.ui.PedidosActivity

object Avisos {
    const val PEDIDOS = "pedidos"
    const val WIFI = "wifi"
    const val SERVICIO = "servicio"

    fun crearCanales(contexto: Context) {
        val gestor = contexto.getSystemService(NotificationManager::class.java)
        gestor.createNotificationChannels(
            listOf(
                NotificationChannel(PEDIDOS, "Estado de pedidos", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(WIFI, "Conexión Wi-Fi", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(SERVICIO, "Servicio de pedidos", NotificationManager.IMPORTANCE_LOW)
            )
        )
    }

    fun tienePermiso(contexto: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun construir(contexto: Context, canal: String, titulo: String, detalle: String, pedido: Int? = null): Notification {
        val destino = if (pedido == null) Intent(contexto, PedidosActivity::class.java)
            else ConfirmacionActivity.intent(contexto, pedido)
        val abrir = PendingIntent.getActivity(
            contexto, pedido ?: 0, destino, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(contexto, canal)
            .setSmallIcon(R.drawable.ic_aviso)
            .setContentTitle(titulo)
            .setContentText(detalle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detalle))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
    }

    fun publicar(contexto: Context, etiqueta: String, id: Int, aviso: Notification) {
        if (tienePermiso(contexto)) {
            contexto.getSystemService(NotificationManager::class.java).notify(etiqueta, id, aviso)
        }
    }
}
