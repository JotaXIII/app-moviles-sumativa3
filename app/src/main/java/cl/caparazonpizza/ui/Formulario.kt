package cl.caparazonpizza.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.caparazonpizza.datos.Catalogo
import cl.caparazonpizza.modelo.Cliente
import cl.caparazonpizza.servicio.Validadores

@Composable
fun Formulario(
    error: String?,
    operando: Boolean,
    volver: () -> Unit,
    confirmar: (Cliente, Int, Int) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var cantidad by rememberSaveable { mutableStateOf("1") }
    var producto by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }

    val telefonoNormalizado = Validadores.formatearTelefono(telefono)
    val numero = cantidad.toIntOrNull()?.takeIf(Validadores::cantidadValida)
    val correoValido = Validadores.correoValido(correo)
    val valido = nombre.isNotBlank() && correoValido && telefonoNormalizado != null &&
        direccion.isNotBlank() && numero != null

    Pagina("Nuevo pedido", volver) {
        Ficha {
            Text("Cliente", style = MaterialTheme.typography.titleLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo("Nombre", nombre, { nombre = it }, keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
                Campo(
                    "Correo electrónico", correo, { correo = it },
                    if (correo.isNotEmpty() && !correoValido) "Ingresa un correo válido." else null,
                    KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                Campo(
                    "Teléfono", telefono, { telefono = it },
                    if (telefono.isNotEmpty() && telefonoNormalizado == null) "Usa el formato +56 9 1234 5678." else null,
                    KeyboardOptions(keyboardType = KeyboardType.Phone),
                    sugerencia = "Ejemplo: +56 9 1234 5678"
                )
                Campo("Dirección", direccion, { direccion = it }, keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            }
        }
        Ficha {
            Text("Producto", style = MaterialTheme.typography.titleLarge)
            Box {
                OutlinedButton({ menu = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("${Catalogo.productos[producto].nombre}  ▾")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Catalogo.productos.forEachIndexed { indice, opcion ->
                        DropdownMenuItem(text = { Text(opcion.nombre) }, onClick = {
                            producto = indice
                            menu = false
                        })
                    }
                }
            }
            Campo(
                "Cantidad", cantidad, { cantidad = it },
                if (numero == null) "Ingresa una cantidad entre 1 y 100." else null,
                KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        MensajeError(error)
        Button(
            onClick = {
                val cliente = Cliente(nombre.trim(), correo.trim(), requireNotNull(telefonoNormalizado), direccion.trim())
                confirmar(cliente, producto, requireNotNull(numero))
            },
            enabled = valido && !operando,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Confirmar pedido") }
    }
}

@Composable
private fun Campo(
    titulo: String,
    valor: String,
    cambiar: (String) -> Unit,
    error: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    sugerencia: String? = null
) {
    val ayuda = error ?: sugerencia
    OutlinedTextField(
        value = valor,
        onValueChange = cambiar,
        label = { Text(titulo) },
        singleLine = true,
        isError = error != null,
        supportingText = ayuda?.let { { Text(it) } },
        keyboardOptions = keyboard,
        modifier = Modifier.fillMaxWidth()
    )
}

