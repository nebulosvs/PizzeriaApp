
# PizzeriaApp

Aplicación móvil Android desarrollada en Kotlin y Jetpack Compose para la gestión integral de una pizzería.

El sistema permite administrar clientes, consultar productos, registrar pedidos, controlar el inventario y gestionar la asignación de repartidores, integrando reglas de negocio, validaciones, programación orientada a objetos y una interfaz gráfica moderna y adaptativa.

Proyecto desarrollado para la asignatura **Desarrollo de Aplicaciones Móviles I (PMY2201)** de Duoc UC, correspondiente a las actividades de las semanas 4, 5 y 6.

## 1. Objetivos del proyecto

- Implementar una aplicación móvil utilizando Kotlin y Android Studio.
- Organizar el proyecto mediante una arquitectura modular.
- Integrar la lógica de negocio desarrollada durante las experiencias anteriores.
- Implementar interfaces declarativas mediante Jetpack Compose.
- Gestionar el estado de la aplicación mediante ViewModel y LiveData.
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

El proyecto se divide en tres módulos principales:

| Módulo | Responsabilidad |
|---|---|
| `app` | Interfaz gráfica, navegación, componentes visuales y gestión del estado |
| `datos` | Modelos de dominio, repositorio, servicios y reglas de negocio |
| `utilidades` | Validaciones y normalización de datos reutilizables |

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
    A[Interfaz Compose] --> B[PizzeriaViewModel]
    B --> C[PizzeriaRepository]
    C --> D[Servicios y modelos]
    D --> C
    C --> B
    B -->|LiveData - UiState| A
```

La interfaz gráfica delega las operaciones al ViewModel, que coordina las solicitudes al repositorio y actualiza el estado observable de la aplicación.

La lógica de negocio permanece separada de los componentes visuales, facilitando su mantenimiento, reutilización y verificación mediante pruebas automatizadas.

## 4. Estructura del proyecto

```text
PizzeriaApp/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   └── java/com/example/pizzeriaapp/
│   │   │       ├── MainActivity.kt
│   │   │       ├── ui/
│   │   │       │   ├── componentes/
│   │   │       │   ├── estado/
│   │   │       │   ├── navegacion/
│   │   │       │   ├── pantallas/
│   │   │       │   ├── theme/
│   │   │       │   └── PizzeriaApp.kt
│   │   │       └── viewmodel/
│   │   │           └── PizzeriaViewModel.kt
│   │   ├── test/
│   │   └── androidTest/
│   └── build.gradle.kts
├── datos/
│   ├── src/
│   │   ├── main/java/com/example/pizzeriaapp/datos/
│   │   │   ├── anotaciones/
│   │   │   ├── modelo/
│   │   │   ├── repositorio/
│   │   │   ├── servicio/
│   │   │   └── utils/
│   │   └── test/
│   └── build.gradle.kts
├── utilidades/
│   ├── src/
│   │   ├── main/
│   │   └── test/
│   └── build.gradle.kts
├── evidencias/
│   ├── semana4/
│   ├── semana5/
│   └── semana6/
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

### 5.1. Pantalla de inicio

Panel de información dinámica que presenta:

- Mensaje de bienvenida.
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

La clase `PizzeriaViewModel` centraliza las operaciones de presentación y coordina la comunicación con `PizzeriaRepository`.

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

El sistema incorpora tiempos de espera controlados para representar visualmente las etapas de procesamiento dentro del contexto académico del proyecto.

Los resultados de las operaciones se comunican mediante estados y mensajes, evitando que los componentes visuales tengan que implementar directamente las reglas de negocio.

## 9. Animaciones y transiciones

Para mejorar la experiencia de usuario, se implementaron animaciones mediante `AnimatedVisibility` de Jetpack Compose.

| Animación | Duración | Aplicación |
|---|---:|---|
| Fade In | 500 ms | Aparición del contenido de las pantallas |
| Fade Out | 300 ms | Desaparición de la pantalla anterior |
| Fade In | 200 ms | Aparición del indicador de carga |
| Fade Out | 300 ms | Desaparición del indicador de carga |

La navegación utiliza `MutableTransitionState` para coordinar la salida de la pantalla actual y la entrada de la siguiente.

El cambio de pantalla se realiza una vez finalizada la animación de salida, evitando transiciones abruptas.

Durante las operaciones de carga y las transiciones de navegación, el menú se deshabilita temporalmente para prevenir interacciones simultáneas inconsistentes.

## 10. Menú de navegación interactivo

La aplicación incorpora un menú desplegable implementado mediante componentes de Material Design 3.

El menú permite acceder a siete pantallas:

| Pantalla | Funcionalidad |
|---|---|
| Inicio | Resumen general |
| Clientes | Registro y consulta de clientes |
| Productos | Catálogo y promociones |
| Nuevo pedido | Creación de pedidos y borradores |
| Pedidos | Historial y gestión de estados |
| Inventario | Control de ingredientes |
| Repartidores | Disponibilidad y asignaciones |

Cada opción cuenta con un icono representativo.

La pantalla seleccionada se distingue mediante un fondo destacado y un icono de confirmación, facilitando la identificación de la ubicación actual dentro de la aplicación.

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

La aplicación se iniciará mostrando los indicadores de carga y posteriormente la pantalla de bienvenida.

No requiere credenciales, claves de API ni configuración de servicios externos.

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

El proyecto incorpora pruebas unitarias y de integración mediante JUnit.

### Cobertura funcional de las pruebas

Las pruebas verifican:

- Validación y normalización de datos.
- Igualdad e identificación de clientes y productos.
- Detección de clientes conflictivos.
- Límites de cantidades.
- Cálculos de subtotal, descuentos, IVA y total.
- Vigencia de promociones.
- Combinación de pedidos.
- Validación de estados.
- Disponibilidad y actualización del inventario.
- Restitución de ingredientes.
- Registro de pedidos rechazados.
- Asignación de repartidores.
- Compatibilidad geográfica.
- Integración entre repositorio y servicios.

### Resultados

| Módulo | Pruebas | Fallos | Errores |
|---|---:|---:|---:|
| `utilidades` | 11 | 0 | 0 |
| `datos` | 175 | 0 | 0 |
| `app` | 1 | 0 | 0 |
| **Total** | **187** | **0** | **0** |

Los resultados corresponden a la ejecución registrada en los reportes de Gradle de la versión evaluada.

La prueba del módulo `app` corresponde a una prueba unitaria básica. La verificación funcional de las interfaces se complementa mediante pruebas manuales en emuladores.

### Ejecución de las pruebas

En Windows:

```powershell
.\gradlew.bat :utilidades:test :datos:test :app:testDebugUnitTest --rerun-tasks
```

En Linux o macOS:

```bash
./gradlew :utilidades:test :datos:test :app:testDebugUnitTest --rerun-tasks
```

### Ubicación de los reportes

```text
utilidades/build/reports/tests/test/index.html
datos/build/reports/tests/test/index.html
app/build/reports/tests/testDebugUnitTest/index.html
```

Los reportes se generan automáticamente después de ejecutar las pruebas.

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

### Cumplimiento de la semana 6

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

- La información se administra mediante un repositorio local en memoria.
- No se utiliza una base de datos persistente.
- Los datos pueden perderse al finalizar completamente el proceso de la aplicación.
- El catálogo, inventario inicial y repartidores se encuentran preconfigurados.
- Las operaciones asíncronas incluyen tiempos de espera controlados con fines demostrativos.
- La asignación geográfica se basa en comunas predefinidas.
- No se integran servicios externos de pago, mapas o autenticación.

Estas decisiones permiten concentrar el desarrollo en la arquitectura modular, la lógica de negocio, la gestión del estado y la experiencia de usuario.

## 19. Posibles mejoras futuras

- Incorporar persistencia local mediante Room.
- Integrar un servicio backend mediante una API REST.
- Implementar autenticación y perfiles de usuario.
- Incorporar administración dinámica del catálogo y reposición de inventario.
- Ampliar las zonas de reparto.
- Incorporar pruebas instrumentadas específicas para las interfaces Compose.

## 20. Conclusión

PizzeriaApp integra los conocimientos adquiridos durante las experiencias de aprendizaje de Desarrollo de Aplicaciones Móviles I, evolucionando desde una solución de consola desarrollada en Kotlin hacia una aplicación móvil Android con interfaz gráfica, arquitectura modular y gestión reactiva del estado.

La implementación de animaciones, navegación interactiva, indicadores de progreso y componentes adaptativos permite ofrecer una experiencia de usuario consistente, manteniendo la separación de responsabilidades y la integridad de las reglas de negocio.

Las pruebas automatizadas y las evidencias funcionales respaldan el proceso de desarrollo y la verificación de los componentes implementados.
