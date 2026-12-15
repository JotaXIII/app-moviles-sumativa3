package cl.caparazonpizza.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.caparazonpizza.datos.PedidoRegistrado
import cl.caparazonpizza.datos.PedidosRepositorio
import cl.caparazonpizza.modelo.Cliente
import cl.caparazonpizza.modelo.EstadoPedido
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PedidosViewModel(private val repositorio: PedidosRepositorio) : ViewModel() {
    val pedidos = repositorio.pedidos

    private val mensaje = MutableStateFlow<String?>(null)
    val error = mensaje.asStateFlow()

    private val procesando = MutableStateFlow(false)
    val operando = procesando.asStateFlow()

    private val lecturaInicial = MutableStateFlow(false)
    val cargado = lecturaInicial.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repositorio.refrescar() }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mensaje.value = "No se pudieron cargar los pedidos."
            } finally {
                lecturaInicial.value = true
            }
        }
    }

    fun registrar(cliente: Cliente, producto: Int, cantidad: Int, confirmado: () -> Unit) {
        operar({ repositorio.registrar(cliente, producto, cantidad) }) { confirmado() }
    }

    fun avanzar(registro: PedidoRegistrado, confirmado: (EstadoPedido) -> Unit) {
        operar({ repositorio.avanzar(registro.pedido.id, registro.pedido.estado) }, confirmado)
    }

    fun cancelar(registro: PedidoRegistrado) {
        operar({ repositorio.cancelar(registro.pedido.id) }) {}
    }

    private fun <T> operar(accion: () -> T, confirmado: (T) -> Unit) {
        if (procesando.value) return
        procesando.value = true
        mensaje.value = null
        viewModelScope.launch {
            try {
                confirmado(withContext(Dispatchers.IO) { accion() })
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalStateException) {
                mensaje.value = error.message ?: "No se pudo actualizar el pedido."
            } catch (_: Exception) {
                mensaje.value = "No se pudo actualizar el pedido. Inténtalo nuevamente."
            } finally {
                procesando.value = false
            }
        }
    }

    companion object {
        fun fabrica(repositorio: PedidosRepositorio) = viewModelFactory {
            initializer { PedidosViewModel(repositorio) }
        }
    }
}
