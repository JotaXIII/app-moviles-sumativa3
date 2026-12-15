package cl.caparazonpizza.datos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.getIntOrNull
import cl.caparazonpizza.android.PedidosProvider
import cl.caparazonpizza.modelo.Categoria
import cl.caparazonpizza.modelo.Cliente
import cl.caparazonpizza.modelo.ComboAlcantarilla
import cl.caparazonpizza.modelo.EstadoPedido
import cl.caparazonpizza.modelo.ItemPedido
import cl.caparazonpizza.modelo.Pedido
import cl.caparazonpizza.modelo.PizzaMutante
import cl.caparazonpizza.modelo.Producto
import cl.caparazonpizza.modelo.Repartidor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

object Catalogo {
    val productos = listOf(
        PizzaMutante("Mutante Suprema", 8990.toBigDecimal(), mapOf("masa" to 1, "queso" to 2, "pepperoni" to 1)),
        ComboAlcantarilla("Combo Subterráneo", 11990.toBigDecimal(), mapOf("masa" to 1, "queso" to 1, "bebida" to 1)),
        Producto("Bebida Lima", Categoria.BEBIDA, 1800.toBigDecimal())
    )

    val repartidores = listOf(
        Repartidor("Atlas", "+56 (911) 111-1111", "Centro"),
        Repartidor("Nébula", "+56 (922) 222-2222", "Norte")
    )
}

data class PedidoRegistrado(val pedido: Pedido, val cancelado: Boolean) {
    val estado: String get() = if (cancelado) "Cancelado" else pedido.estado.descripcion
    val activo: Boolean get() = !cancelado && pedido.estado != EstadoPedido.ENTREGADO
}

class PedidosRepositorio(contexto: Context) {
    private val contexto = contexto.applicationContext
    private val base = object : SQLiteOpenHelper(this.contexto, "pedidos.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE pedidos (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    cliente TEXT NOT NULL, correo TEXT NOT NULL,
                    telefono TEXT NOT NULL, direccion TEXT NOT NULL,
                    producto INTEGER NOT NULL, cantidad INTEGER NOT NULL,
                    fecha TEXT NOT NULL, estado TEXT NOT NULL,
                    cancelado INTEGER NOT NULL DEFAULT 0, repartidor INTEGER
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    private val lista = MutableStateFlow<List<PedidoRegistrado>>(emptyList())
    val pedidos = lista.asStateFlow()

    @Synchronized
    fun refrescar(): Int {
        val registros = base.readableDatabase.query(
            "pedidos", null, null, null, null, null, "_id DESC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(leer(cursor))
            }
        }
        lista.value = registros
        return registros.count { it.activo }
    }

    @Synchronized
    fun registrar(cliente: Cliente, producto: Int, cantidad: Int): Int {
        require(producto in Catalogo.productos.indices)
        require(cantidad in 1..100)
        val valores = ContentValues().apply {
            put("cliente", cliente.nombre)
            put("correo", cliente.correo)
            put("telefono", cliente.telefono)
            put("direccion", cliente.direccion)
            put("producto", producto)
            put("cantidad", cantidad)
            put("fecha", LocalDate.now().toString())
            put("estado", EstadoPedido.EN_PREPARACION.name)
        }
        val id = base.writableDatabase.insertOrThrow("pedidos", null, valores).toInt()
        publicar(id)
        return id
    }

    @Synchronized
    fun buscar(id: Int): PedidoRegistrado? =
        base.readableDatabase.query(
            "pedidos", null, "_id = ?", arrayOf(id.toString()), null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) leer(cursor) else null
        }

    @Synchronized
    fun avanzar(id: Int, estadoActual: EstadoPedido): EstadoPedido {
        val registro = buscar(id) ?: error("El pedido no existe.")
        check(registro.activo && registro.pedido.estado == estadoActual) { "El estado del pedido cambió." }
        val nuevo = EstadoPedido.entries[estadoActual.ordinal + 1]
        val valores = ContentValues().apply {
            put("estado", nuevo.name)
            if (nuevo == EstadoPedido.EN_CAMINO) {
                refrescar()
                val ocupados = lista.value.filter(PedidoRegistrado::activo)
                    .mapNotNull { it.pedido.repartidor?.nombre }.toSet()
                val disponible = Catalogo.repartidores.indexOfFirst { it.nombre !in ocupados }
                check(disponible >= 0) { "No hay repartidores disponibles." }
                put("repartidor", disponible)
            }
        }
        base.writableDatabase.update("pedidos", valores, "_id = ?", arrayOf(id.toString()))
        publicar(id)
        return nuevo
    }

    @Synchronized
    fun cancelar(id: Int) {
        val registro = buscar(id) ?: error("El pedido no existe.")
        check(registro.activo) { "El pedido ya está cerrado." }
        val valores = ContentValues().apply { put("cancelado", 1) }
        base.writableDatabase.update("pedidos", valores, "_id = ?", arrayOf(id.toString()))
        publicar(id)
    }

    private fun publicar(id: Int) {
        refrescar()
        contexto.contentResolver.notifyChange(PedidosProvider.URI, null)
        contexto.contentResolver.notifyChange(PedidosProvider.uriPedido(id), null)
    }

    private fun leer(cursor: Cursor): PedidoRegistrado {
        fun texto(columna: String) = cursor.getString(cursor.getColumnIndexOrThrow(columna))
        fun entero(columna: String) = cursor.getInt(cursor.getColumnIndexOrThrow(columna))
        val pedido = Pedido(
            id = entero("_id"),
            cliente = Cliente(texto("cliente"), texto("correo"), texto("telefono"), texto("direccion")),
            items = listOf(ItemPedido(Catalogo.productos[entero("producto")], entero("cantidad"))),
            fecha = LocalDate.parse(texto("fecha")),
            estadoInicial = EstadoPedido.valueOf(texto("estado")),
            repartidor = cursor.getIntOrNull(cursor.getColumnIndexOrThrow("repartidor"))
                ?.let(Catalogo.repartidores::get)
        )
        return PedidoRegistrado(pedido, entero("cancelado") == 1)
    }
}
