package cl.caparazonpizza.android

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cl.caparazonpizza.PizzaApp

class PedidosProvider : ContentProvider() {
    private val rutas = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTORIDAD, "pedidos", LISTA)
        addURI(AUTORIDAD, "pedidos/#", PEDIDO)
    }

    override fun onCreate() = true

    override fun getType(uri: Uri): String = when (rutas.match(uri)) {
        LISTA -> "${ContentResolver.CURSOR_DIR_BASE_TYPE}/vnd.caparazonpizza.pedido"
        PEDIDO -> "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/vnd.caparazonpizza.pedido"
        else -> throw IllegalArgumentException("Ruta de pedidos inválida.")
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        require(selection == null && selectionArgs == null && sortOrder == null) {
            "Usa la URI de un pedido para consultar por identificador."
        }
        val app = requireNotNull(context).applicationContext as PizzaApp
        val repositorio = app.repositorio
        val registros = when (rutas.match(uri)) {
            LISTA -> {
                repositorio.refrescar()
                repositorio.pedidos.value
            }
            PEDIDO -> listOfNotNull(uri.lastPathSegment?.toIntOrNull()?.let(repositorio::buscar))
            else -> throw IllegalArgumentException("Ruta de pedidos inválida.")
        }
        val columnas = projection?.toList() ?: COLUMNAS
        require(columnas.all { it in COLUMNAS }) { "Columna de pedidos inválida." }
        return MatrixCursor(columnas.toTypedArray(), registros.size).apply {
            registros.forEach { registro ->
                val pedido = registro.pedido
                val item = pedido.items.single()
                val datos = mapOf(
                    "_id" to pedido.id,
                    "cliente" to pedido.cliente.nombre,
                    "estado" to registro.estado,
                    "producto" to item.producto.nombre,
                    "cantidad" to item.cantidad
                )
                addRow(columnas.map(datos::get))
            }
            setNotificationUri(app.contentResolver, uri)
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException("Los pedidos compartidos son de solo lectura.")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Los pedidos compartidos son de solo lectura.")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Los pedidos compartidos son de solo lectura.")

    companion object {
        const val AUTORIDAD = "cl.caparazonpizza.pedidos"
        private const val LISTA = 1
        private const val PEDIDO = 2
        private val COLUMNAS = listOf("_id", "cliente", "estado", "producto", "cantidad")
        val URI: Uri = Uri.parse("content://$AUTORIDAD/pedidos")

        fun uriPedido(id: Int): Uri = ContentUris.withAppendedId(URI, id.toLong())
    }
}
