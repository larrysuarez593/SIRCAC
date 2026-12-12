package com.larrysuarez.sirca

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo
import com.larrysuarez.sirca.domain.model.RegistrarPagoPrestamoUseCase
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
fun PantallaPrincipal(
    nombreSocio: String,
    nombreCaja: String,
    saldoCaja: String?,
    carteraActiva: String?,
    proximoVencimiento: Long?,
    cargandoProximoVencimiento: Boolean,
    errorProximoVencimiento: Boolean,
    prestamos: List<Prestamo>,
    cargandoPrestamos: Boolean,
    errorPrestamos: Boolean,
    puedeSolicitarPrestamo: Boolean,
    cargandoSolicitudPrestamo: Boolean,
    mensajeSolicitudPrestamo: String?,
    errorSolicitudPrestamo: Boolean,
    onSolicitarPrestamo: (String, String) -> Unit,
    onEditarSolicitudPrestamo: () -> Unit,
    puedeAprobarPrestamos: Boolean,
    solicitudesPendientes: List<Prestamo>,
    nombresSociosPorPrestamo: Map<String, String>,
    cargandoSolicitudesPendientes: Boolean,
    errorSolicitudesPendientes: Boolean,
    socioIdActivo: String?,
    cargandoVotoPrestamoId: String?,
    mensajeVotoPrestamo: String?,
    errorVotoPrestamo: Boolean,
    onRegistrarVoto: (String, String) -> Unit,
    puedeValidarExpedientes: Boolean,
    expedientesAprobados: List<Prestamo>,
    cargandoExpedientesAprobados: Boolean,
    errorExpedientesAprobados: Boolean,
    cargandoPapeleoPrestamoId: String?,
    mensajePapeleoPrestamo: String?,
    errorPapeleoPrestamo: Boolean,
    onPasarAPapeleo: (String) -> Unit,
    puedeDesembolsarPrestamos: Boolean,
    prestamosEnPapeleo: List<Prestamo>,
    cargandoPrestamosEnPapeleo: Boolean,
    errorPrestamosEnPapeleo: Boolean,
    cargandoDesembolsoPrestamoId: String?,
    mensajeDesembolsoPrestamo: String?,
    errorDesembolsoPrestamo: Boolean,
    onDesembolsarPrestamo: (String, Long) -> Unit,
    prestamosParaCobro: List<Prestamo>,
    cargandoPrestamosParaCobro: Boolean,
    errorPrestamosParaCobro: Boolean,
    cargandoPagoPrestamoId: String?,
    mensajePagoPrestamo: String?,
    errorPagoPrestamo: Boolean,
    onRegistrarPago: (String, String, String) -> Unit,
    puedeCustodiar: Boolean,
    tieneSaldoApertura: Boolean,
    saldoCustodia: String?,
    efectivoEnTransito: String?,
    transferenciasCustodia: List<TransferenciaEfectivo>,
    nombresCustodios: Map<String, String>,
    custodiosActivos: List<Pair<String, String>>,
    mensajeCustodia: String?,
    errorCustodia: Boolean,
    procesandoCustodia: Boolean,
    onIniciarTransferencia: (String, String) -> Unit,
    onRegistrarSaldoApertura: (String) -> Unit,
    onConfirmarTransferencia: (String) -> Unit,
    onCancelarTransferencia: (String) -> Unit,
    puedeRegistrarArqueo: Boolean,
    arqueosCaja: List<ArqueoCaja>,
    nombresOperadoresArqueo: Map<String, String>,
    cargandoArqueos: Boolean,
    procesandoArqueo: Boolean,
    mensajeArqueo: String?,
    errorArqueo: Boolean,
    onRealizarArqueo: (String, String) -> Unit,
    puedeGestionarSocios: Boolean,
    sociosCaja: List<Socio>,
    cargosAsignables: List<Cargo>,
    cargandoSociosCaja: Boolean,
    procesandoSocio: Boolean,
    mensajeGestionSocios: String?,
    errorGestionSocios: Boolean,
    onRegistrarSocio: (String, String, String, Cargo, CharArray) -> Unit,
    onCambiarCargoSocio: (String, Cargo) -> Unit,
    onCambiarEstadoSocio: (String, Boolean) -> Unit,
    movimientos: List<MovimientoCaja>,
    ultimoReciboGenerado: ReciboPago?,
    onCompartirReciboPdf: () -> Unit,
    onCompartirReciboWhatsApp: () -> Unit,
    onExportarLibroDiarioCsv: () -> Unit,
    onGenerarPagarePdf: (String) -> Unit,
    puedeRegistrarAhorros: Boolean,
    aportesCaja: List<Aporte>,
    totalAportesCaja: String?,
    cargandoAportes: Boolean,
    procesandoAporte: Boolean,
    mensajeAporte: String?,
    errorAporte: Boolean,
    onRegistrarAporte: (String, String, String, String) -> Unit,
    puedeGestionarActividades: Boolean,
    actividades: List<ActividadCaja>,
    resumenesActividad: List<ResumenActividad>,
    gruposTurno: List<GrupoTurno>,
    configuracionRotacion: ConfiguracionRotacion,
    cargosActividad: List<CargoActividad>,
    pagosActividad: List<PagoActividad>,
    gastosActividad: List<GastoActividad>,
    cargandoDetalleActividad: Boolean,
    cargandoActividades: Boolean,
    procesandoActividad: Boolean,
    mensajeActividad: String?,
    errorActividad: Boolean,
    onSeleccionarActividad: (String) -> Unit,
    onRegistrarCargoActividad: (String, String, String, Int, String) -> Unit,
    onRegistrarPagoActividad: (String, String, String, String) -> Unit,
    onRegistrarGastoActividad: (String, String, String, String, Long) -> Unit,
    onExportarReporteActividades: (List<ResumenActividad>) -> Unit,
    onCrearActividad: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo) -> Unit,
    onCrearGrupoTurno: (String, List<String>) -> Unit,
    onActualizarGrupoTurno: (String, List<String>) -> Unit,
    onMoverGrupoTurno: (String, Int) -> Unit,
    onConfigurarRotacion: (Long, Boolean) -> Unit,
    puedeRespaldarDatos: Boolean,
    procesandoRespaldo: Boolean,
    mensajeRespaldo: String?,
    errorRespaldo: Boolean,
    onExportarRespaldo: (Uri, CharArray) -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
    onCerrarSesion: () -> Unit
) {
    var destinoSeleccionado by remember(
        puedeGestionarSocios, puedeRespaldarDatos, puedeRegistrarAhorros,
        puedeGestionarActividades
    ) {
        mutableStateOf(DestinoPrincipal.INICIO)
    }
    val destinos = buildList {
        add(DestinoPrincipal.INICIO)
        add(DestinoPrincipal.CREDITOS)
        if (puedeRegistrarAhorros) add(DestinoPrincipal.AHORROS)
        if (puedeGestionarActividades) add(DestinoPrincipal.ACTIVIDADES)
        add(DestinoPrincipal.CAJA)
        if (puedeGestionarSocios || puedeRespaldarDatos) add(DestinoPrincipal.GESTION)
    }
    Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hola, $nombreSocio", style = MaterialTheme.typography.titleLarge)
                    Text(nombreCaja, style = MaterialTheme.typography.bodyMedium)
                }
                Button(onClick = onCerrarSesion) {
                    Text("Salir")
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Liquidez de caja", style = MaterialTheme.typography.titleMedium)
                    if (saldoCaja == null) {
                        if (error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L $saldoCaja",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && puedeCustodiar) {
            item {
                TarjetaCustodiaEfectivo(
                    socioId = socioIdActivo.orEmpty(),
                    tieneSaldoApertura = tieneSaldoApertura,
                    saldo = saldoCustodia,
                    enTransito = efectivoEnTransito,
                    transferencias = transferenciasCustodia,
                    nombres = nombresCustodios,
                    custodios = custodiosActivos,
                    mensaje = mensajeCustodia,
                    error = errorCustodia,
                    procesando = procesandoCustodia,
                    onEnviar = onIniciarTransferencia,
                    onRegistrarApertura = onRegistrarSaldoApertura,
                    onConfirmar = onConfirmarTransferencia,
                    onCancelar = onCancelarTransferencia
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && puedeRegistrarArqueo) {
            item {
                TarjetaArqueoCaja(
                    arqueos = arqueosCaja,
                    nombresOperadores = nombresOperadoresArqueo,
                    cargando = cargandoArqueos,
                    procesando = procesandoArqueo,
                    mensaje = mensajeArqueo,
                    error = errorArqueo,
                    onRealizar = onRealizarArqueo
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.GESTION && puedeGestionarSocios) {
            item {
                TarjetaGestionSocios(
                    socioIdActual = socioIdActivo.orEmpty(),
                    socios = sociosCaja,
                    cargosAsignables = cargosAsignables,
                    cargando = cargandoSociosCaja,
                    procesando = procesandoSocio,
                    mensaje = mensajeGestionSocios,
                    error = errorGestionSocios,
                    onRegistrar = onRegistrarSocio,
                    onCambiarCargo = onCambiarCargoSocio,
                    onCambiarEstado = onCambiarEstadoSocio
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.INICIO) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Próximo vencimiento", style = MaterialTheme.typography.titleMedium)
                    if (cargandoProximoVencimiento) {
                        CircularProgressIndicator()
                    } else if (errorProximoVencimiento) {
                        Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else if (proximoVencimiento == null) {
                        Text("No hay cuotas pendientes.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        val fecha = DateFormat.getDateInstance(DateFormat.MEDIUM)
                            .format(Date(proximoVencimiento))
                        Text(
                            "Vence el $fecha",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.INICIO) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Cartera activa", style = MaterialTheme.typography.titleMedium)
                    if (carteraActiva == null) {
                        if (error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L $carteraActiva",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CREDITOS) {
        if (puedeAprobarPrestamos) {
            item { Text("Solicitudes del comité", style = MaterialTheme.typography.titleMedium) }
            if (mensajeVotoPrestamo != null) {
                item {
                    Text(
                        mensajeVotoPrestamo,
                        color = if (errorVotoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                cargandoSolicitudesPendientes -> item { CircularProgressIndicator() }
                errorSolicitudesPendientes -> item {
                    Text("No se pudieron consultar las solicitudes.", color = MaterialTheme.colorScheme.error)
                }
                solicitudesPendientes.isEmpty() -> item {
                    Text("No hay solicitudes pendientes de aprobación.")
                }
                else -> items(solicitudesPendientes, key = { "solicitud-${it.id}" }) { solicitud ->
                    TarjetaSolicitudPendiente(
                        prestamo = solicitud,
                        nombreSocio = nombresSociosPorPrestamo[solicitud.id] ?: "Socio sin nombre",
                        socioId = socioIdActivo,
                        cargando = cargandoVotoPrestamoId != null,
                        yaEstaCargando = cargandoVotoPrestamoId == solicitud.id,
                        onRegistrarVoto = onRegistrarVoto
                    )
                }
            }
        }

        if (puedeValidarExpedientes) {
            item { Text("Expedientes aprobados", style = MaterialTheme.typography.titleMedium) }
            if (mensajePapeleoPrestamo != null) {
                item {
                    Text(
                        mensajePapeleoPrestamo,
                        color = if (errorPapeleoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                cargandoExpedientesAprobados -> item { CircularProgressIndicator() }
                errorExpedientesAprobados -> item {
                    Text("No se pudieron consultar los expedientes aprobados.",
                        color = MaterialTheme.colorScheme.error)
                }
                expedientesAprobados.isEmpty() -> item {
                    Text("No hay expedientes aprobados por validar.")
                }
                else -> items(expedientesAprobados, key = { "expediente-${it.id}" }) { prestamo ->
                    TarjetaExpedienteAprobado(
                        prestamo = prestamo,
                        nombreSocio = nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = cargandoPapeleoPrestamoId != null,
                        yaEstaCargando = cargandoPapeleoPrestamoId == prestamo.id,
                        onPasarAPapeleo = onPasarAPapeleo
                    )
                }
            }
        }

        if (puedeDesembolsarPrestamos) {
            item { Text("Créditos listos para desembolso", style = MaterialTheme.typography.titleMedium) }
            if (mensajeDesembolsoPrestamo != null) {
                item {
                    Text(
                        mensajeDesembolsoPrestamo,
                        color = if (errorDesembolsoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                cargandoPrestamosEnPapeleo -> item { CircularProgressIndicator() }
                errorPrestamosEnPapeleo -> item {
                    Text("No se pudieron consultar los créditos en papeleo.",
                        color = MaterialTheme.colorScheme.error)
                }
                prestamosEnPapeleo.isEmpty() -> item {
                    Text("No hay créditos listos para desembolso.")
                }
                else -> items(prestamosEnPapeleo, key = { "desembolso-${it.id}" }) { prestamo ->
                    TarjetaPrestamoEnPapeleo(
                        prestamo = prestamo,
                        nombreSocio = nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = cargandoDesembolsoPrestamoId != null,
                        yaEstaCargando = cargandoDesembolsoPrestamoId == prestamo.id,
                        onDesembolsar = onDesembolsarPrestamo,
                        onGenerarPagare = onGenerarPagarePdf
                    )
                }
            }
        }

        if (puedeDesembolsarPrestamos) {
            item { Text("Registrar pagos", style = MaterialTheme.typography.titleMedium) }
            if (mensajePagoPrestamo != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            mensajePagoPrestamo,
                            color = if (errorPagoPrestamo) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        if (!errorPagoPrestamo && ultimoReciboGenerado != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onCompartirReciboPdf) {
                                    Text("Ver/Compartir Recibo PDF")
                                }
                                OutlinedButton(onClick = onCompartirReciboWhatsApp) {
                                    Text("WhatsApp")
                                }
                            }
                        }
                    }
                }
            }
            when {
                cargandoPrestamosParaCobro -> item { CircularProgressIndicator() }
                errorPrestamosParaCobro -> item {
                    Text("No se pudieron consultar los préstamos para cobro.",
                        color = MaterialTheme.colorScheme.error)
                }
                prestamosParaCobro.isEmpty() -> item {
                    Text("No hay préstamos desembolsados pendientes de pago.")
                }
                else -> items(prestamosParaCobro, key = { "pago-${it.id}" }) { prestamo ->
                    TarjetaPagoPrestamo(
                        prestamo = prestamo,
                        nombreSocio = nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = cargandoPagoPrestamoId != null,
                        yaEstaCargando = cargandoPagoPrestamoId == prestamo.id,
                        onRegistrarPago = onRegistrarPago
                    )
                }
            }
        }

        item { Text("Mis préstamos", style = MaterialTheme.typography.titleMedium) }
        when {
            cargandoPrestamos -> item { CircularProgressIndicator() }
            errorPrestamos -> item {
                Text("No se pudieron consultar tus préstamos.", color = MaterialTheme.colorScheme.error)
            }
            prestamos.isEmpty() -> item {
                Text("Aún no tienes préstamos solicitados.", style = MaterialTheme.typography.bodyMedium)
            }
            else -> items(prestamos, key = { "prestamo-${it.id}" }) { prestamo ->
                TarjetaPrestamo(prestamo)
            }
        }

        if (puedeSolicitarPrestamo) {
            item {
                FormularioSolicitudPrestamo(
                    cargando = cargandoSolicitudPrestamo,
                    mensaje = mensajeSolicitudPrestamo,
                    esError = errorSolicitudPrestamo,
                    onSolicitar = onSolicitarPrestamo,
                    onEditar = onEditarSolicitudPrestamo
                )
            }
        }
        }

        if (destinoSeleccionado == DestinoPrincipal.GESTION && puedeRespaldarDatos) {
            item {
                TarjetaRespaldoDatos(
                    procesando = procesandoRespaldo,
                    mensaje = mensajeRespaldo,
                    esError = errorRespaldo,
                    onExportar = onExportarRespaldo
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.AHORROS && puedeRegistrarAhorros) {
            item {
                TarjetaAhorros(
                    socios = sociosCaja,
                    aportes = aportesCaja,
                    totalAportes = totalAportesCaja,
                    cargando = cargandoAportes,
                    procesando = procesandoAporte,
                    mensaje = mensajeAporte,
                    esError = errorAporte,
                    onRegistrar = onRegistrarAporte
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.ACTIVIDADES && puedeGestionarActividades) {
            item {
                PantallaActividades(
                    actividades = actividades,
                    resumenes = resumenesActividad,
                    grupos = gruposTurno,
                    configuracionRotacion = configuracionRotacion,
                    socios = sociosCaja,
                    cargos = cargosActividad,
                    pagos = pagosActividad,
                    gastos = gastosActividad,
                    cargandoDetalle = cargandoDetalleActividad,
                    cargando = cargandoActividades,
                    procesando = procesandoActividad,
                    mensaje = mensajeActividad,
                    error = errorActividad,
                    onSeleccionar = onSeleccionarActividad,
                    onCrearCargo = onRegistrarCargoActividad,
                    onRegistrarPago = onRegistrarPagoActividad,
                    onRegistrarGasto = onRegistrarGastoActividad,
                    onCrear = onCrearActividad,
                    onCrearGrupo = onCrearGrupoTurno,
                    onActualizarGrupo = onActualizarGrupoTurno,
                    onMoverGrupo = onMoverGrupoTurno,
                    onConfigurarRotacion = onConfigurarRotacion,
                    onExportarReporte = onExportarReporteActividades
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA) item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium)
                if (movimientos.isNotEmpty()) {
                    OutlinedButton(onClick = onExportarLibroDiarioCsv) {
                        Text("Exportar CSV")
                    }
                }
            }
        }
        if (error != null && destinoSeleccionado == DestinoPrincipal.CAJA) {
            item { Text(error, color = MaterialTheme.colorScheme.error) }
        }
        if (destinoSeleccionado == DestinoPrincipal.CAJA && movimientos.isEmpty()) {
            item {
                Text("Todavía no hay movimientos registrados.", style = MaterialTheme.typography.bodyMedium)
            }
        } else if (destinoSeleccionado == DestinoPrincipal.CAJA) {
            items(movimientos, key = { "movimiento-${it.id}" }) { movimiento ->
                MovimientoFila(movimiento)
            }
        }
    }
    NavigationBar {
        destinos.forEach { destino ->
            NavigationBarItem(
                selected = destinoSeleccionado == destino,
                onClick = { destinoSeleccionado = destino },
                icon = { Text(destino.simbolo) },
                label = { Text(destino.etiqueta) }
            )
        }
    }
    }
}

private enum class DestinoPrincipal(val etiqueta: String, val simbolo: String) {
    INICIO("Inicio", "⌂"),
    CREDITOS("Créditos", "L"),
    AHORROS("Ahorros", "$"),
    ACTIVIDADES("Actividades", "✦"),
    CAJA("Caja", "¤"),
    GESTION("Gestión", "⚙")
}

@Composable
private fun TarjetaAhorros(
    socios: List<Socio>,
    aportes: List<Aporte>,
    totalAportes: String?,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onRegistrar: (String, String, String, String) -> Unit
) {
    var socioId by remember(socios) { mutableStateOf(socios.firstOrNull()?.id.orEmpty()) }
    var tipo by remember { mutableStateOf(Aporte.AHORRO) }
    var monto by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var elegirSocio by remember { mutableStateOf(false) }
    val socioSeleccionado = socios.firstOrNull { it.id == socioId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ahorros y aportaciones", style = MaterialTheme.typography.titleLarge)
                Text("Total recibido: L ${totalAportes ?: "0.00"}",
                    style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { elegirSocio = true }, enabled = !procesando) {
                    Text(socioSeleccionado?.let { "Socio: ${it.nombre}" } ?: "Seleccionar socio")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { tipo = Aporte.AHORRO }, enabled = !procesando) {
                        Text(if (tipo == Aporte.AHORRO) "✓ Ahorro" else "Ahorro")
                    }
                    OutlinedButton(onClick = { tipo = Aporte.APORTACION_ORDINARIA }, enabled = !procesando) {
                        Text(if (tipo == Aporte.APORTACION_ORDINARIA) "✓ Aportación" else "Aportación")
                    }
                }
                OutlinedTextField(
                    value = monto,
                    onValueChange = { if (it.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) monto = it },
                    label = { Text("Monto en lempiras") },
                    singleLine = true,
                    enabled = !procesando,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = { observaciones = it.take(160) },
                    label = { Text("Observaciones (opcional)") },
                    enabled = !procesando,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val id = socioId
                        val valor = monto.toBigDecimalOrNull()
                        if (id.isNotBlank() && valor != null && valor > java.math.BigDecimal.ZERO) {
                            onRegistrar(id, valor.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(), tipo, observaciones)
                            monto = ""
                            observaciones = ""
                        }
                    },
                    enabled = !procesando && !cargando && socioSeleccionado != null
                            && monto.toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true
                ) {
                    if (procesando) CircularProgressIndicator() else Text("Registrar depósito")
                }
                if (mensaje != null) {
                    Text(mensaje, color = if (esError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary)
                }
            }
        }

        Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium)
        if (cargando) CircularProgressIndicator()
        else if (aportes.isEmpty()) Text("Todavía no hay depósitos ni aportaciones.")
        else aportes.forEach { aporte ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val nombre = socios.firstOrNull { it.id == aporte.socioId }?.nombre ?: "Socio"
                    Text(nombre, style = MaterialTheme.typography.titleSmall)
                    Text(if (aporte.tipo == Aporte.AHORRO) "Ahorro" else "Aportación ordinaria")
                    Text("L ${aporte.monto}")
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(aporte.fechaMillis)), style = MaterialTheme.typography.bodySmall)
                    if (aporte.observaciones.isNotBlank()) Text(aporte.observaciones)
                }
            }
        }
    }

    if (elegirSocio) {
        AlertDialog(
            onDismissRequest = { elegirSocio = false },
            title = { Text("Seleccionar socio") },
            text = {
                Column {
                    socios.filter { it.esActivo() }.forEach { socio ->
                        TextButton(onClick = { socioId = socio.id; elegirSocio = false }) {
                            Text("${socio.nombre} · ${socio.dni}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { elegirSocio = false }) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun TarjetaRespaldoDatos(
    procesando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onExportar: (Uri, CharArray) -> Unit
) {
    var mostrarDialogo by remember { mutableStateOf(false) }
    var contrasena by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }
    var contrasenaPendiente by remember { mutableStateOf<CharArray?>(null) }

    val selectorDestino = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val valor = contrasenaPendiente
        contrasenaPendiente = null
        if (uri != null && valor != null) {
            onExportar(uri, valor)
        } else {
            valor?.fill('\u0000')
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium)
            Text(
                "Exporta una copia cifrada de la base local. Conserva el archivo y su contraseña en lugares seguros.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = {
                    errorLocal = null
                    contrasena = ""
                    confirmacion = ""
                    mostrarDialogo = true
                },
                enabled = !procesando
            ) {
                if (procesando) CircularProgressIndicator()
                else Text("Crear copia cifrada")
            }
            if (mensaje != null) {
                Text(
                    mensaje,
                    color = if (esError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogo = false
                contrasena = ""
                confirmacion = ""
            },
            title = { Text("Proteger copia de seguridad") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Usa al menos 12 caracteres y guarda la contraseña en un lugar seguro.")
                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = { contrasena = it },
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    OutlinedTextField(
                        value = confirmacion,
                        onValueChange = { confirmacion = it },
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    if (errorLocal != null) {
                        Text(errorLocal!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            contrasena.length < 12 -> errorLocal =
                                "La contraseña debe tener al menos 12 caracteres."
                            contrasena != confirmacion -> errorLocal =
                                "Las contraseñas no coinciden."
                            else -> {
                                contrasenaPendiente = contrasena.toCharArray()
                                mostrarDialogo = false
                                selectorDestino.launch("SIRCA-respaldo.sirca")
                                contrasena = ""
                                confirmacion = ""
                            }
                        }
                    }
                ) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarDialogo = false
                        contrasena = ""
                        confirmacion = ""
                    }
                ) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun TarjetaArqueoCaja(
    arqueos: List<ArqueoCaja>,
    nombresOperadores: Map<String, String>,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    error: Boolean,
    onRealizar: (String, String) -> Unit
) {
    var efectivoContado by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Arqueo de caja", style = MaterialTheme.typography.titleMedium)
            Text("Compara el efectivo contado con la liquidez digital actual.")
            OutlinedTextField(
                value = efectivoContado,
                onValueChange = { efectivoContado = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Efectivo contado (L)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = observaciones,
                onValueChange = { observaciones = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observaciones (requeridas si hay diferencia)") }
            )
            Button(
                onClick = {
                    onRealizar(efectivoContado, observaciones)
                    efectivoContado = ""
                    observaciones = ""
                },
                enabled = !procesando && efectivoContado.isNotBlank()
            ) {
                if (procesando) CircularProgressIndicator() else Text("Registrar arqueo")
            }
            if (mensaje != null) {
                Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
            Text("Arqueos recientes", style = MaterialTheme.typography.titleSmall)
            if (cargando) CircularProgressIndicator()
            else if (arqueos.isEmpty()) Text("Aún no hay arqueos registrados.")
            else arqueos.forEach { arqueo ->
                val fecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(arqueo.fechaMillis))
                Text("$fecha · ${nombresOperadores[arqueo.realizadoPor] ?: "Directivo"}")
                Text("Esperado L ${arqueo.saldoEsperado} · contado L ${arqueo.efectivoContado} · diferencia L ${arqueo.diferencia}")
                if (arqueo.observaciones.isNotBlank()) Text("Observación: ${arqueo.observaciones}")
            }
        }
    }
}

@Composable
private fun TarjetaCustodiaEfectivo(
    socioId: String,
    tieneSaldoApertura: Boolean,
    saldo: String?,
    enTransito: String?,
    transferencias: List<TransferenciaEfectivo>,
    nombres: Map<String, String>,
    custodios: List<Pair<String, String>>,
    mensaje: String?,
    error: Boolean,
    procesando: Boolean,
    onEnviar: (String, String) -> Unit,
    onRegistrarApertura: (String) -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: (String) -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var apertura by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Efectivo bajo tu custodia", style = MaterialTheme.typography.titleMedium)
            Text(if (saldo == null) "Saldo no disponible" else "Disponible: L $saldo")
            Text(if (enTransito == null) "En tránsito: no disponible" else "En tránsito en la caja: L $enTransito")
            if (!tieneSaldoApertura) {
                Text("Registra una sola vez el efectivo que ya tienes al iniciar el control.")
                OutlinedTextField(
                    value = apertura,
                    onValueChange = { apertura = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Saldo físico inicial (L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(onClick = { onRegistrarApertura(apertura); apertura = "" },
                    enabled = !procesando && apertura.isNotBlank()) {
                    Text("Registrar saldo inicial")
                }
            }
            if (custodios.isNotEmpty()) {
                OutlinedTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Monto a entregar (L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                custodios.forEach { (id, nombre) ->
                    Button(onClick = { onEnviar(id, monto); monto = "" },
                        enabled = !procesando && monto.isNotBlank()) {
                        Text("Enviar efectivo a $nombre")
                    }
                }
            }
            if (mensaje != null) Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            if (transferencias.isEmpty()) {
                Text("No hay transferencias registradas.")
            } else {
                transferencias.forEach { transferencia ->
                    val soyRemitente = transferencia.remitenteId == socioId
                    val contraparte = if (soyRemitente) transferencia.destinatarioId else transferencia.remitenteId
                    Text("L ${transferencia.monto} · ${if (soyRemitente) "Para" else "De"} ${nombres[contraparte] ?: "directivo"}")
                    when (transferencia.estado) {
                        TransferenciaEfectivo.Estado.PENDIENTE -> {
                            Text(if (soyRemitente) "Pendiente de confirmación del receptor" else "Efectivo pendiente de recepción")
                            if (soyRemitente) {
                                TextButton(onClick = { onCancelar(transferencia.id) }, enabled = !procesando) {
                                    Text("Cancelar si aún no entregaste el efectivo")
                                }
                            } else {
                                Button(onClick = { onConfirmar(transferencia.id) }, enabled = !procesando) {
                                    Text("Confirmar recepción")
                                }
                            }
                        }
                        TransferenciaEfectivo.Estado.RECIBIDA -> Text("Recibida")
                        TransferenciaEfectivo.Estado.CANCELADA -> Text("Cancelada")
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaPagoPrestamo(
    prestamo: Prestamo,
    nombreSocio: String,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onRegistrarPago: (String, String, String) -> Unit
) {
    var monto by remember(prestamo.id, prestamo.saldoPendiente.toString()) {
        mutableStateOf("")
    }
    var pin by remember(prestamo.id, prestamo.saldoPendiente.toString()) {
        mutableStateOf("")
    }
    val requierePin = try {
        val cantidad = Dinero.de(monto.trim().replace(',', '.'))
        cantidad.minimo(RegistrarPagoPrestamoUseCase.PIN_PAGO_MINIMO)
            .equals(RegistrarPagoPrestamoUseCase.PIN_PAGO_MINIMO)
    } catch (exception: IllegalArgumentException) {
        false
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Saldo de capital: L ${prestamo.saldoPendiente}")
            val vencimiento = DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(Date(prestamo.proximoVencimiento))
            Text("Próximo vencimiento: $vencimiento")
            OutlinedTextField(
                value = monto,
                onValueChange = {
                    monto = it
                    pin = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monto recibido en lempiras") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            if (requierePin) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Confirma tu PIN de custodio") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )
            }
            Button(
                onClick = {
                    onRegistrarPago(prestamo.id, monto, pin)
                    pin = ""
                },
                enabled = !cargando && monto.isNotBlank() && (!requierePin || pin.isNotBlank())
            ) {
                if (yaEstaCargando) CircularProgressIndicator()
                else Text("Registrar pago")
            }
        }
    }
}

private fun fechaUnMesDespues(): Long = Calendar.getInstance().apply {
    add(Calendar.MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun inicioDeManana(): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

@Composable
private fun TarjetaPrestamoEnPapeleo(
    prestamo: Prestamo,
    nombreSocio: String,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onDesembolsar: (String, Long) -> Unit,
    onGenerarPagare: (String) -> Unit
) {
    val context = LocalContext.current
    var primerVencimiento by remember(prestamo.id) {
        mutableStateOf(fechaUnMesDespues())
    }
    var confirmarDesembolso by remember(prestamo.id) { mutableStateOf(false) }
    val fechaVisible = DateFormat.getDateInstance(DateFormat.MEDIUM)
        .format(Date(primerVencimiento))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto aprobado: L ${prestamo.montoBase}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Button(
                onClick = {
                    val fecha = Calendar.getInstance().apply {
                        timeInMillis = primerVencimiento
                    }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            primerVencimiento = Calendar.getInstance().apply {
                                set(year, month, day, 12, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        },
                        fecha.get(Calendar.YEAR),
                        fecha.get(Calendar.MONTH),
                        fecha.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.minDate = inicioDeManana()
                    }.show()
                },
                enabled = !cargando
            ) {
                Text("Primer vencimiento: $fechaVisible")
            }
            Button(
                onClick = { confirmarDesembolso = true },
                enabled = !cargando
            ) {
                if (yaEstaCargando) CircularProgressIndicator()
                else Text("Registrar desembolso")
            }
            OutlinedButton(
                onClick = { onGenerarPagare(prestamo.id) },
                enabled = !cargando
            ) {
                Text("Generar Pagaré PDF")
            }
        }
    }
    if (confirmarDesembolso) {
        AlertDialog(
            onDismissRequest = { confirmarDesembolso = false },
            title = { Text("Confirmar desembolso") },
            text = {
                Text("Se registrará un egreso de L ${prestamo.montoBase} para $nombreSocio. " +
                    "El primer vencimiento será $fechaVisible.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDesembolso = false
                        onDesembolsar(prestamo.id, primerVencimiento)
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDesembolso = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TarjetaExpedienteAprobado(
    prestamo: Prestamo,
    nombreSocio: String,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onPasarAPapeleo: (String) -> Unit
) {
    var confirmarPaso by remember(prestamo.id) { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto aprobado: L ${prestamo.montoBase}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Text("Votos recibidos: ${prestamo.aprobaciones.size} de 2")
            Button(
                onClick = { confirmarPaso = true },
                enabled = !cargando
            ) {
                if (yaEstaCargando) CircularProgressIndicator()
                else Text("Pasar a papeleo")
            }
        }
    }
    if (confirmarPaso) {
        AlertDialog(
            onDismissRequest = { confirmarPaso = false },
            title = { Text("Confirmar expediente") },
            text = {
                Text("¿Confirmas que el expediente está listo para pasar a papeleo?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarPaso = false
                        onPasarAPapeleo(prestamo.id)
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarPaso = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TarjetaSolicitudPendiente(
    prestamo: Prestamo,
    nombreSocio: String,
    socioId: String?,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onRegistrarVoto: (String, String) -> Unit
) {
    var montoPropuesto by remember(prestamo.id) {
        mutableStateOf(prestamo.montoSolicitado.toString())
    }
    val yaVoto = socioId != null && prestamo.aprobaciones.any { it.miembroId == socioId }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto solicitado: L ${prestamo.montoSolicitado}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Text("Votos recibidos: ${prestamo.aprobaciones.size} de 2")
            prestamo.aprobaciones.forEach { voto: VotoAprobacionPrestamo ->
                Text("Propuesta registrada: L ${voto.montoPropuesto}")
            }
            if (yaVoto) {
                Text("Ya registraste tu voto para esta solicitud.")
            } else {
                OutlinedTextField(
                    value = montoPropuesto,
                    onValueChange = { montoPropuesto = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Monto que propones") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(
                    onClick = { onRegistrarVoto(prestamo.id, montoPropuesto) },
                    enabled = !cargando && montoPropuesto.isNotBlank()
                ) {
                    if (yaEstaCargando) CircularProgressIndicator()
                    else Text("Registrar voto")
                }
            }
        }
    }
}

@Composable
private fun FormularioSolicitudPrestamo(
    cargando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onSolicitar: (String, String) -> Unit,
    onEditar: () -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var plazo by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Solicitar crédito", style = MaterialTheme.typography.titleMedium)
            Text(
                "La solicitud se registrará a nombre de tu usuario actual.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = monto,
                onValueChange = {
                    monto = it
                    onEditar()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monto en lempiras") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = plazo,
                onValueChange = {
                    plazo = it
                    onEditar()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Plazo en meses") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            if (mensaje != null) {
                Text(
                    mensaje,
                    color = if (esError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = { onSolicitar(monto, plazo) },
                enabled = !cargando
                    && monto.isNotBlank()
                    && plazo.isNotBlank()
                    && (mensaje == null || esError)
            ) {
                if (cargando) CircularProgressIndicator()
                else Text("Registrar solicitud")
            }
        }
    }
}

@Composable
private fun TarjetaPrestamo(prestamo: Prestamo) {
    val estado = when (prestamo.estado) {
        EstadoPrestamo.SOLICITADO -> "En revisión"
        EstadoPrestamo.APROBADO -> "Aprobado"
        EstadoPrestamo.EN_PAPELEO -> "En papeleo"
        EstadoPrestamo.DESEMBOLSADO -> "Desembolsado"
        EstadoPrestamo.RECHAZADO -> "Rechazado"
        EstadoPrestamo.CANCELADO -> "Pagado"
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(estado, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Solicitado: L ${prestamo.montoSolicitado}")
            if (prestamo.estado == EstadoPrestamo.DESEMBOLSADO
                || prestamo.estado == EstadoPrestamo.CANCELADO
            ) {
                Text("Saldo pendiente: L ${prestamo.saldoPendiente}")
            }
        }
    }
}

@Composable
private fun MovimientoFila(movimiento: MovimientoCaja) {
    val tipo = when (movimiento.tipo) {
        MovimientoCaja.TIPO_PAGO_CUOTA -> "Pago de cuota"
        MovimientoCaja.TIPO_DESEMBOLSO -> "Desembolso"
        MovimientoCaja.TIPO_AHORRO -> "Depósito de ahorro"
        MovimientoCaja.TIPO_APORTACION_ORDINARIA -> "Aportación ordinaria"
        else -> movimiento.tipo
    }
    val fecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        .format(Date(movimiento.fechaMillis))

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tipo, style = MaterialTheme.typography.bodyLarge)
                Text(fecha, style = MaterialTheme.typography.bodySmall)
            }
            Text("L ${movimiento.monto}", fontWeight = FontWeight.Medium)
        }
    }
}
