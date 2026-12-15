# Caparazón Pizza

## Ejecución

Abre esta carpeta en Android Studio. Usa JDK 17, Android SDK Platform 35 y Android SDK Build-Tools 35.0.0. Sincroniza Gradle y ejecuta el módulo `app` en Android 8.0 o superior. Autoriza las notificaciones al abrir Pedidos.

## Estructura

| Paquete | Responsabilidad |
| --- | --- |
| `ui` | Actividades, pantallas Compose Material 3 y estado de presentación. |
| `modelo` y `servicio` | Modelos y validadores de la base Kotlin. |
| `datos` | Catálogo y repositorio SQLite compartido por las pantallas y los componentes Android. |
| `android` | Servicio y canales de notificación, proveedor de pedidos y receptor Wi‑Fi. |

## Integración

- El formulario registra al cliente y su pedido. El listado permite marcarlo listo, enviarlo, entregarlo o cancelarlo. El envío asigna un repartidor disponible y la entrega o cancelación lo vuelve a liberar.
- El servicio publica un aviso local al pasar a **En camino** o **Entregado**. Los avisos abren el detalle del pedido.
- El receptor actualiza los pedidos locales y publica un aviso al conectarse a Wi-Fi mientras el proceso de la app está activo.
- **Compartir** abre el selector de Android con el resumen, un enlace de confirmación y un permiso de lectura temporal para la URI del pedido seleccionado.
- `content://cl.caparazonpizza.pedidos/pedidos` expone una colección de solo lectura a apps firmadas con el mismo certificado que declaren `cl.caparazonpizza.permission.LEER_PEDIDOS`. La ruta `/pedidos/{id}` consulta un pedido. Las columnas son `_id`, `cliente`, `estado`, `producto` y `cantidad`.
- `caparazonpizza://pedidos/confirmacion/{id}` abre la confirmación de un pedido guardado en el dispositivo.

## Pruebas

Con un emulador o dispositivo conectado, ejecuta `gradlew.bat connectedDebugAndroidTest` en Windows o `./gradlew connectedDebugAndroidTest` en macOS o Linux. Usa un dispositivo de pruebas con una instalación nueva. Las pruebas agregan pedidos locales.

En el emulador Android 14 pasaron cinco pruebas instrumentadas de validación, gestión de pedidos, resolución del enlace, consultas al proveedor y ejecución del servicio con la actividad en segundo plano. También se comprobó la lectura de la colección desde una app autorizada, el rechazo a un cliente sin permiso y la lectura temporal de un pedido desde la app seleccionada al compartir.

Se verificó desde la interfaz el registro, la actualización y la cancelación de pedidos, la persistencia después de volver a abrir la app, y la actualización al reconectar el Wi-Fi con un pedido activo.

La carpeta `Evidencias` contiene las capturas del formulario, el listado, clientes, repartidores, el selector para compartir, el enlace de confirmación, ambos avisos del servicio y el receptor Wi-Fi. También muestra el inicio en pantalla compacta y en orientación horizontal.
