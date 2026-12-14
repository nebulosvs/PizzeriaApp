package com.example.pizzeriaapp.utilidades

/**
 * Clasificación del ancho de la ventana según los puntos de corte de
 * Material Design 3 (*window size classes*).
 *
 * Las pantallas Compose leen el ancho disponible con `BoxWithConstraints`
 * y usan esta clase para decidir la distribución (una columna, dos
 * columnas, panel lateral, etc.). Al ser lógica pura, se prueba con JUnit.
 *
 * @property columnasMenu cantidad de columnas del menú principal.
 */
enum class ClaseAnchoPantalla(val columnasMenu: Int) {

    /** Teléfonos en vertical: menos de 600 dp. */
    COMPACTA(columnasMenu = 1),

    /** Teléfonos en horizontal y tablets pequeñas: de 600 a 839 dp. */
    MEDIANA(columnasMenu = 2),

    /** Tablets y escritorio: 840 dp o más. */
    EXPANDIDA(columnasMenu = 3);

    /** Indica si conviene mostrar contenido en dos paneles. */
    val usaDosPaneles: Boolean
        get() = this != COMPACTA

    companion object {

        /** Límite inferior (en dp) de la clase [MEDIANA]. */
        const val LIMITE_MEDIANA_DP = 600f

        /** Límite inferior (en dp) de la clase [EXPANDIDA]. */
        const val LIMITE_EXPANDIDA_DP = 840f

        /**
         * Devuelve la clase correspondiente a [anchoDp].
         *
         * @throws IllegalArgumentException si el ancho es negativo o no es finito.
         */
        fun desde(anchoDp: Float): ClaseAnchoPantalla {

            require(anchoDp.isFinite() && anchoDp >= 0f) {
                "El ancho de la pantalla no es válido."
            }

            return when {
                anchoDp < LIMITE_MEDIANA_DP -> COMPACTA
                anchoDp < LIMITE_EXPANDIDA_DP -> MEDIANA
                else -> EXPANDIDA
            }
        }
    }
}
