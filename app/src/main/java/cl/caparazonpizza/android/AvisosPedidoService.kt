package cl.caparazonpizza.android

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import cl.caparazonpizza.PizzaApp
import cl.caparazonpizza.modelo.EstadoPedido
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AvisosPedidoService : Service() {
    private val tareas = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pendientes = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra("pedido", 0) ?: 0
        val estado = intent?.getStringExtra("estado")
        startForeground(1, Avisos.construir(this, Avisos.SERVICIO, "Pedidos", "Actualizando el estado del pedido"))
        pendientes++
        tareas.launch {
            try {
                val app = application as PizzaApp
                val registro = withContext(Dispatchers.IO) { app.repositorio.buscar(id) }
                if (registro != null && !registro.cancelado && registro.pedido.estado.name == estado) {
                    val titulo = when (registro.pedido.estado) {
                        EstadoPedido.EN_CAMINO -> "Tu pedido está en camino"
                        EstadoPedido.ENTREGADO -> "Tu pedido ha llegado"
                        else -> null
                    }
                    if (titulo != null) {
                        val aviso = Avisos.construir(this@AvisosPedidoService, Avisos.PEDIDOS, titulo, "Pedido #$id", id)
                        Avisos.publicar(this@AvisosPedidoService, Avisos.PEDIDOS, id, aviso)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("AvisosPedidoService", "No se pudo publicar el aviso del pedido $id.", error)
            } finally {
                pendientes--
                if (pendientes == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        tareas.cancel()
        super.onDestroy()
    }

    companion object {
        fun iniciar(contexto: Context, id: Int, estado: EstadoPedido) {
            val intent = Intent(contexto, AvisosPedidoService::class.java)
                .putExtra("pedido", id)
                .putExtra("estado", estado.name)
            ContextCompat.startForegroundService(contexto, intent)
        }
    }
}
