# PizzeriaApp: semana 9 (EFT, forma B)

Este documento resume cómo la app cumple la pauta de la semana 9, qué cambió desde la semana 8 (incluida la retroalimentación), cómo generar el APK y un guion para el video del paso 9.

Todas las cuentas, correos y datos de este documento son ficticios y solo sirven para probar la app.

## 1. Cobertura de la pauta y la rúbrica

| Requisito de la pauta | Estado | Dónde está |
|---|---|---|
| Inicio de sesión del personal | Cubierto | `AccesoActivity`, `AccesoScreen`, `AutenticacionViewModel`, `datos/.../autenticacion/ServicioAutenticacion.kt` |
| Recuperación de contraseña | Cubierto: código de 6 dígitos por notificación, válido 10 minutos | Mismos archivos; canal de notificación "cuenta" |
| CRUD de pedidos (tipo, ingredientes, tamaño, preferencias de entrega, estados, eliminar) | Cubierto | `NuevoPedidoScreen`, `PedidosScreen`, `ComponentesPedido.kt`, `RepositorioPizzeria` |
| CRUD de clientes (nombre, teléfono, dirección, preferencias de compra) | Cubierto: crear, editar, eliminar y ver historial | `ClientesScreen`, `RegistroViewModel` |
| Asignar repartidores y ver el estado en tiempo real | Cubierto (ya venía de la semana 8) y se suma el aviso de entrega próxima | `RepartidoresActivity`, `SeguimientoPedidosService` |
| Notificaciones automáticas: estado del pedido, entrega próxima, promociones | Cubierto, más aviso de stock bajo | `datos/.../avisos/ReglasNotificacion.kt`, `Notificaciones.kt` |
| Acceso del cliente a estado, historial y promociones | Cubierto: portal del cliente con 3 pestañas | `PortalClienteActivity`, `PortalClienteScreen` |
| Filtros y ordenamiento | Cubierto en pedidos, clientes e historial | `datos/.../consultas/`, `PedidosScreen`, `ClientesScreen`, `HistorialScreen` |
| Historial (bitácora) de actividades con seguimiento y filtros | Cubierto: se guarda en SQLite, con búsqueda, categorías y filtro por pedido o cliente | `datos/.../bitacora/`, `AlmacenActividadesSqlite`, `HistorialScreen` |
| Interfaz variada | Cubierto: tarjetas, pestañas, chips, diálogos, menú, barras de progreso | `ui/` |
| Animaciones Fade In / Fade Out | Cubierto: transiciones entre Activities y fades dentro de las pantallas | `res/anim`, `AnimatedContent`, `AnimatedVisibility`, `animateItem` |
| Arquitectura MVVM | Cubierto | `viewmodel/`, `ui/`, `datos/` |
| Colecciones | Cubierto: listas, mapas y conjuntos en filtros, conteos y bitácora | `ConsultasPedidos`, `ConsultasClientes`, `Bitacora` |
| Manejo de errores | Cubierto: mensajes en pantalla y registro de errores en la bitácora | `BaseViewModel`, `ContenedorPizzeria.registrarError`, servicio y receptor |
| Optimización | Cubierto: trabajo pesado en `Dispatchers.IO`, listas perezosas con claves | `BaseViewModel`, `LazyColumn` |

| Criterio de la rúbrica | Peso | Cómo se muestra |
|---|---|---|
| Autenticación | 10 % | Ingreso correcto e incorrecto, bloqueo tras 5 intentos, recuperación con código |
| CRUD | 15 % | Clientes y pedidos con crear, ver, editar y eliminar |
| Bitácora con seguimiento y filtros | 15 % | Pantalla Historial y botón Historial en cada pedido y cliente |
| Notificaciones | 10 % | Estado, entrega próxima, promoción del día, stock bajo y código de recuperación |
| Interfaz | 10 % | Pantallas nuevas con Material 3 |
| Animaciones | 10 % | Fades entre pantallas, formularios, filtros, listas y pestañas |
| Errores | 10 % | Validaciones, mensajes claros y errores guardados en la bitácora |
| Optimización | 5 % | Corrutinas en IO, `LazyColumn` con claves, cálculos en el módulo `datos` |

## 2. Retroalimentación de la semana 8

1. **`goAsync()` en `ConectividadReceiver`.** El receptor ahora llama a `goAsync()` y sincroniza dentro de `CoroutineScope(Dispatchers.IO).launch { try { ... } finally { pendiente.finish() } }`, tal como se pidió. Si falla, registra el error con `Log.e` y lo deja en la bitácora. Cuando `onReceive` se llama directamente (como en `ConectividadReceiverTest`), `goAsync()` devuelve `null`; en ese caso sincroniza en el mismo hilo en vez de llamar a `finish()` sobre un valor nulo, lo que antes cerraba el proceso de pruebas.
2. **Registrar excepciones al finalizar una entrega.** `SeguimientoPedidosService.completarEntrega` captura `IllegalStateException`, `IllegalArgumentException` y cualquier otra `Exception` por separado, las registra con `Log.w` o `Log.e` y guarda el error en la bitácora con el número del pedido. El ciclo de revisión deja pasar `CancellationException` para no romper la cancelación de corrutinas.
3. **Limitar los datos personales del Content Provider.** `PedidosProvider` ya no comparte correo, teléfono ni dirección. El nombre del cliente sale abreviado ("Ana P."). Se agregó la prueba `noComparteDatosPersonalesDelCliente`.
4. **Mejor manejo de excepciones al finalizar entregas.** Además del punto 2, un error en un pedido ya no detiene el seguimiento de los demás.

## 3. Cambios por requisito

**Autenticación y sesión**
- La app parte en `AccesoActivity` (es la nueva pantalla de inicio en el manifest). `MainActivity` quedó sin `intent-filter` y solo se abre con sesión.
- Las contraseñas se guardan con PBKDF2 y sal, nunca en texto plano. Tras 5 intentos fallidos la cuenta se bloquea 5 minutos.
- El mensaje de error es el mismo si el correo no existe o si la clave es incorrecta, para no revelar qué correos están registrados.
- La sesión dura 8 horas. Todas las pantallas del personal revisan la sesión y el rol; sin sesión vuelven al inicio de sesión. El menú superior muestra quién está conectado y tiene "Cerrar sesión".
- Cada cliente registrado tiene una cuenta de rol Cliente. La primera vez usa "¿Olvidaste tu contraseña?" para crearla con el código.

**Pedidos**
- Nuevo pedido: tamaño (Personal, Mediana, Familiar, que cambia el precio) y preferencias de entrega (franja horaria, sin contacto e instrucciones de hasta 120 caracteres).
- Lista de pedidos: búsqueda, filtros por estado, tamaño, fecha, comuna y total mínimo, y orden por fecha, total o cliente.
- Cada pedido se puede editar (preferencias de entrega mientras no sale), eliminar (con confirmación; no se puede si está listo o en camino, y si estaba en preparación se devuelven sus ingredientes) y ver su historial.

**Clientes**
- Se agregan las preferencias de compra (hasta 200 caracteres).
- Editar y eliminar clientes. No se puede eliminar un cliente con pedidos en curso.
- Lista con búsqueda, filtro por comuna, "con pedidos en curso" y orden; cada tarjeta muestra total de pedidos y total gastado.

**Bitácora**
- Cada acción queda registrada en SQLite con fecha, categoría, descripción y usuario: sesiones, clientes, pedidos, entregas, notificaciones y errores.
- La pantalla Historial tiene búsqueda, chips por categoría y filtro fijo por pedido o cliente.

**Notificaciones automáticas**
- Cambio de estado del pedido, entrega próxima (al 75 % del trayecto), promoción vigente (una vez al día al iniciar sesión), stock bajo y código de recuperación.

**Portal del cliente**
- Pestañas Mis pedidos (con avance en vivo), Historial y Promociones.

**Base de datos**
- Versión 3 con las tablas `cuentas` y `actividades`. La migración desde la versión 2 no borra pedidos ni borradores.

## 4. Pruebas

| Módulo | Tipo | Aprobadas |
|---|---|---:|
| datos | Unitarias | 318 |
| utilidades | Unitarias | 27 |
| app | Unitarias | 1 |
| app | Instrumentadas | 54 |
| Total | | 400 |

Resultados de los reportes incluidos en el ZIP de semana 9; no sustituyen la validación manual de la EFT.

```powershell
.\gradlew.bat :datos:test :utilidades:test :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

## 5. Cómo generar el APK en Android Studio

1. Abre la carpeta `PizzeriaApp` con **File > Open** y espera a que termine **Gradle Sync**.
2. Si aparece un error de sincronización, acepta instalar el SDK o las herramientas que pida Android Studio.
3. Prueba la app primero con el botón **Run** sobre un emulador.
4. Para el APK de prueba: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Cuando termine, haz clic en **locate** en el aviso. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`.
6. Si te piden un APK firmado: **Build > Generate Signed Bundle / APK > APK**, crea o elige un keystore, elige la variante `release` y termina. Queda en `app/release/`.

Desde la terminal también sirve `./gradlew assembleDebug`.

## 6. Cuentas de demostración (ficticias)

| Rol | Correo | Contraseña |
|---|---|---|
| Administración | `admin@pizzeria.example` | `Pizzeria2026` |
| Personal de cocina | `cocina@pizzeria.example` | `Pizzeria2026` |
| Cliente | El correo del cliente que registres | Se crea con "¿Olvidaste tu contraseña?" |

## 7. Guion del video (paso 9, entre 5 y 10 minutos)

Antes de grabar: desinstala la app del emulador para partir limpio, ten a mano las cuentas de la sección 6 y deja visible la bandeja de notificaciones. Usa datos ficticios, por ejemplo la clienta "Valentina Rojas", `valentina.rojas@correo.example`, teléfono `+56 9 1234 5678`.

| Tiempo | Qué mostrar | Qué decir |
|---|---|---|
| 0:00 a 0:30 | Portada: nombre, asignatura y la app abierta en el inicio de sesión | "Presento PizzeriaApp, una app Android con Kotlin, Compose y MVVM para gestionar una pizzería." |
| 0:30 a 1:45 | **Autenticación.** Ingresa con `admin@pizzeria.example` y una clave mala: aparece el error. Luego "¿Olvidaste tu contraseña?" con `cocina@pizzeria.example`, muestra la notificación con el código, escribe una clave nueva y entra con ella. Cierra sesión y entra como administración. | "El error no dice si el correo existe. Tras 5 intentos la cuenta se bloquea 5 minutos. El código dura 10 minutos y la contraseña se protege mediante derivación PBKDF2 con sal." |
| 1:45 a 3:15 | **CRUD de clientes.** Registra a Valentina con preferencias de compra, edítala (por ejemplo, cambia el teléfono), muestra la búsqueda y el filtro por comuna. | "Cada cliente queda con una cuenta propia para el portal." |
| 3:15 a 4:45 | **CRUD de pedidos.** Crea un pedido para Valentina: productos, tamaño Familiar (el total cambia), franja horaria, sin contacto e instrucciones. Muestra la notificación del pedido registrado. En la lista, abre filtros avanzados (estado, tamaño, fecha, orden por total) y edita las preferencias de entrega. Intenta eliminar a Valentina: la app no lo permite porque tiene un pedido en curso. Crea un segundo pedido y elimínalo mientras está en preparación. | "Un pedido listo o en camino no se puede eliminar; al eliminar uno en preparación vuelven sus ingredientes al inventario." |
| 4:45 a 6:00 | **Registro de actividad e historial.** Abre Historial desde el menú: muestra las entradas de sesión, clientes y pedidos. Filtra por la categoría Pedido y busca por el nombre de Valentina. Desde la tarjeta de un pedido, abre su historial y quita el filtro. | "La bitácora se guarda en SQLite y también registra los errores." |
| 6:00 a 7:15 | **Notificaciones automáticas y repartidores.** Marca un pedido como listo y asígnale un repartidor. Muestra la barra de avance, la notificación de "en camino", la de entrega próxima y la de entregado. Menciona la promoción del día que apareció al iniciar sesión. | "El seguimiento corre en un servicio en primer plano y sigue con la app en segundo plano." |
| 7:15 a 8:15 | **Portal del cliente.** Cierra sesión, entra como Valentina (crea su clave con el código) y muestra las pestañas Mis pedidos, Historial y Promociones. | "El cliente solo ve sus propios pedidos y su historial." |
| 8:15 a 9:00 | **Interfaz y animaciones.** Recorre el menú, el tema oscuro si lo tienes activo, y muestra los fades entre pantallas, al cambiar de formulario en el inicio de sesión, al abrir filtros y al cambiar de pestaña. | "Las transiciones usan Fade In y Fade Out." |
| 9:00 a 9:45 | **Errores y cierre.** Muestra una validación (correo mal escrito o cantidad 0), apaga el Wi-Fi y vuelve a encenderlo para la sincronización, y abre la categoría Error del historial. Cierra con lo aprendido. | "Los errores se muestran con mensajes claros y quedan en la bitácora; el receptor usa goAsync como se pidió en la retroalimentación." |

## 8. Límites conocidos

- Si alguien abre un enlace `pizzeriaapp://pedido/{id}` sin sesión, la app lo manda al inicio de sesión y no vuelve al pedido después de entrar.
- La primera vez que se abre la app se crean las cuentas de demostración; derivar los hashes de sus contraseñas tarda un momento en el arranque.
- El código de recuperación llega como notificación del propio teléfono (no hay servidor de correo). Si el permiso de notificaciones está negado, la app lo muestra en un diálogo.

- La recuperación local es una simulación académica: no verifica la identidad mediante un canal independiente. Las notificaciones no son push remotas. El permiso del Content Provider no identifica individualmente al cliente.

## Evidencias previstas de la semana 9

Las evidencias de la semana 9 incluyen 14 capturas de pantalla que documentan las funcionalidades implementadas y los resultados de las pruebas automatizadas.

| Archivo previsto | Contenido |
|---|---|
| `01-inicio-sesion.PNG` | Inicio de sesión |
| `02-credenciales-invalidas.PNG` | Acceso fallido |
| `03-recuperacion-contrasena.PNG` | Restablecimiento de contraseña |
| `04-menu-personal.PNG` | Menú autorizado |
| `05-gestion-clientes.PNG` | Gestión de clientes |
| `06-registro-pedido.PNG` | Tamaño y preferencias de entrega |
| `07-filtros-pedidos.PNG` | Filtros y orden |
| `08-historial-actividades.PNG` | Bitácora |
| `09-notificaciones.PNG` | Avisos automáticos |
| `10-portal-cliente.PNG` | Portal del cliente |
| `11a-pruebas-unitarias-datos.PNG` | 318 pruebas de datos |
| `11b-pruebas-unitarias-utilidades.PNG` | 27 pruebas de utilidades |
| `11c-pruebas-unitarias-app.PNG` | 1 prueba de app |
| `12-pruebas-instrumentadas.PNG` | 54 pruebas instrumentadas |

