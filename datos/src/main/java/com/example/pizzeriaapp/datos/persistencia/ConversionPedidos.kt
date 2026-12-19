package com.example.pizzeriaapp.datos.persistencia

import com.example.pizzeriaapp.datos.modelo.FranjaHoraria
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.PreferenciasEntrega
import com.example.pizzeriaapp.datos.modelo.TamanoPizza
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import java.time.LocalDate

/**
 * Datos mínimos para volver a crear este pedido más adelante: correo del
 * cliente, productos, cantidades y fechas. Se usan para guardar pedidos
 * registrados (eventos) y borradores.
 */
fun Pedido.aDatosRegistro(): EventoPizzeria.PedidoRegistrado {

    return EventoPizzeria.PedidoRegistrado(
        correoCliente = cliente.correo,
        productos = productos.map { it.nombre },
        categorias = productos.map { it.categoria },
        cantidades = cantidades,
        fechaPedido = fechaPedido.toString(),
        inicioPromocion = fechaInicioPromocion?.toString(),
        finPromocion = fechaFinPromocion?.toString(),
        tamano = tamano.name,
        instrucciones = preferencias.instrucciones,
        sinContacto = preferencias.sinContacto,
        franjaHoraria = preferencias.franjaHoraria.name
    )
}

/** Preferencias de entrega guardadas en [datos]. */
fun EventoPizzeria.PedidoRegistrado.preferenciasEntrega(): PreferenciasEntrega {

    return PreferenciasEntrega(
        instrucciones = instrucciones,
        sinContacto = sinContacto,
        franjaHoraria = FranjaHoraria.desdeCodigo(franjaHoraria)
    )
}

/**
 * Vuelve a crear (sin registrar) el pedido descrito por [datos].
 *
 * @throws IllegalArgumentException si el cliente o algún producto ya no
 * existe, o si los datos guardados no son válidos.
 */
fun RepositorioPizzeria.recrearPedido(
    datos: EventoPizzeria.PedidoRegistrado
): Pedido {

    val productos = datos.productos.mapIndexed { indice, nombre ->

        requireNotNull(buscarProducto(nombre, datos.categorias[indice])) {
            "El producto $nombre ya no existe en el catálogo."
        }
    }

    return crearPedido(
        correoCliente = datos.correoCliente,
        productosSeleccionados = productos,
        cantidades = datos.cantidades,
        fechaPedido = LocalDate.parse(datos.fechaPedido),
        fechaInicioPromocion = datos.inicioPromocion?.let { LocalDate.parse(it) },
        fechaFinPromocion = datos.finPromocion?.let { LocalDate.parse(it) },
        tamano = TamanoPizza.desdeCodigo(datos.tamano),
        preferencias = datos.preferenciasEntrega()
    )
}
