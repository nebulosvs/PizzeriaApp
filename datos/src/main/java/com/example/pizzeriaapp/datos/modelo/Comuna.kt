package com.example.pizzeriaapp.datos.modelo

enum class Comuna(val nombre: String) {

    SANTIAGO_CENTRO("Santiago Centro"),

    PROVIDENCIA("Providencia");

    override fun toString(): String {
        return nombre
    }
}