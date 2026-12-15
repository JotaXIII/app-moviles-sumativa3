package cl.caparazonpizza

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.caparazonpizza.android.AvisosPedidoService
import cl.caparazonpizza.android.PedidosProvider
import cl.caparazonpizza.datos.Catalogo
import cl.caparazonpizza.modelo.Cliente
import cl.caparazonpizza.modelo.EstadoPedido
import cl.caparazonpizza.ui.ConfirmacionActivity
import cl.caparazonpizza.ui.InicioActivity
import cl.caparazonpizza.servicio.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PedidosIntegracionTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentacion.targetContext.applicationContext as PizzaApp
    private val repositorio = app.repositorio

    @Test
    fun registroDespachoYConsultaCompartida() {
        val cliente = Cliente("Cliente de prueba", "prueba@example.com", "+56 (912) 345-6789", "Avenida Central 100")
        val id = repositorio.registrar(cliente, 0, 2)
        assertEquals(EstadoPedido.EN_PREPARACION, repositorio.buscar(id)?.pedido?.estado)
        assertEquals(EstadoPedido.LISTO, repositorio.avanzar(id, EstadoPedido.EN_PREPARACION))
        assertEquals(EstadoPedido.EN_CAMINO, repositorio.avanzar(id, EstadoPedido.LISTO))
        assertNotNull(repositorio.buscar(id)?.pedido?.repartidor)
        assertEquals(EstadoPedido.ENTREGADO, repositorio.avanzar(id, EstadoPedido.EN_CAMINO))
        requireNotNull(app.contentResolver.query(PedidosProvider.uriPedido(id), null, null, null, null)).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Entregado", cursor.getString(cursor.getColumnIndexOrThrow("estado")))
            assertEquals(Catalogo.productos[0].nombre, cursor.getString(cursor.getColumnIndexOrThrow("producto")))
            assertEquals(2, cursor.getInt(cursor.getColumnIndexOrThrow("cantidad")))
            assertEquals(-1, cursor.getColumnIndex("correo"))
            assertEquals(-1, cursor.getColumnIndex("direccion"))
        }
        val lista = app.contentResolver.query(PedidosProvider.URI, arrayOf("_id"), null, null, null)
        assertNotNull(lista)
        requireNotNull(lista).use { assertTrue(it.count >= 1) }
    }

    @Test
    fun cancelacionCierraElPedidoYLiberaElRepartidor() {
        val cliente = Cliente("Cliente cancelado", "cancelado@example.com", "+56 (912) 345-6789", "Avenida Central 101")
        val id = repositorio.registrar(cliente, 1, 1)
        repositorio.avanzar(id, EstadoPedido.EN_PREPARACION)
        repositorio.avanzar(id, EstadoPedido.LISTO)
        repositorio.cancelar(id)
        val cancelado = requireNotNull(repositorio.buscar(id))
        assertFalse(cancelado.activo)
        assertEquals("Cancelado", cancelado.estado)
        assertTrue(runCatching { repositorio.avanzar(id, EstadoPedido.EN_CAMINO) }.isFailure)

        val siguiente = repositorio.registrar(cliente, 1, 1)
        repositorio.avanzar(siguiente, EstadoPedido.EN_PREPARACION)
        repositorio.avanzar(siguiente, EstadoPedido.LISTO)
        assertEquals(cancelado.pedido.repartidor?.nombre, repositorio.buscar(siguiente)?.pedido?.repartidor?.nombre)
        repositorio.cancelar(siguiente)
    }

    @Test
    fun filtroExternoResuelveLaConfirmacion() {
        val intent = Intent(Intent.ACTION_VIEW, ConfirmacionActivity.enlace(42))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(app.packageName)
        val destino = app.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        assertEquals(ConfirmacionActivity::class.java.name, destino?.activityInfo?.name)
    }

    @Test
    fun servicioPublicaElAvisoCuandoLaActividadEstaEnSegundoPlano() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentacion.uiAutomation.grantRuntimePermission(
                app.packageName, Manifest.permission.POST_NOTIFICATIONS
            )
        }
        val cliente = Cliente("Cliente en reparto", "reparto@example.com", "+56 9 1234 5678", "Avenida Central 102")
        val id = repositorio.registrar(cliente, 0, 1)
        repositorio.avanzar(id, EstadoPedido.EN_PREPARACION)
        val estado = repositorio.avanzar(id, EstadoPedido.LISTO)
        val gestor = app.getSystemService(NotificationManager::class.java)
        val inicio = instrumentacion.startActivitySync(
            Intent(app, InicioActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ) as InicioActivity
        try {
            synchronized(repositorio) {
                instrumentacion.runOnMainSync { AvisosPedidoService.iniciar(inicio, id, estado) }
                val comando = instrumentacion.uiAutomation.executeShellCommand("input keyevent KEYCODE_HOME")
                ParcelFileDescriptor.AutoCloseInputStream(comando).use { it.readBytes() }
                assertTrue(esperar {
                    var enSegundoPlano = false
                    instrumentacion.runOnMainSync {
                        enSegundoPlano = !inicio.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                    }
                    enSegundoPlano
                })
            }
            assertTrue(esperar {
                gestor.activeNotifications.any { aviso ->
                    aviso.tag == "pedidos" && aviso.id == id &&
                        aviso.notification.extras.getCharSequence(Notification.EXTRA_TITLE) == "Tu pedido está en camino"
                }
            })
        } finally {
            instrumentacion.runOnMainSync { inicio.finish() }
            gestor.cancel("pedidos", id)
            repositorio.cancelar(id)
        }
    }

    private fun esperar(condicion: () -> Boolean): Boolean {
        val limite = SystemClock.elapsedRealtime() + 5000
        do {
            if (condicion()) return true
            SystemClock.sleep(50)
        } while (SystemClock.elapsedRealtime() < limite)
        return false
    }

    @Test
    fun validacionDeFormulario() {
        assertTrue(Validadores.correoValido("nombre@example.com"))
        assertFalse(Validadores.correoValido("nombre@example"))
        assertNotNull(Validadores.formatearTelefono("+56 9 1234 5678"))
        assertNotNull(Validadores.formatearTelefono("+56 (912) 345-6789"))
        assertFalse(Validadores.cantidadValida(0))
        assertTrue(Validadores.cantidadValida(100))
        assertFalse(Validadores.cantidadValida(101))
    }
}
