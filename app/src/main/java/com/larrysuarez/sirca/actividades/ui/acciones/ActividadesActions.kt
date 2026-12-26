package com.larrysuarez.sirca.actividades.ui.acciones

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.actividades.casosdeuso.GestionarActividadesUseCase.DetalleActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.ui.navigation.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.crearActividad(
    nombre: String,
    tipo: ActividadCaja.Tipo,
    descripcion: String,
    fechaMillis: Long,
    grupo: String,
    asignacionGrupo: ActividadCaja.AsignacionGrupo,
    precioPredeterminado: String
) {
    if (!puedeGestionarActividades || procesandoActividad) return
    procesandoActividad = true
    mensajeActividad = null
    errorActividad = false
    lifecycleScope.launch {
        try {
            val resumenes = withContext(Dispatchers.IO) {
                aplicacion.gestionarActividadesUseCase.crear(
                    nombre, tipo, descripcion, fechaMillis, grupo, asignacionGrupo,
                    precioPredeterminado, System.currentTimeMillis(), SystemClock.elapsedRealtime()
                )
            }
            actualizarResumenesActividades(resumenes)
            mensajeActividad = "Actividad creada."
            errorActividad = false
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo crear la actividad."
            errorActividad = true
        } finally {
            procesandoActividad = false
        }
    }
}

internal fun MainActivity.seleccionarActividad(actividadId: String) {
    if (!puedeGestionarActividades) return
    actividadDetalleId = actividadId
    cargosActividad = emptyList()
    pagosActividad = emptyList()
    gastosActividad = emptyList()
    repartoActividad = null
    cargarDetalleActividad(actividadId)
}

internal fun MainActivity.cargarDetalleActividad(actividadId: String) {
    cargandoDetalleActividad = true
    lifecycleScope.launch {
        try {
            val detalle = withContext(Dispatchers.IO) {
                aplicacion.gestionarActividadesUseCase.obtenerDetalle(
                    actividadId, SystemClock.elapsedRealtime()
                )
            }
            if (actividadDetalleId == actividadId) aplicarDetalleActividad(detalle)
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo cargar el detalle de la actividad."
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
    precioUnitario: String,
    pagoInicial: String,
    observacionPago: String
) {
    ejecutarOperacionActividad(actividadId, "Cargo registrado.") {
        aplicacion.gestionarActividadesUseCase.registrarCargoConPago(
            actividadId, socioId, concepto, cantidad, precioUnitario,
            pagoInicial, observacionPago, System.currentTimeMillis(), SystemClock.elapsedRealtime()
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
        aplicacion.gestionarActividadesUseCase.registrarPago(
            actividadId, socioId, monto, observacion,
            System.currentTimeMillis(), SystemClock.elapsedRealtime()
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
        aplicacion.gestionarActividadesUseCase.registrarGasto(
            actividadId, concepto, monto, pagadoPor, fechaMillis, SystemClock.elapsedRealtime()
        )
    }
}

internal fun MainActivity.aplicarRepartoActividad(actividadId: String, acumularCentavos: Boolean) {
    if (!puedeGestionarActividades || procesandoActividad) return
    procesandoActividad = true
    mensajeActividad = null
    errorActividad = false
    lifecycleScope.launch {
        try {
            val resultado = withContext(Dispatchers.IO) {
                val reparto = aplicacion.gestionarActividadesUseCase.aplicarReparto(
                    actividadId, acumularCentavos, System.currentTimeMillis(), SystemClock.elapsedRealtime()
                )
                val resumenes = aplicacion.gestionarActividadesUseCase.listarResumen(SystemClock.elapsedRealtime())
                reparto to resumenes
            }
            if (actividadDetalleId == actividadId) repartoActividad = resultado.first
            actualizarResumenesActividades(resultado.second)
            mensajeActividad = resumenReparto(resultado.first, sociosCaja.associate { it.id to it.nombre })
            errorActividad = false
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo aplicar el reparto."
            errorActividad = true
        } finally {
            procesandoActividad = false
        }
    }
}

internal fun MainActivity.cerrarActividad(actividadId: String) {
    if (!puedeGestionarActividades || procesandoActividad) return
    procesandoActividad = true
    mensajeActividad = null
    errorActividad = false
    lifecycleScope.launch {
        try {
            val resumenes = withContext(Dispatchers.IO) {
                aplicacion.gestionarActividadesUseCase.cerrar(
                    actividadId, SystemClock.elapsedRealtime()
                )
            }
            actualizarResumenesActividades(resumenes)
            mensajeActividad = "Actividad cerrada."
            errorActividad = false
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo cerrar la actividad."
            errorActividad = true
        } finally {
            procesandoActividad = false
        }
    }
}

private fun MainActivity.ejecutarOperacionActividad(
    actividadId: String,
    mensajeExito: String,
    accion: () -> DetalleActividad
) {
    if (!puedeGestionarActividades || procesandoActividad) return
    procesandoActividad = true
    mensajeActividad = null
    errorActividad = false
    lifecycleScope.launch {
        try {
            val resultado = withContext(Dispatchers.IO) {
                val detalle = accion()
                val resumenes = aplicacion.gestionarActividadesUseCase.listarResumen(SystemClock.elapsedRealtime())
                detalle to resumenes
            }
            if (actividadDetalleId == actividadId) aplicarDetalleActividad(resultado.first)
            actualizarResumenesActividades(resultado.second)
            mensajeActividad = mensajeExito
            errorActividad = false
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo guardar el movimiento de la actividad."
            errorActividad = true
        } finally {
            procesandoActividad = false
        }
    }
}

private fun MainActivity.aplicarDetalleActividad(detalle: DetalleActividad) {
    cargosActividad = detalle.cargos
    pagosActividad = detalle.pagos
    gastosActividad = detalle.gastos
    repartoActividad = detalle.reparto
}

private fun MainActivity.actualizarResumenesActividades(resumenes: List<ResumenActividad>) {
    resumenesActividad = resumenes
    actividadesCaja = resumenes.map { it.actividad }
}

private fun resumenReparto(reparto: RepartoActividad, nombres: Map<String, String>): String {
    val lineas = reparto.desglose.map { item ->
        val nombre = nombres[item.socioId] ?: item.socioId
        "$nombre: parte L ${item.participacion}, compensado L ${item.compensado}, " +
            "recibe L ${item.porRecibir}, pendiente L ${item.saldoPendiente}"
    }
    return (listOf("Reparto aplicado (residuo L ${reparto.residuo}):") + lineas).joinToString("\n")
}
