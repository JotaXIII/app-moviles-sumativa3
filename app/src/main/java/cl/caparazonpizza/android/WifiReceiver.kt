package cl.caparazonpizza.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.net.wifi.WifiManager
import android.util.Log
import androidx.core.content.IntentCompat
import cl.caparazonpizza.PizzaApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
class WifiReceiver : BroadcastReceiver() {
    private var conectado = false

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WifiManager.NETWORK_STATE_CHANGED_ACTION) return
        val red = IntentCompat.getParcelableExtra(intent, WifiManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
        val conectividad = context.getSystemService(ConnectivityManager::class.java)
        val nuevaConexion = red?.isConnected ?: conectividad.allNetworks.any { redActiva ->
            conectividad.getNetworkCapabilities(redActiva)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        val avisoPendiente = nuevaConexion && !conectado
        conectado = nuevaConexion
        if (!avisoPendiente || isInitialStickyBroadcast) return
        val resultado = goAsync()
        val app = context.applicationContext as PizzaApp
        app.tareas.launch {
            try {
                val activos = app.repositorio.refrescar()
                val mensaje = when (activos) {
                    0 -> "No hay pedidos activos."
                    1 -> "Se actualizó 1 pedido activo."
                    else -> "Se actualizaron $activos pedidos activos."
                }
                Avisos.publicar(app, Avisos.WIFI, 1, Avisos.construir(app, Avisos.WIFI, "Wi-Fi conectado", mensaje))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("WifiReceiver", "No se pudieron actualizar los pedidos.", error)
            } finally {
                resultado.finish()
            }
        }
    }
}
