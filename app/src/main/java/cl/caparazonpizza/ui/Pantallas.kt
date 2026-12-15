package cl.caparazonpizza.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.caparazonpizza.R
import cl.caparazonpizza.datos.Catalogo
import cl.caparazonpizza.datos.PedidoRegistrado
import cl.caparazonpizza.modelo.EstadoPedido

@Composable
internal fun Marco(contenido: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding().fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 680.dp).fillMaxWidth()) { contenido() }
        }
    }
}

@Composable
internal fun Cabecera(titulo: String, volver: () -> Unit) {
    TextButton(onClick = volver, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("‹  Volver")
    }
    Text(titulo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun Pagina(titulo: String, volver: () -> Unit, contenido: @Composable ColumnScope.() -> Unit) {
    Marco {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Cabecera(titulo, volver)
            contenido()
        }
    }
}

@Composable
fun Inicio(pedidos: () -> Unit, clientes: () -> Unit, repartidores: () -> Unit) {
    Marco {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val margen = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
            if (maxWidth >= 600.dp) {
                Row(
                    modifier = margen,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Presentacion(Modifier.weight(1f))
                    Accesos(pedidos, clientes, repartidores, Modifier.weight(1f))
                }
            } else {
                val compacta = maxWidth < 360.dp || maxHeight < 680.dp
                Column(margen, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Presentacion(Modifier.fillMaxWidth(), compacta)
                    Accesos(pedidos, clientes, repartidores)
                }
            }
        }
    }
}

@Composable
private fun Presentacion(modifier: Modifier, compacta: Boolean = false) {
    val tipografia = MaterialTheme.typography
    val titulo = if (compacta) tipografia.displaySmall.copy(fontSize = 34.sp, lineHeight = 39.sp)
        else tipografia.displaySmall
    val resumen = if (compacta) tipografia.bodyMedium else tipografia.bodyLarge
    val logotipo = if (compacta) 72.dp else 96.dp
    val relleno = if (compacta) 18.dp else 28.dp
    val espacio = if (compacta) 12.dp else 16.dp
    Surface(modifier, color = Bosque, contentColor = Lima, shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = relleno),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(espacio)
        ) {
            Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(logotipo))
            Text(
                "Caparazón Pizza",
                style = titulo,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Gestiona los pedidos de la pizzería desde la preparación hasta la entrega.",
                color = Papel,
                style = resumen,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun Accesos(
    pedidos: () -> Unit,
    clientes: () -> Unit,
    repartidores: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Acceso("Pedidos", "Registra y actualiza pedidos", pedidos)
        Acceso("Clientes", "Consulta los clientes registrados", clientes)
        Acceso("Repartidores", "Revisa disponibilidad y entregas", repartidores)
    }
}

@Composable
private fun Acceso(titulo: String, descripcion: String, abrir: () -> Unit) {
    OutlinedButton(
        onClick = abrir,
        modifier = Modifier.fillMaxWidth().heightIn(min = 78.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Papel, contentColor = Bosque),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", color = Bosque, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun Pedidos(
    registros: List<PedidoRegistrado>,
    error: String?,
    operando: Boolean,
    volver: () -> Unit,
    nuevo: () -> Unit,
    avanzar: (PedidoRegistrado) -> Unit,
    cancelar: (PedidoRegistrado) -> Unit,
    compartir: (PedidoRegistrado) -> Unit
) {
    var pendiente by rememberSaveable { mutableStateOf<Int?>(null) }
    Marco {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Cabecera("Pedidos", volver)
                    Button(nuevo, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Nuevo pedido")
                    }
                    MensajeError(error)
                }
            }
            if (registros.isEmpty()) item {
                Ficha { Text("Aún no hay pedidos registrados.") }
            }
            items(registros, key = { it.pedido.id }) { registro ->
                TarjetaPedido(
                    registro,
                    operando,
                    { avanzar(registro) },
                    { pendiente = registro.pedido.id },
                    { compartir(registro) }
                )
            }
        }
    }

    val paraCancelar = registros.firstOrNull { it.pedido.id == pendiente && it.activo }
    if (paraCancelar != null) {
        AlertDialog(
            onDismissRequest = { pendiente = null },
            title = { Text("Cancelar pedido #${paraCancelar.pedido.id}") },
            text = { Text("El pedido de ${paraCancelar.pedido.cliente.nombre} quedará marcado como cancelado.") },
            confirmButton = {
                TextButton(onClick = {
                    pendiente = null
                    cancelar(paraCancelar)
                }) { Text("Cancelar pedido", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ pendiente = null }) { Text("Volver") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaPedido(
    registro: PedidoRegistrado,
    operando: Boolean,
    avanzar: () -> Unit,
    cancelar: () -> Unit,
    compartir: () -> Unit
) {
    val pedido = registro.pedido
    val item = pedido.items.single()
    Ficha {
        Text("Pedido #${pedido.id}", style = MaterialTheme.typography.labelLarge, color = Bosque)
        Text(pedido.cliente.nombre, style = MaterialTheme.typography.titleLarge)
        Estado(registro.estado, registro.cancelado)
        Text("${item.cantidad} × ${item.producto.nombre}")
        pedido.repartidor?.let { Text("Repartidor: ${it.nombre}", style = MaterialTheme.typography.bodyMedium) }
        HorizontalDivider()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (registro.activo) {
                val accion = when (pedido.estado) {
                    EstadoPedido.EN_PREPARACION -> "Marcar listo"
                    EstadoPedido.LISTO -> "Enviar pedido"
                    EstadoPedido.EN_CAMINO -> "Marcar entregado"
                    EstadoPedido.ENTREGADO -> ""
                }
                Button(onClick = avanzar, enabled = !operando) { Text(accion) }
                TextButton(onClick = cancelar, enabled = !operando) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.error)
                }
            }
            OutlinedButton(onClick = compartir) { Text("Compartir") }
        }
    }
}

@Composable
fun Clientes(registros: List<PedidoRegistrado>, volver: () -> Unit) {
    val clientes = registros.map { it.pedido.cliente }.distinct()
    Marco {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column { Cabecera("Clientes", volver) }
            }
            if (clientes.isEmpty()) item {
                Ficha { Text("Los clientes se registran al confirmar su primer pedido.") }
            }
            items(clientes) { cliente ->
                Ficha {
                    Text(cliente.nombre, style = MaterialTheme.typography.titleLarge)
                    Text(cliente.correo)
                    Text(cliente.telefono)
                    Text(cliente.direccion)
                }
            }
        }
    }
}

@Composable
fun Repartidores(registros: List<PedidoRegistrado>, volver: () -> Unit) {
    Pagina("Repartidores", volver) {
        Catalogo.repartidores.forEach { repartidor ->
            val enCurso = registros.firstOrNull { it.activo && it.pedido.repartidor?.nombre == repartidor.nombre }
            Ficha {
                Text(repartidor.nombre, style = MaterialTheme.typography.titleLarge)
                Estado(if (enCurso == null) "Disponible" else "En reparto")
                Text(repartidor.sector)
                Text(repartidor.contacto)
                if (enCurso != null) Text("Pedido #${enCurso.pedido.id}")
            }
        }
    }
}

@Composable
fun Confirmacion(
    id: Int?,
    registro: PedidoRegistrado?,
    cargado: Boolean,
    volver: () -> Unit,
    pedidos: () -> Unit
) {
    Pagina("Confirmación de pedido", volver) {
        when {
            id == null -> Ficha { Text("El enlace de confirmación es inválido.") }
            !cargado -> LinearProgressIndicator(Modifier.fillMaxWidth())
            registro == null -> Ficha { Text("No se encontró el pedido #$id.") }
            else -> Ficha {
                val item = registro.pedido.items.single()
                Text("Pedido #$id", style = MaterialTheme.typography.titleLarge)
                Estado(registro.estado, registro.cancelado)
                Text("${item.cantidad} × ${item.producto.nombre}")
            }
        }
        Button(pedidos, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Ver pedidos") }
    }
}

@Composable
internal fun Ficha(contenido: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Papel)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = contenido)
    }
}

@Composable
private fun Estado(estado: String, cancelado: Boolean = false) {
    val colores = MaterialTheme.colorScheme
    Text(
        estado,
        style = MaterialTheme.typography.labelLarge,
        color = if (cancelado) colores.onErrorContainer else colores.onPrimaryContainer,
        modifier = Modifier.background(
            if (cancelado) colores.errorContainer else colores.primaryContainer,
            MaterialTheme.shapes.small
        ).padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
internal fun MensajeError(error: String?) {
    if (error != null) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Text(error, modifier = Modifier.fillMaxWidth().padding(12.dp))
        }
    }
}
