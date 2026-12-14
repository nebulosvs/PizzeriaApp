package com.example.pizzeriaapp.cliente

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/**
 * Pantalla única de la app "Cliente de pedidos".
 *
 * 1. Pide el permiso `com.example.pizzeriaapp.permission.LEER_PEDIDOS`.
 *    Si Android no puede mostrar el diálogo, explica por qué y cómo
 *    arreglarlo (ver [diagnosticarPermiso]).
 * 2. Consulta `content://com.example.pizzeriaapp.pedidos/pedidos`.
 * 3. Se actualiza sola cuando PizzeriaApp cambia un pedido (ContentObserver).
 * 4. "Abrir en PizzeriaApp" lanza un intent implícito con el enlace
 *    `pizzeriaapp://pedido/{id}`, que atiende el intent filter de la otra app.
 */
class ClienteActivity : ComponentActivity() {

    /** Fila leída del proveedor. */
    data class PedidoLeido(
        val id: Int,
        val cliente: String,
        val estado: String,
        val descripcion: String,
        val total: Double,
        val sincronizado: Boolean
    )

    private var pedidos by mutableStateOf<List<PedidoLeido>>(emptyList())
    private var mensaje by mutableStateOf("Pidiendo permiso para leer pedidos...")

    /** `true` cuando conviene ofrecer el botón para abrir los ajustes de la app. */
    private var ofrecerAjustes by mutableStateOf(false)

    private val solicitudPermiso = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->

        if (concedido) {
            ofrecerAjustes = false
            cargarPedidos()
            registrarObservador()
            return@registerForActivityResult
        }

        // Si Android ya no muestra el diálogo (se rechazó dos veces, o el
        // permiso no se puede pedir), se explica qué hacer.
        val puedePreguntarDeNuevo = shouldShowRequestPermissionRationale(PERMISO)

        val problema = diagnosticarPermiso(revisarOrden = true)

        mensaje = problema
            ?: if (puedePreguntarDeNuevo) {
                "Permiso rechazado: no se pueden leer los pedidos. " +
                        "Toca Actualizar para pedirlo de nuevo."
            } else {
                "Permiso rechazado: Android ya no vuelve a preguntar. Abre los " +
                        "ajustes de la app, entra a Permisos y permite " +
                        "\"leer pedidos de PizzeriaApp\"."
            }

        ofrecerAjustes = problema == null && !puedePreguntarDeNuevo
    }

    private val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            cargarPedidos()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContent {

            MaterialTheme {

                Scaffold { padding ->

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        Text(
                            text = "Pedidos de PizzeriaApp",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(text = mensaje)

                        Button(onClick = ::revisarPermiso) {
                            Text("Actualizar")
                        }

                        if (ofrecerAjustes) {
                            TextButton(onClick = ::abrirAjustes) {
                                Text("Abrir ajustes de la app")
                            }
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            items(pedidos, key = { it.id }) { pedido ->

                                Card(modifier = Modifier.fillMaxWidth()) {

                                    Column(modifier = Modifier.padding(12.dp)) {

                                        Text(
                                            text = "#${pedido.id} · ${pedido.cliente}",
                                            fontWeight = FontWeight.Bold
                                        )

                                        Text("${pedido.estado}: ${pedido.descripcion}")

                                        Text(
                                            "Total: ${"%,.0f".format(pedido.total)} · " +
                                                    if (pedido.sincronizado) "sincronizado" else "pendiente de sincronizar"
                                        )

                                        TextButton(onClick = { abrirEnPizzeriaApp(pedido.id) }) {
                                            Text("Abrir en PizzeriaApp")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        revisarPermiso()
    }

    override fun onStart() {

        super.onStart()

        registrarObservador()
    }

    override fun onResume() {

        super.onResume()

        // Al volver de los ajustes con el permiso ya concedido, carga la lista.
        if (ofrecerAjustes && tienePermiso()) {
            ofrecerAjustes = false
            cargarPedidos()
            registrarObservador()
        }
    }

    private fun registrarObservador() {

        if (tienePermiso()) {
            runCatching {
                contentResolver.unregisterContentObserver(observador)
                contentResolver.registerContentObserver(URI_PEDIDOS, true, observador)
            }
        }
    }

    override fun onStop() {

        contentResolver.unregisterContentObserver(observador)

        super.onStop()
    }

    private fun tienePermiso(): Boolean {
        return ContextCompat.checkSelfPermission(this, PERMISO) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun revisarPermiso() {

        if (tienePermiso()) {
            ofrecerAjustes = false
            cargarPedidos()
            return
        }

        // Sin PizzeriaApp Android rechaza la solicitud sin mostrar el
        // diálogo: se explica en vez de pedirlo.
        val problema = diagnosticarPermiso(revisarOrden = false)

        if (problema != null) {
            mensaje = problema
            ofrecerAjustes = false
            return
        }

        solicitudPermiso.launch(PERMISO)
    }

    /**
     * Revisa los casos en que Android no puede mostrar el diálogo del permiso.
     *
     * El permiso `LEER_PEDIDOS` lo declara PizzeriaApp. Si esta app se
     * instaló antes que PizzeriaApp (o PizzeriaApp se desinstaló y se volvió
     * a instalar), Android no lo asocia a esta app y lo rechaza sin
     * preguntar. La solución es reinstalar esta app después de PizzeriaApp.
     *
     * @param revisarOrden `true` para revisar también el orden de instalación
     * (solo después de un rechazo, para no bloquear una solicitud válida).
     * @return mensaje con la causa y qué hacer, o `null` si no hay problema.
     */
    private fun diagnosticarPermiso(revisarOrden: Boolean): String? {

        val pizzeria = try {
            packageManager.getPackageInfo(PAQUETE_PIZZERIA, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return "PizzeriaApp no está instalada. Ejecuta primero la app " +
                    "PizzeriaApp y después vuelve a ejecutar esta app."
        }

        try {
            packageManager.getPermissionInfo(PERMISO, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return "PizzeriaApp no declara el permiso para leer pedidos. " +
                    "Vuelve a ejecutar PizzeriaApp y luego esta app."
        }

        val estaApp = packageManager.getPackageInfo(packageName, 0)

        if (revisarOrden && pizzeria.firstInstallTime > estaApp.lastUpdateTime) {
            return "PizzeriaApp se instaló después que esta app, por eso " +
                    "Android no puede pedir el permiso. Desinstala " +
                    "\"Cliente de pedidos\" y vuelve a ejecutarla."
        }

        return null
    }

    private fun abrirAjustes() {

        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
        )
    }

    private fun cargarPedidos() {

        try {

            val leidos = mutableListOf<PedidoLeido>()

            val consulta = contentResolver.query(URI_PEDIDOS, null, null, null, null)

            if (consulta == null) {
                mensaje = "PizzeriaApp no está instalada o no respondió."
                return
            }

            consulta.use { cursor ->

                val id = cursor.getColumnIndexOrThrow("_id")
                val cliente = cursor.getColumnIndexOrThrow("cliente")
                val estado = cursor.getColumnIndexOrThrow("estado")
                val descripcion = cursor.getColumnIndexOrThrow("descripcion_estado")
                val total = cursor.getColumnIndexOrThrow("total")
                val sincronizado = cursor.getColumnIndexOrThrow("sincronizado")

                while (cursor.moveToNext()) {
                    leidos.add(
                        PedidoLeido(
                            id = cursor.getInt(id),
                            cliente = cursor.getString(cliente),
                            estado = cursor.getString(estado),
                            descripcion = cursor.getString(descripcion),
                            total = cursor.getDouble(total),
                            sincronizado = cursor.getInt(sincronizado) == 1
                        )
                    )
                }
            }

            pedidos = leidos
            mensaje = "Se leyeron ${leidos.size} pedidos desde el Content Provider."

        } catch (e: SecurityException) {
            mensaje = "Sin permiso para leer pedidos: ${e.message}"
        } catch (e: IllegalArgumentException) {
            mensaje = "PizzeriaApp no está instalada o no respondió."
        }
    }

    private fun abrirEnPizzeriaApp(id: Int) {

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("pizzeriaapp://pedido/$id"))

        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            mensaje = "PizzeriaApp no está instalada."
        }
    }

    companion object {
        private const val PERMISO = "com.example.pizzeriaapp.permission.LEER_PEDIDOS"
        private const val PAQUETE_PIZZERIA = "com.example.pizzeriaapp"
        private val URI_PEDIDOS: Uri = Uri.parse("content://com.example.pizzeriaapp.pedidos/pedidos")
    }
}
