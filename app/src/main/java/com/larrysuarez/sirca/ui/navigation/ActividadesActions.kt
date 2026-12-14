package com.larrysuarez.sirca.ui.navigation

import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.security.Cargo
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.crearActividad(
        nombre: String,
        tipo: ActividadCaja.Tipo,
        descripcion: String,
        fechaMillis: Long,
        grupo: String,
        asignacionGrupo: ActividadCaja.AsignacionGrupo
    ) {
        if (!puedeGestionarActividades || procesandoActividad) return
        val caja = nombreCaja ?: return
        val socioId = socioIdActivo ?: return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) {
                    aplicacion.repositorioActividades.crear(
                        caja, nombre, tipo, descripcion, fechaMillis, grupo, asignacionGrupo,
                        socioId, System.currentTimeMillis()
                    )
                }
                null
            } catch (exception: Exception) {
                exception
            }
            procesandoActividad = false
            if (fallo == null) {
                resumenesActividad = withContext(Dispatchers.IO) {
                    aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                }
                actividadesCaja = resumenesActividad.map { it.actividad }
                mensajeActividad = "Actividad creada."
                errorActividad = false
            } else {
                mensajeActividad = fallo.message ?: "No se pudo crear la actividad."
                errorActividad = true
            }
        }
    }

internal fun MainActivity.seleccionarActividad(actividadId: String) {
        if (!puedeGestionarActividades) return
        actividadDetalleId = actividadId
        cargosActividad = emptyList()
        pagosActividad = emptyList()
        gastosActividad = emptyList()
        cargarDetalleActividad(actividadId)
    }

internal fun MainActivity.cargarDetalleActividad(actividadId: String) {
        cargandoDetalleActividad = true
        lifecycleScope.launch {
            try {
                val detalle = withContext(Dispatchers.IO) {
                    Triple(
                        aplicacion.repositorioActividades.listarCargos(actividadId),
                        aplicacion.repositorioActividades.listarPagos(actividadId),
                        aplicacion.repositorioActividades.listarGastos(actividadId)
                    )
                }
                if (actividadDetalleId == actividadId) {
                    cargosActividad = detalle.first
                    pagosActividad = detalle.second
                    gastosActividad = detalle.third
                }
            } catch (exception: Exception) {
                mensajeActividad = "No se pudo cargar el detalle de la actividad."
                errorActividad = true
            } finally {
                cargandoDetalleActividad = false
            }
        }
    }

internal fun MainActivity.registrarCargoActividad(
        actividadId: String,
        socioId: String,
        concepto: String,
        cantidad: Int,
        precioUnitario: String
    ) {
        ejecutarOperacionActividad(actividadId, "Cargo registrado.") {
            aplicacion.repositorioActividades.registrarCargo(
                actividadId, socioId, concepto, cantidad, precioUnitario,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                System.currentTimeMillis()
            )
        }
    }

internal fun MainActivity.registrarPagoActividad(
        actividadId: String,
        socioId: String,
        monto: String,
        observacion: String
    ) {
        ejecutarOperacionActividad(actividadId, "Pago registrado.") {
            aplicacion.repositorioActividades.registrarPago(
                actividadId, socioId, monto, observacion,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                System.currentTimeMillis()
            )
        }
    }

internal fun MainActivity.registrarGastoActividad(
        actividadId: String,
        concepto: String,
        monto: String,
        pagadoPor: String,
        fechaMillis: Long
    ) {
        ejecutarOperacionActividad(actividadId, "Gasto registrado.") {
            aplicacion.repositorioActividades.registrarGasto(
                actividadId, concepto, monto, pagadoPor,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                fechaMillis
            )
        }
    }

internal fun MainActivity.aplicarRepartoActividad(actividadId: String, acumularCentavos: Boolean) {
    if (!puedeGestionarActividades || procesandoActividad) return
    val presidenteId = socioIdActivo ?: return
    procesandoActividad = true
    lifecycleScope.launch {
        val resultado = try {
            withContext(Dispatchers.IO) {
                aplicacion.repositorioActividades.aplicarReparto(
                    actividadId, acumularCentavos, presidenteId, System.currentTimeMillis()
                )
            }
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo aplicar el reparto."
            errorActividad = true
            null
        }
        procesandoActividad = false
        if (resultado != null) {
            mensajeActividad = resumenReparto(resultado)
            errorActividad = false
        }
    }
}

private fun resumenReparto(json: String): String {
    val detalle = JSONObject(json)
    val lineas = detalle.keys().asSequence().map { socioId ->
        val socio = detalle.getJSONObject(socioId)
        "$socioId: parte L ${socio.getString("participacion")}, " +
            "compensado L ${socio.getString("compensado")}, " +
            "recibe L ${socio.getString("porRecibir")}, " +
            "pendiente L ${socio.getString("saldoPendiente")}"
    }.toList()
    return (listOf("Reparto aplicado:") + lineas).joinToString("\n")
}

internal fun MainActivity.ejecutarOperacionActividad(
        actividadId: String,
        mensajeExito: String,
        accion: () -> Unit
    ) {
        if (!puedeGestionarActividades || procesandoActividad) return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: Exception) {
                exception
            }
            procesandoActividad = false
            if (fallo == null) {
                mensajeActividad = mensajeExito
                cargarDetalleActividad(actividadId)
                nombreCaja?.let { caja ->
                    resumenesActividad = withContext(Dispatchers.IO) {
                        aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                    }
                    actividadesCaja = resumenesActividad.map { it.actividad }
                }
            } else {
                mensajeActividad = fallo.message ?: "No se pudo guardar el movimiento de la actividad."
                errorActividad = true
            }
        }
    }
