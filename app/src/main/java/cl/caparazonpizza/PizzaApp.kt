package cl.caparazonpizza

import android.app.Application
import android.content.IntentFilter
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import cl.caparazonpizza.android.Avisos
import cl.caparazonpizza.android.WifiReceiver
import cl.caparazonpizza.datos.PedidosRepositorio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PizzaApp : Application() {
    val repositorio by lazy { PedidosRepositorio(this) }
    val tareas = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Avisos.crearCanales(this)
        ContextCompat.registerReceiver(
            this,
            WifiReceiver(),
            IntentFilter(WifiManager.NETWORK_STATE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
