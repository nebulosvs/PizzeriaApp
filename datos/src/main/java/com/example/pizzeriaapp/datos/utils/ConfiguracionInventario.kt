package com.example.pizzeriaapp.datos.utils

object ConfiguracionInventario {

    const val UMBRAL_STOCK_BAJO = 5

    private val stockInicial = mapOf(
        "Masa" to 30,
        "Queso" to 60,
        "Pepperoni" to 40,
        "Jamón" to 30,
        "Champiñones" to 25
    )

    fun obtenerStockInicial(): Map<String, Int> {
        return stockInicial.toMap()
    }

    fun obtenerCantidadInicial(ingrediente: String): Int? {
        return stockInicial[ingrediente]
    }
}