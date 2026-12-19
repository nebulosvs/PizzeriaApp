
# PizzeriaApp

Aplicación móvil Android desarrollada en Kotlin y Jetpack Compose para la gestión integral de una pizzería.

El sistema permite administrar clientes, consultar productos, registrar pedidos, controlar el inventario y gestionar la asignación de repartidores, integrando reglas de negocio, validaciones, programación orientada a objetos y una interfaz gráfica moderna y adaptativa.

Proyecto desarrollado para la asignatura **Desarrollo de Aplicaciones Móviles I (PMY2201)** de Duoc UC, correspondiente a las actividades de las semanas 4 a 9.

Las secciones 1 a 20 describen la base construida en las semanas 4 a 6, actualizada al estado actual del código. Lo nuevo de las semanas 9 y 8 está en las dos secciones siguientes, y las correcciones de las semanas 6 y 7 en [Correcciones de las semanas 6 y 7](#correcciones-de-las-semanas-6-y-7).

## Semana 9: evaluación final (EFT)

La semana 9 agrega inicio de sesión con recuperación de contraseña, CRUD completo de clientes y pedidos (con tamaño y preferencias de entrega), filtros y orden, historial de actividades, notificaciones automáticas y un portal para clientes. También aplica la retroalimentación de la semana 8 (`goAsync()` en el receptor, registro de excepciones al finalizar entregas y menos datos personales en el Content Provider).

El detalle, la tabla de cobertura de la pauta, los pasos para generar el APK, las cuentas de demostración y el guion del video están en [docs/SEMANA9.md](docs/SEMANA9.md).

Cuentas de demostración (ficticias): `admin@pizzeria.example` y `cocina@pizzeria.example`, ambas con la contraseña `Pizzeria2026`.

### Resultados y alcance de la EFT

Los reportes incluidos en la copia de semana 9 registran **400 pruebas aprobadas**: 346 unitarias (318 de datos, 27 de utilidades y 1 de app) y 54 instrumentadas. La validación manual final, la grabación en Kaltura y la instalación limpia del APK quedan pendientes.

La autenticación es local: PBKDF2 con sal protege las contraseñas almacenadas, pero el código de recuperación se entrega en el mismo dispositivo y no acredita identidad por un canal independiente. Las notificaciones son locales, no push remotas. El Content Provider minimiza los datos personales, pero su permiso de lectura no equivale a autorización por cliente.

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

## Semana 8: componentes de Android, interfaz e intents

En la semana 8 la aplicación pasó de una sola Activity a una app con varios componentes de Android que trabajan juntos: Activities, un servicio en segundo plano, un Content Provider, un Broadcast Receiver e intents explícitos, implícitos y con filtro. Los pedidos ahora se guardan en el teléfono y siguen ahí al cerrar la app.

### Componentes de Android (paso 1)

| Componente | Qué hace | Archivo |
|---|---|---|
| 9 Activities | Cada pantalla es una Activity: menú principal, pedidos, nuevo pedido, clientes, repartidores, productos, inventario, resumen y confirmación de pedido. Todas comparten la barra superior y el tema. | `app/.../MainActivity.kt`, `app/.../actividades/` |
| Servicio en primer plano | `SeguimientoPedidosService` sigue los pedidos "En camino": avisa con una notificación que el pedido salió, muestra el avance y, al terminar el trayecto, marca la entrega y notifica que el pedido llegó. Sigue funcionando con la app en segundo plano y se detiene solo cuando no quedan entregas. | `app/.../servicio/SeguimientoPedidosService.kt`, `app/.../notificaciones/Notificaciones.kt` |
| Content Provider | `PedidosProvider` comparte los pedidos con otras apps en `content://com.example.pizzeriaapp.pedidos/pedidos`. Es de solo lectura y exige el permiso `LEER_PEDIDOS` (nivel *dangerous*, el usuario debe aceptarlo); escribir exige `ESCRIBIR_PEDIDOS` (nivel *signature*). | `app/.../proveedor/PedidosProvider.kt`, `PedidosContract.kt` |
| Broadcast Receiver | `ConectividadReceiver` sincroniza los pedidos cuando vuelve el Wi-Fi y avisa cuántos se enviaron. Se declara en el manifest con un `intent-filter`. | `app/.../receptor/ConectividadReceiver.kt`, `MonitorRedWifi.kt` |
| App cliente de ejemplo | Segunda app que pide el permiso, lee los pedidos del Content Provider y se actualiza sola cuando cambian. | `clientepedidos/` |
| Persistencia | Cada operación se guarda como evento en SQLite y se vuelve a aplicar al abrir la app. Los borradores de pedido también se guardan en SQLite. | `app/.../nucleo/BaseDatosPizzeria.kt`, `AlmacenEventosSqlite.kt`, `AlmacenBorradoresSqlite.kt`, `datos/.../persistencia/` |

**Por qué el Wi-Fi se detecta con `NetworkCallback`.** Desde Android 7 el sistema ya no entrega `CONNECTIVITY_CHANGE` a receptores declarados en el manifest. Por eso `MonitorRedWifi` (registrado en `PizzeriaApplication`) escucha la red Wi-Fi con `ConnectivityManager.NetworkCallback` y, cuando se conecta, envía la acción `com.example.pizzeriaapp.action.WIFI_CONECTADO` al `ConectividadReceiver`, que la recibe gracias a su `intent-filter`. Así el receptor sigue siendo el componente que reacciona al evento del sistema.

**Permisos declarados** en `AndroidManifest.xml`: `POST_NOTIFICATIONS` (se pide al abrir la app en Android 13+), `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_DATA_SYNC` para el servicio, `ACCESS_NETWORK_STATE` para el Wi-Fi, y los dos permisos propios del Content Provider.

### Interfaz con Jetpack Compose y Material 3 (paso 2)

- **Pantalla principal** (`ui/pantallas/MenuPrincipalScreen.kt`): logo de la pizzería como imagen (`res/drawable/logo_pizzeria.xml`), texto de resumen con pedidos, pendientes, en camino, clientes y ventas, y botones para pedidos, nuevo pedido, clientes, repartidores, productos, inventario y resumen. Usa `Column`, `Row` y `Box`, y se adapta al ancho: una columna en teléfono, dos en pantallas medianas y encabezado al lado de los botones en tablet u horizontal.
- **Formulario de pedido** (`NuevoPedidoScreen.kt`): `OutlinedTextField` para cliente y cantidades, validación mientras se escribe (la cantidad debe estar entre 1 y 100) y botón **Confirmar pedido** que solo se habilita cuando todo es válido. El formulario de clientes (`ClientesScreen.kt`) también valida nombre, correo, teléfono y dirección mientras se escriben.
- **Lista de pedidos** (`PedidosScreen.kt`): `LazyColumn` donde cada tarjeta lleva el nombre del cliente como título y el estado como descripción, con botones para actualizar el estado (marcar como listo, asignar repartidor, finalizar entrega), cancelar, compartir, enviar por correo y ver la confirmación. Los pedidos en camino muestran una barra con el avance de la entrega.
- **Repartidores** (`RepartidoresActivity.kt` y `ui/componentes/PanelSeguimiento.kt`): panel con el estado del servicio, el avance de cada entrega, botones para iniciar o detener el seguimiento y para sincronizar ahora.

### Intents (paso 3)

| Tipo | Dónde | Ejemplo |
|---|---|---|
| Explícitos | `ui/navegacion/Navegador.kt` | Los botones del menú y de la barra superior abren cada Activity con `Intent(context, PedidosActivity::class.java)`. La lista abre la confirmación con el id del pedido como extra. |
| Implícitos | `intents/CompartirPedido.kt` | **Compartir** usa `ACTION_SEND` (texto) con un selector de apps; **Correo** usa `ACTION_SENDTO` con `mailto:` y el correo del cliente. La notificación de entrega y la app cliente abren el pedido con `ACTION_VIEW`. |
| Intent filter | `AndroidManifest.xml`, `ConfirmacionPedidoActivity` | Abre la app desde un enlace externo de confirmación: `pizzeriaapp://pedido/{id}` o `https://pizzeria.example.com/pedido/{id}`. |

### Pruebas (paso 4)

**Pruebas unitarias (JVM):** 281 pruebas en `utilidades` (27), `datos` (253) y `app` (1), entre ellas las de persistencia y consistencia, borradores guardados, cálculo de capacidad, enlaces de confirmación, simulación de entregas, exportación de pedidos y sincronización.

**Pruebas instrumentadas** (`app/src/androidTest/`, 50 pruebas, se ejecutan en un emulador o teléfono):

| Archivo | Qué comprueba |
|---|---|
| `NavegacionTest` | Logo y resumen visibles; cada botón del menú abre su Activity con un intent explícito. |
| `PantallasSecundariasTest` | La flecha volver cierra la Activity y el menú de la barra abre otra. |
| `MenuAdaptableTest` | Interfaz adaptable: distribución compacta (400 dp), mediana (700 dp) y expandida (1000 dp). |
| `FormulariosTest` | Validación en tiempo real de la cantidad y del correo, y registro del pedido al confirmar. |
| `PedidosActivityTest` | Título y estado en la lista, marcar como listo, cancelar, intents implícitos de compartir y correo, intent explícito a la confirmación y barra de avance de la entrega. |
| `ConfirmacionDeepLinkTest` | Los enlaces externos abren la confirmación correcta y los enlaces inválidos muestran un aviso. |
| `SeguimientoPedidosServiceTest` | Integración: asignar repartidor inicia el servicio, el pedido llega a "Entregado" y el servicio se detiene. |
| `PedidosProviderTest` | Consultas, permisos, solo lectura y aviso de cambios del Content Provider. |
| `ConectividadReceiverTest` | El receptor sincroniza al recibir el evento y solo envía los pedidos que cambiaron. |
| `PersistenciaTest` | Pedidos, inventario y borradores se recuperan iguales tras reiniciar; actualizar la base desde la versión 1 conserva los eventos; los registros dañados se informan y no se borran. |

Para ejecutarlas:

```bash
# Pruebas unitarias
./gradlew :utilidades:test :datos:test :app:testDebugUnitTest

# Pruebas instrumentadas (con un emulador encendido)
./gradlew :app:connectedDebugAndroidTest
```

Los reportes quedan en `app/build/reports/androidTests/connected/debug/index.html` y en `datos/build/reports/tests/test/index.html`.

### Cómo ejecutar la app y la app cliente

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar la configuración **app** en un emulador con Android 8.0 o superior. Al abrirla, aceptar el permiso de notificaciones.
3. Para probar el Content Provider desde otra app, ejecutar después la configuración **clientepedidos**. Al abrirla, aceptar el permiso "leer pedidos de PizzeriaApp".

**El orden importa.** El permiso `LEER_PEDIDOS` lo declara PizzeriaApp. Si la app cliente se instaló antes que PizzeriaApp, o PizzeriaApp se desinstaló y se volvió a instalar, Android no muestra el diálogo y responde "Permiso rechazado". La app cliente detecta estos casos y dice qué hacer:

| Mensaje en la app cliente | Qué hacer |
|---|---|
| "PizzeriaApp no está instalada" | Ejecutar la configuración **app** y después **clientepedidos**. |
| "PizzeriaApp se instaló después que esta app" | Desinstalar "Cliente de pedidos" (mantener presionado el icono, Desinstalar) y volver a ejecutar **clientepedidos**. |
| "Android ya no vuelve a preguntar" | El permiso se rechazó dos veces. Tocar **Abrir ajustes de la app**, entrar a Permisos y permitir "leer pedidos de PizzeriaApp". |

### Evidencias de la semana 8 (paso 5)

| Nº | Evidencia | Contenido |
|---|---|---|
| 01 | [01-inicio-telefono.PNG](evidencias/semana8/01-inicio-telefono.PNG) | Menú principal en teléfono |
| 02 | [02-inicio-tablet.PNG](evidencias/semana8/02-inicio-tablet.PNG) | Diseño adaptativo en tablet |
| 03 | [03-validacion-formulario.PNG](evidencias/semana8/03-validacion-formulario.PNG) | Validación en tiempo real |
| 04 | [04-pedido-confirmado.mp4](evidencias/semana8/04-pedido-confirmado.mp4) | Registro y confirmación del pedido (video) |
| 05 | [05-seguimiento-entrega.PNG](evidencias/semana8/05-seguimiento-entrega.PNG) | Seguimiento y progreso de entrega |
| 06 | [06-entrega-segundo-plano.PNG](evidencias/semana8/06-entrega-segundo-plano.PNG) | Notificación de entrega en segundo plano |
| 07 | [07-content-provider.PNG](evidencias/semana8/07-content-provider.PNG) | Consulta desde la aplicación cliente |
| 08 | [08-broadcast-receiver.PNG](evidencias/semana8/08-broadcast-receiver.PNG) | Sincronización por conectividad |
| 09 | [09-intent-implicito.PNG](evidencias/semana8/09-intent-implicito.PNG) | Selector de aplicaciones para compartir |
| 10 | [10-persistencia.mp4](evidencias/semana8/10-persistencia.mp4) | Persistencia después de reiniciar (video) |
| 11 | [11-pruebas-unitarias.PNG](evidencias/semana8/11-pruebas-unitarias.PNG) | Resultados de pruebas unitarias |
| 12 | [12-pruebas-instrumentadas.PNG](evidencias/semana8/12-pruebas-instrumentadas.PNG) | Resultados de pruebas instrumentadas |

## Correcciones de las semanas 6 y 7

### Cálculo de disponibilidad centralizado (semana 6)

La capacidad de un producto (cuántas unidades alcanzan con el inventario) se calculaba por separado en `ProductosScreen.kt` y en `NuevoPedidoScreen.kt`. Ahora vive en un solo lugar, `datos/.../modelo/ProductoExtensions.kt`:

| Función | Qué calcula |
|---|---|
| `Producto.calcularCapacidad(inventario)` | Unidades que se pueden preparar: el mínimo, entre sus ingredientes, de stock dividido por lo que usa cada unidad. Sin ingredientes o sin stock, 0. |
| `Producto.estaDisponible(inventario)` | Si alcanza para al menos una unidad. |
| `calcularIngredientesRequeridos(productos, cantidades)` | Ingredientes que necesita un pedido. |
| `calcularIngredientesFaltantes(requeridos, inventario)` | Lo que falta para poder prepararlo. |

Las dos pantallas e `InventarioService` usan estas funciones, así que la pantalla y la validación del pedido siempre coinciden. `ProductoExtensionsTest` (18 pruebas) cubre stock suficiente, insuficiente, inventario vacío, ingrediente ausente, stock negativo y desbordes.

### Interfaz del repositorio y ViewModels especializados (semana 7)

- `datos/.../repositorio/RepositorioPizzeria.kt` es la interfaz general del repositorio. `PizzeriaRepository` la implementa, y la app (ViewModels, servicio, Content Provider y receptor) solo conoce la interfaz.
- `ContenedorPizzeria` crea un único repositorio y lo comparte; ningún ViewModel crea el suyo.
- `PizzeriaViewModel` se separó en tres ViewModels con una base común:

| Clase | Responsabilidad | Activities |
|---|---|---|
| `BaseViewModel` | Estado (`LiveData<PizzeriaUiState>`), carga inicial, recarga ante cambios y ejecución de operaciones con corrutinas. | (base) |
| `MainViewModel` | Inicio y resumen; muestra el aviso si al abrir la app no se pudo recuperar algo. | `MainActivity`, `ResumenActivity` |
| `RegistroViewModel` | Registro de clientes, pedidos y borradores. | `ClientesActivity`, `NuevoPedidoActivity` |
| `ConsultaViewModel` | Consulta e historial de pedidos y actualización de su estado (listo, cancelado, repartidor, entrega). | `PedidosActivity`, `RepartidoresActivity`, `ProductosActivity`, `InventarioActivity`, `ConfirmacionPedidoActivity` |

`ActividadPizzeria<VM>` es genérica: cada Activity declara su ViewModel con `by viewModels()`.

### Persistencia consistente

| Problema | Solución | Prueba |
|---|---|---|
| Si guardar un evento fallaba, el cambio ya estaba aplicado en memoria. | El repositorio aplica el cambio y lo guarda. Si `agregar` lanza una excepción, vuelve a construir el estado desde los eventos ya guardados y lanza `ErrorPersistencia`, cuyo mensaje se muestra al usuario. Los observadores (pantallas, servicio, Content Provider) no reciben el cambio. | `ConsistenciaPersistenciaTest` |
| `onUpgrade()` borraba la tabla de eventos. | `BaseDatosPizzeria` (versión 2) aplica migraciones paso a paso: de la 1 a la 2 solo crea la tabla `borradores`. Nunca hace `DROP`, y una base más nueva que la app no se borra. | `PersistenciaTest.actualizarLaBaseDesdeLaVersion1ConservaLosEventos` |
| Los eventos que no se podían interpretar se omitían en silencio. | `restaurar()` devuelve un `ResultadoRestauracion` con los eventos aplicados, ilegibles y rechazados. Se registran en Logcat, el inicio muestra un aviso y los registros dañados se conservan en la base para revisarlos. | `ConsistenciaPersistenciaTest`, `RestauracionRepositorioTest`, `PersistenciaTest` |
| Los borradores vivían solo en memoria. | `GestorBorradores` los guarda en la tabla `borradores` (en una transacción) antes de mostrarlos, y los carga al abrir la app. Si guardar falla, la lista queda como estaba. Al registrar un borrador, si el registro falla, el borrador vuelve a la lista. | `GestorBorradoresTest`, `PersistenciaTest.losBorradoresSobrevivenAlCierreDeLaApp` |
| Verificar pedidos e inventario tras reiniciar. | Un repositorio nuevo que lee la misma base queda con los mismos pedidos, estados e inventario. | `ConsistenciaPersistenciaTest.trasUnFalloLaMemoriaCoincideConLoGuardado`, `PersistenciaTest.pedidosEInventarioSeRecuperanIgualesTrasReiniciar` |

Si la base no se puede leer, la app sigue funcionando sin escribir sobre ella y avisa que los cambios de esa sesión no se guardarán.

## 1. Objetivos del proyecto

- Implementar una aplicación móvil utilizando Kotlin y Android Studio.
- Organizar el proyecto mediante una arquitectura modular.
- Integrar la lógica de negocio desarrollada durante las experiencias anteriores.
- Implementar interfaces declarativas mediante Jetpack Compose.
- Gestionar el estado de la aplicación mediante ViewModels especializados y LiveData.
- Ejecutar operaciones asíncronas utilizando corrutinas.
- Incorporar animaciones, navegación interactiva e indicadores de progreso.
- Adaptar la interfaz a diferentes tamaños y orientaciones de pantalla.
- Verificar el funcionamiento mediante pruebas automatizadas y manuales.

## 2. Tecnologías utilizadas

| Tecnología | Propósito |
|---|---|
| Kotlin 2.2.10 | Lenguaje de programación |
| Android Studio | Entorno de desarrollo |
| Jetpack Compose | Construcción de interfaces declarativas |
| Material Design 3 | Componentes visuales y tematización |
| ViewModel | Gestión del estado y lógica de presentación |
| LiveData | Observación reactiva de datos |
| Kotlin Coroutines 1.10.2 | Procesamiento asíncrono |
| Gradle Kotlin DSL | Configuración y automatización de compilación |
| JUnit 4.13.2 | Pruebas unitarias y de integración |
| Android Emulator | Pruebas funcionales y de adaptabilidad |
| Git y GitHub | Control de versiones |

### Configuración de Android

- Compile SDK: API 37.
- Target SDK: API 37.
- Minimum SDK: API 26 (Android 8.0).
- Compatibilidad del código Java: Java 11.
- Versión de la aplicación: 1.0.
- Android Gradle Plugin: 9.5.2.

## 3. Arquitectura del proyecto

La aplicación utiliza una arquitectura modular con separación de responsabilidades y un patrón de presentación basado en MVVM (Model-View-ViewModel).

El proyecto se divide en cuatro módulos:

| Módulo | Responsabilidad |
|---|---|
| `app` | Activities, interfaz gráfica, ViewModels, componentes de Android y persistencia en SQLite |
| `datos` | Modelos de dominio, interfaz y repositorio, servicios, reglas de negocio, eventos y borradores |
| `utilidades` | Validaciones y normalización de datos reutilizables |
| `clientepedidos` | App de ejemplo que lee los pedidos desde el Content Provider (semana 8) |

### Dependencias entre módulos

```mermaid
flowchart TD
    A[app - Interfaz y presentación]
    B[datos - Dominio y lógica de negocio]
    C[utilidades - Validaciones]

    A --> B
    A --> C
    B --> C
```

### Flujo de información

```mermaid
flowchart LR
    A[Activities y pantallas Compose] --> B[MainViewModel / RegistroViewModel / ConsultaViewModel]
    B --> C[RepositorioPizzeria]
    C --> D[Servicios y modelos]
    C --> E[SQLite: eventos y borradores]
    D --> C
    C --> B
    B -->|LiveData - UiState| A
```

Cada Activity delega las operaciones a su ViewModel, que coordina las solicitudes al repositorio y actualiza el estado observable de la aplicación.

La lógica de negocio permanece separada de los componentes visuales, facilitando su mantenimiento, reutilización y verificación mediante pruebas automatizadas.

## 4. Estructura del proyecto

```text
PizzeriaApp/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   └── java/com/example/pizzeriaapp/
│   │   │       ├── MainActivity.kt
│   │   │       ├── PizzeriaApplication.kt
│   │   │       ├── actividades/      (Activities de cada pantalla)
│   │   │       ├── intents/          (compartir y correo)
│   │   │       ├── notificaciones/
│   │   │       ├── nucleo/           (contenedor y SQLite)
│   │   │       ├── proveedor/        (Content Provider)
│   │   │       ├── receptor/         (Broadcast Receiver)
│   │   │       ├── servicio/         (seguimiento de entregas)
│   │   │       ├── ui/
│   │   │       │   ├── componentes/
│   │   │       │   ├── estado/
│   │   │       │   ├── navegacion/
│   │   │       │   ├── pantallas/
│   │   │       │   └── theme/
│   │   │       └── viewmodel/
│   │   │           ├── BaseViewModel.kt
│   │   │           ├── MainViewModel.kt
│   │   │           ├── RegistroViewModel.kt
│   │   │           └── ConsultaViewModel.kt
│   │   ├── test/
│   │   └── androidTest/
│   └── build.gradle.kts
├── datos/
│   ├── src/
│   │   ├── main/java/com/example/pizzeriaapp/datos/
│   │   │   ├── anotaciones/
│   │   │   ├── borradores/
│   │   │   ├── exportacion/
│   │   │   ├── modelo/           (incluye ProductoExtensions.kt)
│   │   │   ├── persistencia/
│   │   │   ├── repositorio/      (RepositorioPizzeria y PizzeriaRepository)
│   │   │   ├── seguimiento/
│   │   │   ├── servicio/
│   │   │   ├── sincronizacion/
│   │   │   └── utils/
│   │   └── test/
│   └── build.gradle.kts
├── utilidades/
├── clientepedidos/
├── evidencias/
│   ├── semana4/
│   ├── semana5/
│   ├── semana6/
│   └── semana8/
├── gradle/
├── gradlew
├── gradlew.bat
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── .gitignore
└── README.md
```

## 5. Funcionalidades principales

### 5.1. Inicio y resumen

El menú principal (`MainActivity`) muestra el logo, un resumen breve de pedidos, clientes y ventas, y los botones a cada pantalla. La pantalla **Resumen** presenta el detalle:

- Cantidad total de clientes registrados.
- Cantidad total de pedidos.
- Último cliente registrado.
- Pedidos pendientes.
- Pedidos completados.
- Pedidos cancelados.
- Pedidos rechazados.
- Total de ventas correspondientes a pedidos entregados.

Los indicadores se actualizan automáticamente después de realizar operaciones en el sistema.

### 5.2. Gestión de clientes

- Registro de nuevos clientes.
- Validación de nombre, correo electrónico, teléfono y dirección.
- Selección de comuna mediante un menú desplegable.
- Normalización de datos ingresados.
- Identificación de clientes mediante su correo electrónico.
- Detección de registros duplicados y datos conflictivos.
- Limpieza manual y automática del formulario.
- Consulta de clientes registrados.
- Conservación de los campos del formulario durante cambios de orientación mediante `rememberSaveable`.

### 5.3. Catálogo de productos

- Visualización de pizzas disponibles.
- Consulta de precios e ingredientes.
- Indicadores de disponibilidad.
- Cálculo dinámico de capacidad de preparación según el inventario.
- Visualización de promociones y períodos de vigencia.
- Distribución adaptativa mediante `LazyVerticalGrid`.

### 5.4. Registro de pedidos

- Selección de clientes registrados.
- Selección de productos y cantidades.
- Validación de cantidades entre 1 y 100 unidades por producto.
- Cálculo automático de subtotal, descuentos, impuestos y total.
- Verificación de ingredientes disponibles.
- Identificación de ingredientes faltantes.
- Registro de pedidos aceptados o rechazados.
- Creación, eliminación y combinación de borradores.
- Registro definitivo de borradores previamente guardados.

### 5.5. Gestión de pedidos

- Consulta del historial de pedidos.
- Filtrado por estado.
- Visualización de información del cliente.
- Consulta de productos y cantidades solicitadas.
- Visualización del detalle económico.
- Actualización controlada del estado del pedido.
- Cancelación de pedidos en preparación.
- Asignación automática de repartidores.
- Confirmación de entrega.

### 5.6. Control de inventario

- Consulta de ingredientes disponibles.
- Visualización de unidades totales.
- Indicadores de stock disponible, bajo o agotado.
- Barras de progreso asociadas al inventario inicial.
- Descuento automático de ingredientes al aceptar un pedido.
- Restitución de ingredientes al cancelar un pedido en preparación.
- Configuración centralizada del inventario inicial.

### 5.7. Gestión de repartidores

- Consulta de repartidores registrados.
- Visualización de disponibilidad.
- Identificación de zonas de reparto.
- Filtrado de repartidores disponibles.
- Consulta de pedidos asignados.
- Asignación automática según compatibilidad geográfica.
- Actualización de disponibilidad al finalizar una entrega.

## 6. Programación orientada a objetos

El proyecto conserva y amplía los conceptos de programación orientada a objetos implementados durante la primera experiencia de aprendizaje.

| Concepto | Implementación |
|---|---|
| Encapsulamiento | Protección y validación de los atributos de dominio |
| Herencia | Clases `Cliente` y `Repartidor` derivadas de `Usuario` |
| Herencia de productos | Clase `Pizza` derivada de `Producto` |
| Polimorfismo | Tratamiento de diferentes tipos de usuarios y productos |
| Igualdad de objetos | Implementación de `equals()` y `hashCode()` |
| Desestructuración | Funciones `componentN()` en los modelos correspondientes |
| Sobrecarga de operadores | Operador `plus` para combinar pedidos |
| Anotaciones | Anotación personalizada `@Promocionable` |
| Reflexión | Inspección de anotaciones y propiedades mediante `ReflectionUtils` |
| Validaciones | Reglas reutilizables centralizadas en `Validaciones` |

Las validaciones se aplican tanto en la interfaz gráfica como en la capa de dominio, evitando depender exclusivamente de los controles visuales.

## 7. Reglas y decisiones de negocio

### 7.1. Identificación de clientes

El correo electrónico normalizado constituye el identificador lógico de cada cliente.

Si se intenta registrar un cliente con un correo previamente existente:

- Cuando los datos coinciden, se reutiliza el cliente registrado.
- Cuando existen diferencias en sus datos personales, se rechaza el registro conflictivo.

Esta decisión evita duplicidades y modificaciones involuntarias de información.

### 7.2. Identificación de productos

La identidad de un producto se determina mediante su nombre y categoría normalizados.

La normalización permite evitar diferencias artificiales provocadas por mayúsculas, minúsculas o espacios innecesarios.

### 7.3. Cantidades y combinación de pedidos

Cada producto admite cantidades entre 1 y 100 unidades.

La combinación de borradores:

- Solo se permite entre borradores distintos del mismo cliente.
- Agrupa productos equivalentes.
- Suma las cantidades correspondientes.
- Valida nuevamente los límites permitidos.
- Genera un nuevo borrador sin reutilizar el identificador definitivo de otro pedido.

Los borradores no descuentan ingredientes ni generan ventas hasta su registro definitivo.

### 7.4. Descuentos y promociones

El sistema contempla dos tipos de descuento:

| Descuento | Condición |
|---|---|
| 10% por cantidad | Pedidos con más de tres unidades de productos |
| 15% promocional | Productos promocionables dentro del período configurado |

Los descuentos no son acumulables. El sistema selecciona la alternativa más favorable para el cliente.

La promoción del 15% se encuentra configurada entre el 29 de noviembre y el 31 de diciembre de 2026, incluyendo ambas fechas.

El período puede modificarse desde la clase `ConfiguracionPromocional`.

### 7.5. Cálculo del total

El cálculo económico de un pedido sigue el siguiente orden:

1. Cálculo del subtotal.
2. Aplicación del descuento correspondiente.
3. Cálculo del IVA del 19% sobre el monto descontado.
4. Obtención del total definitivo.

Ejemplo de un pedido de dos pizzas Pepperoni durante el período promocional:

| Concepto | Monto |
|---|---:|
| Subtotal | $20.000 |
| Descuento promocional (15%) | -$3.000 |
| Subtotal con descuento | $17.000 |
| IVA (19%) | $3.230 |
| Total | $20.230 |

Los valores monetarios se presentan en pesos chilenos (CLP).

### 7.6. Pedidos con stock insuficiente

El sistema permite registrar solicitudes de pedidos incluso cuando el inventario no dispone de los ingredientes necesarios para su preparación.

Este comportamiento constituye una decisión de negocio intencional, cuyo objetivo es mantener la trazabilidad de las solicitudes que no pudieron ser atendidas.

Antes del registro, la interfaz informa al usuario sobre los ingredientes faltantes y advierte que el pedido será rechazado.

Cuando se registra una solicitud con stock insuficiente:

- Se genera un identificador único.
- El pedido queda registrado en estado `Rechazado`.
- No se descuentan ingredientes del inventario.
- El total efectivo del pedido es cero.
- No se generan ingresos por ventas.
- La solicitud permanece disponible en el historial.
- Se actualizan los indicadores de pedidos rechazados.

De esta manera, el sistema conserva información útil sobre la demanda no satisfecha sin comprometer la integridad del inventario.

### 7.7. Ciclo de vida de los pedidos

```mermaid
stateDiagram-v2
    [*] --> Solicitud
    Solicitud --> EnPreparacion: Stock suficiente
    Solicitud --> Rechazado: Stock insuficiente
    EnPreparacion --> Listo
    EnPreparacion --> Cancelado
    EnPreparacion --> Rechazado
    Listo --> EnCamino: Asignar repartidor
    EnCamino --> Entregado

    state "En preparación" as EnPreparacion
    state "En camino" as EnCamino

    Entregado --> [*]
    Cancelado --> [*]
    Rechazado --> [*]
```

La actualización de estados está restringida mediante reglas de negocio que impiden transiciones inconsistentes.

La cancelación de pedidos en preparación restituye los ingredientes previamente descontados.

### 7.8. Compatibilidad geográfica

Las comunas habilitadas para entregas son:

- Santiago Centro.
- Providencia.

La asignación de repartidores se realiza automáticamente según la comuna registrada del cliente.

El sistema valida la compatibilidad geográfica en la capa de negocio y únicamente considera repartidores disponibles dentro de dicha comuna.

Si no existen repartidores disponibles, el pedido permanece en estado `Listo`, sin modificar el inventario ni la disponibilidad de repartidores de otras zonas.

La compatibilidad se determina mediante la comuna seleccionada, sin utilizar servicios externos de geolocalización.

### 7.9. Reconocimiento de ventas

El total de ventas considera exclusivamente los pedidos que alcanzaron el estado `Entregado`.

Los pedidos pendientes, cancelados y rechazados no se contabilizan como ingresos efectivos.

## 8. Gestión del estado y procesamiento asíncrono

Desde la semana 7 la presentación se reparte en `MainViewModel`, `RegistroViewModel` y `ConsultaViewModel`, que heredan de `BaseViewModel` y usan el repositorio a través de la interfaz `RepositorioPizzeria` (ver [Correcciones de las semanas 6 y 7](#correcciones-de-las-semanas-6-y-7)).

El estado de la aplicación se representa mediante `PizzeriaUiState`, que contiene:

- Información de clientes.
- Productos disponibles.
- Pedidos registrados.
- Inventario.
- Repartidores.
- Asignaciones de pedidos.
- Borradores.
- Resumen general.
- Estado de carga.
- Porcentaje de progreso.
- Mensajes de éxito y error.

La interfaz observa los cambios mediante LiveData y `observeAsState()`, actualizando los componentes de Jetpack Compose cuando cambia la información.

Las corrutinas permiten ejecutar operaciones asíncronas sin bloquear el hilo principal de la interfaz.

La carga por etapas (cuatro pausas de 400 ms) solo se muestra la primera vez que se abre la app; al abrir otra Activity los datos se cargan sin pausas.

Los resultados de las operaciones se comunican mediante estados y mensajes, evitando que los componentes visuales tengan que implementar directamente las reglas de negocio.

## 9. Animaciones y transiciones

Cada cambio de pantalla tiene un fundido, igual que en la semana 6, aunque desde la semana 8 cada pantalla es una Activity distinta:

| Animación | Duración | Aplicación | Dónde |
|---|---:|---|---|
| Fade In | 500 ms | Aparece la pantalla que se abre | `res/anim/pantalla_entrar.xml` |
| Fade Out | 300 ms | Se va la pantalla anterior | `res/anim/pantalla_salir.xml` |
| Fade In | 500 ms | Aparece el contenido de la pantalla | `AnimatedVisibility` con `MutableTransitionState` en `EstructuraPantalla.kt` |
| Fade In | 200 ms | Aparece el indicador de carga | `AnimatedVisibility` en `EstructuraPantalla.kt` |
| Fade Out | 300 ms | Desaparece el indicador de carga | `AnimatedVisibility` en `EstructuraPantalla.kt` |

`ActividadPizzeria` aplica la transición entre Activities en un solo lugar, para todas las pantallas: en Android 14 o superior con `overrideActivityTransition` al abrir y al cerrar, y en versiones anteriores con `overridePendingTransition` después de cada `startActivity` y `finish`.

Durante las operaciones de carga, el menú y los botones de navegación se deshabilitan para evitar acciones simultáneas.

## 10. Menú de navegación interactivo

La barra superior de cada Activity tiene un menú desplegable (`DropdownMenu` de Material Design 3, en `BarraSuperior.kt`) que abre cualquier pantalla con un intent explícito:

| Pantalla | Funcionalidad |
|---|---|
| Inicio | Menú principal con logo y resumen |
| Resumen | Ventas y pedidos del día |
| Clientes | Registro y consulta de clientes |
| Productos | Catálogo y promociones |
| Nuevo pedido | Creación de pedidos y borradores |
| Pedidos | Historial y gestión de estados |
| Inventario | Control de ingredientes |
| Repartidores | Disponibilidad, asignaciones y seguimiento de entregas |

Cada opción cuenta con un icono representativo, y la pantalla actual se distingue con un fondo destacado y un icono de confirmación.

## 11. Indicadores de progreso y notificaciones

El componente reutilizable `IndicadorCarga` presenta:

- Indicador circular de procesamiento.
- Barra de progreso lineal.
- Porcentaje de avance.
- Mensaje descriptivo de la operación.

Los indicadores se actualizan dinámicamente a partir del estado gestionado por el ViewModel.

Además, se utilizan notificaciones mediante `Snackbar` para informar sobre operaciones exitosas y errores de validación o procesamiento.

## 12. Diseño visual y adaptabilidad

La interfaz utiliza Material Design 3 con una identidad visual personalizada basada en tonos borgoña, carmín y superficies neutras.

Se incorporaron:

- Tema claro y oscuro según la configuración del dispositivo.
- Gradientes personalizados.
- Componentes visuales reutilizables.
- Tarjetas de información.
- Indicadores de estado mediante colores semánticos.
- Tipografía y espaciado consistentes.
- Desplazamiento vertical para contenidos extensos.

### Diseño adaptativo

Se utilizan componentes como `BoxWithConstraints`, `Row`, `Column`, `widthIn` y `LazyVerticalGrid` para ajustar la distribución del contenido al espacio disponible.

| Pantalla | Adaptación |
|---|---|
| Inicio | Distribución vertical o en dos columnas según el espacio disponible |
| Clientes | Formulario y listado apilados o distribuidos en paralelo |
| Productos | Cuadrícula de una, dos o tres columnas según el ancho disponible |

El catálogo de productos utiliza los siguientes umbrales:

| Ancho disponible | Columnas |
|---|---:|
| Menor a 600 dp | 1 |
| Desde 600 dp hasta menos de 1000 dp | 2 |
| Desde 1000 dp | 3 |

Las demás pantallas mantienen una distribución desplazable, permitiendo consultar su contenido en diferentes tamaños de pantalla.

## 13. Capturas de la aplicación

### Tema claro y oscuro

| Tema claro | Tema oscuro |
|---|---|
| ![Tema claro](evidencias/semana6/05-tema-claro.PNG) | ![Tema oscuro](evidencias/semana6/07-tema-oscuro.PNG) |

### Menú interactivo

| Tema claro | Tema oscuro |
|---|---|
| ![Menú claro](evidencias/semana6/06-menu-tema-claro.PNG) | ![Menú oscuro](evidencias/semana6/08-menu-tema-oscuro.PNG) |

### Tablet en orientación vertical

![Tablet vertical](evidencias/semana6/10-tablet-vertical.PNG)

### Tablet en orientación horizontal

![Tablet horizontal](evidencias/semana6/11-tablet-horizontal.PNG)

### Indicadores de progreso

![Indicador de carga](evidencias/semana6/02-indicador-carga.PNG)

### Demostraciones en video

- [Transiciones de navegación](evidencias/semana6/03-transiciones.mp4)
- [Animación y carga inicial](evidencias/semana6/04-transicion-carga-inicial.mp4)

## 14. Instalación y ejecución

### Requisitos previos

- Android Studio compatible con Android Gradle Plugin 9.5.2.
- Android SDK API 37 instalado.
- JDK compatible con la versión de Gradle y Android Gradle Plugin utilizada.
- Emulador Android o dispositivo físico con API 26 o superior.
- Conexión a Internet para descargar las dependencias durante la primera compilación.

### Ejecución desde Android Studio

1. Descargar o clonar el repositorio.
2. Abrir la carpeta `PizzeriaApp` desde Android Studio.
3. Esperar la sincronización de Gradle.
4. Abrir Device Manager.
5. Seleccionar o crear un dispositivo virtual Android.
6. Seleccionar la configuración de ejecución `app`.
7. Presionar el botón Run.

La aplicación se iniciará en la pantalla de acceso. Tras autenticar al usuario, se abre el menú del personal o el portal del cliente según su rol. En Android 13 o superior pide el permiso de notificaciones.

Requiere credenciales locales (ver cuentas de demostración de semana 9), pero no claves de API ni servicios externos.

### Compilación desde la terminal

En Windows:

```powershell
.\gradlew.bat assembleDebug
```

En Linux o macOS:

```bash
./gradlew assembleDebug
```

El archivo APK generado estará disponible en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 15. Pruebas automatizadas

El proyecto tiene pruebas unitarias (JUnit, en la JVM) y pruebas instrumentadas (en un emulador o teléfono).

### Cobertura funcional de las pruebas

Las pruebas verifican:

- Validación y normalización de datos.
- Igualdad e identificación de clientes y productos.
- Límites de cantidades y cálculo de capacidad de cada producto.
- Cálculos de subtotal, descuentos, IVA y total, y vigencia de promociones.
- Combinación de pedidos, estados e inventario (reserva y restitución).
- Asignación de repartidores y compatibilidad geográfica.
- Persistencia: restauración, fallos al guardar, registros ilegibles, borradores guardados y migración de la base.
- Componentes de Android: Activities, intents, servicio, Content Provider y Broadcast Receiver (ver la sección de la semana 8).

### Resultados

| Módulo | Tipo | Pruebas |
|---|---|---:|
| `utilidades` | Unitarias | 27 |
| `datos` | Unitarias | 318 |
| `app` | Unitarias | 1 |
| `app` | Instrumentadas | 54 |
| **Total** | | **400** |

Los reportes de semana 9 registran 346 pruebas unitarias y 54 instrumentadas sin fallos. Los resultados de semana 8 se conservan como evidencia histórica.
Las evidencias de la EFT están disponibles en [evidencias/semana9](evidencias/semana9/LEEME.md).

### Aislamiento de las pruebas instrumentadas

Se actualizaron AndroidX Test y Espresso para resolver la incompatibilidad observada con API 37. También se corrigió una condición de carrera: al asignar un repartidor, el servicio podía recibir una solicitud de detención durante la limpieza de pruebas antes de pasar a primer plano. `SeguimientoPedidosService` adelanta la llamada a `startForeground()` y permite controlar su inicio mediante `inicioHabilitado`. `ReglaDatosLimpios` deshabilita el inicio durante las pruebas que no necesitan seguimiento, restaura la configuración al finalizar y habilita el servicio explícitamente en `SeguimientoPedidosServiceTest` y `ProgresoEntregaTest`. El inicio permanece habilitado por defecto en la aplicación normal. No se eliminaron pruebas ni se redujeron sus aserciones.

### Ejecución de las pruebas

En Windows:

```powershell
.\gradlew.bat :utilidades:test :datos:test :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

En Linux o macOS:

```bash
./gradlew :utilidades:test :datos:test :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

### Ubicación de los reportes

```text
utilidades/build/reports/tests/test/index.html
datos/build/reports/tests/test/index.html
app/build/reports/tests/testDebugUnitTest/index.html
app/build/reports/androidTests/connected/debug/index.html
```

## 16. Pruebas manuales y dispositivos

Para verificar el funcionamiento y la adaptabilidad de la aplicación se utilizaron los siguientes dispositivos virtuales:

| Dispositivo | API | Orientaciones |
|---|---:|---|
| Pixel 4 | 37 | Vertical y horizontal |
| Pixel Tablet | 37 | Vertical y horizontal |

Las pruebas manuales consideran:

- Carga inicial de información.
- Navegación entre pantallas.
- Animaciones Fade In y Fade Out.
- Funcionamiento del menú desplegable.
- Registro y validación de clientes.
- Consulta de productos.
- Registro y combinación de pedidos.
- Actualización del inventario.
- Gestión de estados.
- Asignación de repartidores.
- Actualización del resumen general.
- Visualización en tema claro y oscuro.
- Adaptación a diferentes tamaños y orientaciones.

## 17. Evidencias del desarrollo

Las evidencias se encuentran organizadas por semana dentro del directorio `evidencias/`.

| Semana | Contenido |
|---|---|
| [Semana 4](evidencias/semana4/) | Configuración de Android Studio, emulador y pantalla de bienvenida |
| [Semana 5](evidencias/semana5/) | Arquitectura modular, pruebas, funcionalidades y reglas de negocio |
| [Semana 6](evidencias/semana6/) | Animaciones, menú interactivo, indicadores de progreso, temas visuales y adaptabilidad |
| [Semana 8](evidencias/semana8/) | Activities, servicio, Content Provider, Broadcast Receiver, intents y pruebas instrumentadas |

### Cumplimiento de la semana 6

Esta tabla corresponde a la entrega de la semana 6, cuando la app tenía una sola Activity. Las correcciones posteriores están en [Correcciones de las semanas 6 y 7](#correcciones-de-las-semanas-6-y-7).

| Criterio | Implementación | Evidencia |
|---|---|---|
| Animaciones Fade In y Fade Out | `AnimatedVisibility` y `MutableTransitionState` | [Video de transiciones](evidencias/semana6/03-transiciones.mp4) |
| Menú desplegable interactivo | `DropdownMenu`, iconos y selección destacada | [Menú desplegable](evidencias/semana6/01-menu-desplegable.PNG) |
| Notificaciones de progreso | Indicadores circulares y lineales, LiveData y corrutinas | [Carga inicial](evidencias/semana6/04-transicion-carga-inicial.mp4) |
| Integración de componentes | Módulos `app`, `datos` y `utilidades` | Código fuente y [evidencias funcionales](evidencias/semana5/) |
| Pruebas en diferentes dispositivos | Pixel 4 y Pixel Tablet | [Evidencias de adaptabilidad](evidencias/semana6/) |
| Documentación y evidencias | README, capturas y videos organizados | [Directorio de evidencias](evidencias/) |

## 18. Alcance y limitaciones

PizzeriaApp corresponde a una aplicación académica funcional orientada a demostrar la integración de los contenidos de la asignatura.

Actualmente:

- Los datos se guardan solo en el teléfono, en SQLite, como historial de eventos; no hay un servidor central.
- La sincronización por Wi-Fi registra qué pedidos se enviarían, pero no se conecta a un servidor real.
- El seguimiento de entregas simula el avance del repartidor; no usa GPS.
- El catálogo, inventario inicial y repartidores se encuentran preconfigurados.
- Las operaciones asíncronas incluyen tiempos de espera controlados con fines demostrativos.
- La asignación geográfica se basa en comunas predefinidas.
- No se integran servicios externos de pago, mapas o autenticación.

Estas decisiones permiten concentrar el desarrollo en la arquitectura modular, la lógica de negocio, la gestión del estado y la experiencia de usuario.

## 19. Posibles mejoras futuras

- Migrar la persistencia en SQLite a Room.
- Integrar un servicio backend mediante una API REST.
- Implementar autenticación y perfiles de usuario.
- Incorporar administración dinámica del catálogo y reposición de inventario.
- Ampliar las zonas de reparto.

## 20. Conclusión

PizzeriaApp integra los conocimientos adquiridos durante las experiencias de aprendizaje de Desarrollo de Aplicaciones Móviles I, evolucionando desde una solución de consola desarrollada en Kotlin hacia una aplicación móvil Android con varias Activities, componentes de Android, persistencia en SQLite, arquitectura modular y ViewModels especializados.

La implementación de animaciones, navegación interactiva, indicadores de progreso y componentes adaptativos permite ofrecer una experiencia de usuario consistente, manteniendo la separación de responsabilidades y la integridad de las reglas de negocio.

Las pruebas automatizadas y las evidencias funcionales respaldan el proceso de desarrollo y la verificación de los componentes implementados.
