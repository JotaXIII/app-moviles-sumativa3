package cl.caparazonpizza.ui

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.caparazonpizza.PizzaApp
import cl.caparazonpizza.android.Avisos
import cl.caparazonpizza.android.AvisosPedidoService
import cl.caparazonpizza.android.PedidosProvider
import cl.caparazonpizza.datos.PedidoRegistrado
import cl.caparazonpizza.modelo.EstadoPedido

abstract class PizzaActivity : ComponentActivity() {
    protected val modelo: PedidosViewModel by viewModels {
        PedidosViewModel.fabrica((application as PizzaApp).repositorio)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
    }

    protected fun mostrar(pantalla: @Composable () -> Unit) {
        setContent { TemaPizza { pantalla() } }
    }

    protected fun abrir(actividad: Class<out ComponentActivity>) {
        startActivity(Intent(this, actividad))
    }

    protected fun informar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}

class InicioActivity : PizzaActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar {
            Inicio(
                pedidos = { abrir(PedidosActivity::class.java) },
                clientes = { abrir(ClientesActivity::class.java) },
                repartidores = { abrir(RepartidoresActivity::class.java) }
            )
        }
    }
}

class PedidosActivity : PizzaActivity() {
    private val permisoAvisos = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (!concedido) informar("Puedes habilitar las notificaciones en Ajustes.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar {
            val pedidos = modelo.pedidos.collectAsStateWithLifecycle().value
            val error = modelo.error.collectAsStateWithLifecycle().value
            val operando = modelo.operando.collectAsStateWithLifecycle().value
            Pedidos(
                pedidos, error, operando, ::finish,
                nuevo = { abrir(FormularioActivity::class.java) },
                avanzar = { registro ->
                    modelo.avanzar(registro) { estado -> notificar(registro.pedido.id, estado) }
                },
                cancelar = modelo::cancelar,
                compartir = ::compartir
            )
        }
        if (Build.VERSION.SDK_INT >= 33 && !Avisos.tienePermiso(this)) {
            val preferencias = getSharedPreferences("avisos", MODE_PRIVATE)
            if (!preferencias.getBoolean("permisoSolicitado", false)) {
                preferencias.edit().putBoolean("permisoSolicitado", true).apply()
                permisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun notificar(id: Int, estado: EstadoPedido) {
        if (estado == EstadoPedido.EN_CAMINO || estado == EstadoPedido.ENTREGADO) {
            runCatching { AvisosPedidoService.iniciar(this, id, estado) }.onFailure {
                informar("No se pudo iniciar el aviso del pedido #$id.")
            }
        }
    }

    private fun compartir(registro: PedidoRegistrado) {
        val pedido = registro.pedido
        val item = pedido.items.single()
        val uri = PedidosProvider.uriPedido(pedido.id)
        val texto = """
            Caparazón Pizza · Pedido #${pedido.id}
            Cliente: ${pedido.cliente.nombre}
            Pedido: ${item.cantidad} × ${item.producto.nombre}
            Estado: ${registro.estado}
            ${ConfirmacionActivity.enlace(pedido.id)}
        """.trimIndent()
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Caparazón Pizza · Pedido #${pedido.id}")
            putExtra(Intent.EXTRA_TEXT, texto)
            clipData = ClipData.newRawUri("Pedido #${pedido.id}", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(envio, "Compartir pedido"))
    }
}

class FormularioActivity : PizzaActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar {
            val error = modelo.error.collectAsStateWithLifecycle().value
            val operando = modelo.operando.collectAsStateWithLifecycle().value
            Formulario(error, operando, ::finish) { cliente, producto, cantidad ->
                modelo.registrar(cliente, producto, cantidad) {
                    informar("Pedido confirmado.")
                    finish()
                }
            }
        }
    }
}

class ClientesActivity : PizzaActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar { Clientes(modelo.pedidos.collectAsStateWithLifecycle().value, ::finish) }
    }
}

class RepartidoresActivity : PizzaActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mostrar { Repartidores(modelo.pedidos.collectAsStateWithLifecycle().value, ::finish) }
    }
}

class ConfirmacionActivity : PizzaActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.data?.takeIf {
            it.scheme == "caparazonpizza" && it.host == "pedidos" &&
                it.pathSegments.size == 2 && it.pathSegments[0] == "confirmacion"
        }?.lastPathSegment?.toIntOrNull()?.takeIf { it > 0 }
        mostrar {
            val pedidos = modelo.pedidos.collectAsStateWithLifecycle().value
            val cargado = modelo.cargado.collectAsStateWithLifecycle().value
            val pedido = pedidos.firstOrNull { it.pedido.id == id }
            Confirmacion(id, pedido, cargado, ::finish) {
                abrir(PedidosActivity::class.java)
                finish()
            }
        }
    }

    companion object {
        fun enlace(id: Int): Uri = Uri.parse("caparazonpizza://pedidos/confirmacion/$id")

        fun intent(contexto: Context, id: Int): Intent =
            Intent(contexto, ConfirmacionActivity::class.java).setData(enlace(id))
    }
}
