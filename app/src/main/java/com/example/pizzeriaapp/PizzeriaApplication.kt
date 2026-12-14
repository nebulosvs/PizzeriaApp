package com.example.pizzeriaapp

import android.app.Application
import com.example.pizzeriaapp.notificaciones.Notificaciones
import com.example.pizzeriaapp.nucleo.ContenedorPizzeria
import com.example.pizzeriaapp.receptor.MonitorRedWifi

/**
 * Application de PizzeriaApp.
 *
 * Al arrancar el proceso:
 * 1. inicializa el repositorio compartido y restaura los datos guardados;
 * 2. crea los canales de notificación;
 * 3. empieza a observar la conexión Wi-Fi ([MonitorRedWifi]), que avisa al
 *    [com.example.pizzeriaapp.receptor.ConectividadReceiver] para
 *    sincronizar los pedidos.
 */
class PizzeriaApplication : Application() {

    /** Observador de la red Wi-Fi mientras el proceso está vivo. */
    lateinit var monitorWifi: MonitorRedWifi
        private set

    override fun onCreate() {

        super.onCreate()

        ContenedorPizzeria.inicializar(this)

        Notificaciones.crearCanales(this)

        monitorWifi = MonitorRedWifi(this).also {
            it.iniciar()
        }
    }
}
