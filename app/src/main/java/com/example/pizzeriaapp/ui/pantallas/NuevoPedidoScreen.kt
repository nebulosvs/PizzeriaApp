package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.calcularCapacidad
import com.example.pizzeriaapp.datos.modelo.calcularIngredientesFaltantes
import com.example.pizzeriaapp.datos.modelo.calcularIngredientesRequeridos
import com.example.pizzeriaapp.datos.utils.ConfiguracionPromocional
import com.example.pizzeriaapp.ui.componentes.EditorPreferencias
import com.example.pizzeriaapp.ui.componentes.SeccionBorradores
import com.example.pizzeriaapp.ui.componentes.SelectorTamano
import com.example.pizzeriaapp.ui.estado.BorradorPedidoUi
import com.example.pizzeriaapp.utilidades.Validaciones
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoPedidoScreen(
    clientes: List<Cliente>,
    productos: List<Producto>,
    inventario: Map<String, Int>,
    cargando: Boolean,
    mensajeExito: String?,
    mensajeError: String?,
    borradores: List<BorradorPedidoUi>,
    onRegistrarPedido: (String, List<Producto>, List<Int>, TamanoPizza, PreferenciasEntrega) -> Unit,
    onGuardarBorrador: (String, List<Producto>, List<Int>, TamanoPizza, PreferenciasEntrega) -> Unit,
    onCombinarBorradores: (Int, Int) -> Unit,
    onEliminarBorrador: (Int) -> Unit,
    onRegistrarBorrador: (Int) -> Unit,
    onIrAClientes: () -> Unit,
    modifier: Modifier = Modifier
) {

    var correoSeleccionado by rememberSaveable {
        mutableStateOf("")
    }

    var menuClientesExpandido by remember {
        mutableStateOf(false)
    }

    var registroPendiente by rememberSaveable {
        mutableStateOf(false)
    }

    val cantidades = remember {
        mutableStateMapOf<Producto, String>()
    }

    // Semana 9: tamaño de la pizza y preferencias de entrega.
    var codigoTamano by rememberSaveable {
        mutableStateOf(TamanoPizza.MEDIANA.name)
    }

    val tamano = TamanoPizza.desdeCodigo(codigoTamano)

    var preferencias by remember {
        mutableStateOf(PreferenciasEntrega())
    }

    val formatoMoneda = remember {
        NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CL")
        )
    }

    val clienteSeleccionado = clientes.find {
        it.correo == correoSeleccionado
    }

    val cantidadesValidas = cantidades.values.all {
        it.toIntOrNull()?.let { cantidad ->
            Validaciones.validarCantidad(cantidad)
        } == true
    }

    val productosSeleccionados = productos.filter {
        cantidades.containsKey(it)
    }

    val cantidadesSeleccionadas = productosSeleccionados.map {
        cantidades[it]?.toIntOrNull() ?: 0
    }

    val formularioValido =
        clienteSeleccionado != null &&
                productosSeleccionados.isNotEmpty() &&
                cantidadesValidas

    val borrador = if (
        formularioValido &&
        clienteSeleccionado != null
    ) {

        Pedido(
            cliente = clienteSeleccionado,
            productos = productosSeleccionados,
            cantidades = cantidadesSeleccionadas,
            fechaPedido = LocalDate.now(),
            fechaInicioPromocion = ConfiguracionPromocional.fechaInicio,
            fechaFinPromocion = ConfiguracionPromocional.fechaFin,
            tamano = tamano,
            preferencias = preferencias
        )

    } else {
        null
    }

    // Mismo cálculo que usa el inventario al registrar el pedido.
    val ingredientesFaltantes = borrador?.let { pedido ->

        calcularIngredientesFaltantes(
            calcularIngredientesRequeridos(pedido.productos, pedido.cantidades),
            inventario
        )

    } ?: emptyMap()

    LaunchedEffect(mensajeExito, mensajeError) {

        if (registroPendiente) {

            if (mensajeExito != null) {

                correoSeleccionado = ""
                cantidades.clear()
                codigoTamano = TamanoPizza.MEDIANA.name
                preferencias = PreferenciasEntrega()
                registroPendiente = false

            } else if (mensajeError != null) {

                registroPendiente = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Registrar nuevo pedido",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Selecciona un cliente y agrega los productos del pedido.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Selección de cliente

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "1. Seleccionar cliente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (clientes.isEmpty()) {

                    Text(
                        text = "Debes registrar un cliente antes de crear un pedido."
                    )

                    OutlinedButton(
                        onClick = onIrAClientes,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.PersonAdd,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Registrar cliente")
                    }

                } else {

                    ExposedDropdownMenuBox(
                        expanded = menuClientesExpandido,
                        onExpandedChange = {

                            if (!cargando) {
                                menuClientesExpandido = it
                            }
                        }
                    ) {

                        OutlinedTextField(
                            value = clienteSeleccionado?.nombre ?: "",
                            onValueChange = {},
                            readOnly = true,
                            enabled = !cargando,
                            label = { Text("Cliente") },
                            leadingIcon = {

                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {

                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = menuClientesExpandido
                                )
                            },
                            modifier = Modifier
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                )
                                .fillMaxWidth()
                                .testTag("campo_cliente")
                        )

                        ExposedDropdownMenu(
                            expanded = menuClientesExpandido,
                            onDismissRequest = {
                                menuClientesExpandido = false
                            }
                        ) {

                            clientes.forEach { cliente ->

                                DropdownMenuItem(
                                    text = {

                                        Column {

                                            Text(cliente.nombre)

                                            Text(
                                                text = cliente.correo,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                text = cliente.comuna.nombre,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    },
                                    onClick = {

                                        correoSeleccionado = cliente.correo
                                        menuClientesExpandido = false
                                    }
                                )
                            }
                        }
                    }

                    clienteSeleccionado?.let { cliente ->

                        Text(
                            text = cliente.correo,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Selección de productos

        Text(
            text = "2. Seleccionar productos",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        productos.forEach { producto ->

            val seleccionado =
                cantidades.containsKey(producto)

            val capacidad = producto.calcularCapacidad(inventario)

            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Checkbox(
                            checked = seleccionado,
                            enabled = !cargando,
                            modifier = Modifier.testTag("check_${producto.nombre}"),
                            onCheckedChange = { marcado ->

                                if (marcado) {
                                    cantidades[producto] = "1"
                                } else {
                                    cantidades.remove(producto)
                                }
                            }
                        )

                        Icon(
                            Icons.Default.LocalPizza,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = producto.nombre,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = formatoMoneda.format(producto.precio),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                text = "Capacidad actual: $capacidad",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (seleccionado) {

                        val cantidadTexto =
                            cantidades[producto] ?: "1"

                        val cantidad =
                            cantidadTexto.toIntOrNull()

                        val cantidadValida =
                            cantidad?.let {
                                Validaciones.validarCantidad(it)
                            } == true

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            OutlinedIconButton(
                                enabled = !cargando &&
                                        cantidad != null &&
                                        cantidad > 1,
                                onClick = {

                                    cantidades[producto] =
                                        ((cantidad ?: 1) - 1).toString()
                                }
                            ) {

                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Disminuir cantidad"
                                )
                            }

                            OutlinedTextField(
                                value = cantidadTexto,
                                onValueChange = {
                                    cantidades[producto] = it
                                },
                                label = { Text("Cantidad") },
                                singleLine = true,
                                enabled = !cargando,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number
                                ),
                                // Validación en tiempo real: el error aparece
                                // mientras se escribe, sin esperar al botón.
                                isError = !cantidadValida,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("campo_cantidad_${producto.nombre}")
                            )

                            OutlinedIconButton(
                                enabled = !cargando &&
                                        cantidad != null &&
                                        cantidad in 1..99,
                                onClick = {

                                    cantidades[producto] =
                                        ((cantidad ?: 0) + 1).toString()
                                }
                            ) {

                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Aumentar cantidad"
                                )
                            }
                        }

                        if (!cantidadValida) {

                            Text(
                                text = "Ingresa una cantidad entre 1 y 100.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("error_cantidad")
                            )
                        }

                        if (cantidadValida && cantidad != null) {

                            Text(
                                text = "Importe: ${
                                    formatoMoneda.format(
                                        producto.precio * cantidad
                                    )
                                }",
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Tamaño y preferencias de entrega (semana 9)

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Tamaño y entrega",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                SelectorTamano(
                    seleccionado = tamano,
                    onCambio = { codigoTamano = it.name },
                    habilitado = !cargando && !registroPendiente
                )

                EditorPreferencias(
                    preferencias = preferencias,
                    onCambio = { preferencias = it },
                    habilitado = !cargando && !registroPendiente
                )
            }
        }

        // Resumen económico

        Text(
            text = "3. Resumen del pedido",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                if (borrador == null) {

                    Text(
                        text = "Selecciona un cliente y productos con cantidades válidas para calcular el total."
                    )

                } else {

                    borrador.productos.forEachIndexed {
                            indice, producto ->

                        FilaImporte(
                            titulo = "${producto.nombre} x${borrador.cantidades[indice]}",
                            valor = formatoMoneda.format(
                                producto.precio *
                                        borrador.cantidades[indice]
                            )
                        )
                    }

                    HorizontalDivider()

                    FilaImporte(
                        titulo = "Subtotal",
                        valor = formatoMoneda.format(
                            borrador.calcularSubtotal()
                        )
                    )

                    FilaImporte(
                        titulo = "Descuento aplicado",
                        valor = "-${formatoMoneda.format(
                            borrador.calcularDescuento()
                        )}"
                    )

                    FilaImporte(
                        titulo = "IVA (19%)",
                        valor = formatoMoneda.format(
                            borrador.calcularImpuesto()
                        )
                    )

                    HorizontalDivider()

                    FilaImporte(
                        titulo = "Total",
                        valor = formatoMoneda.format(
                            borrador.calcularTotal()
                        ),
                        destacado = true
                    )


                    if (ConfiguracionPromocional.estaActiva(borrador.fechaPedido)) {

                        Text(
                            text = "Promoción vigente: 15% en pizzas promocionables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (borrador.cantidades.sum() > 3) {

                        Text(
                            text = "Pedido elegible para descuento del 10% por cantidad.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (borrador.calcularDescuento() > 0.0) {

                        Text(
                            text = "Se aplica el descuento más favorable. " +
                                    "Los descuentos no son acumulables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Validación de inventario

        if (borrador != null) {

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (
                        ingredientesFaltantes.isEmpty()
                    ) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                )
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Icon(
                            imageVector = if (
                                ingredientesFaltantes.isEmpty()
                            ) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.Warning
                            },
                            contentDescription = null
                        )

                        Text(
                            text = if (
                                ingredientesFaltantes.isEmpty()
                            ) {
                                "Stock suficiente"
                            } else {
                                "Stock insuficiente"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (ingredientesFaltantes.isEmpty()) {

                        Text(
                            "El inventario permite preparar este pedido."
                        )

                    } else {

                        ingredientesFaltantes.forEach {
                                (ingrediente, cantidad) ->

                            Text(
                                "Faltan $cantidad unidades de $ingrediente."
                            )
                        }

                        Text(
                            text = "Si registras el pedido, quedará rechazado y no se descontarán ingredientes.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Button(
            onClick = {

                if (formularioValido) {

                    registroPendiente = true

                    onRegistrarPedido(
                        correoSeleccionado,
                        productosSeleccionados,
                        cantidadesSeleccionadas,
                        tamano,
                        preferencias
                    )
                }
            },
            enabled = formularioValido &&
                    !cargando &&
                    !registroPendiente,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("boton_confirmar_pedido")
        ) {

            Icon(
                Icons.Default.ShoppingCart,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Confirmar pedido")
        }


        OutlinedButton(
            onClick = {

                registroPendiente = true

                onGuardarBorrador(
                    correoSeleccionado,
                    productosSeleccionados,
                    cantidadesSeleccionadas,
                    tamano,
                    preferencias
                )
            },
            enabled =
                formularioValido &&
                        !cargando &&
                        !registroPendiente,
            modifier = Modifier.fillMaxWidth()
        ) {

            Icon(
                Icons.Default.Save,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Guardar borrador")
        }


        OutlinedButton(
            onClick = {

                correoSeleccionado = ""
                cantidades.clear()
                codigoTamano = TamanoPizza.MEDIANA.name
                preferencias = PreferenciasEntrega()
            },
            enabled = !cargando && !registroPendiente,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text("Limpiar pedido")
        }

        SeccionBorradores(
            borradores = borradores,
            cargando = cargando,
            onCombinar = onCombinarBorradores,
            onEliminar = onEliminarBorrador,
            onRegistrar = onRegistrarBorrador
        )
    }
}

@Composable
private fun FilaImporte(
    titulo: String,
    valor: String,
    destacado: Boolean = false
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = titulo,
            modifier = Modifier.weight(1f),
            style = if (destacado) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (destacado) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            }
        )

        Spacer(Modifier.width(8.dp))

        Text(
            text = valor,
            style = if (destacado) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = FontWeight.Bold,
            color = if (destacado) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
