package com.larrysuarez.sirca.actividades.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
internal fun DetalleActividadCaja(
    actividad: ActividadCaja,
    socios: List<Socio>,
    cargos: List<CargoActividad>,
    pagos: List<PagoActividad>,
    gastos: List<GastoActividad>,
    reparto: RepartoActividad?,
    resumen: ResumenActividad?,
    cargando: Boolean,
    mensaje: String?,
    error: Boolean,
    onVolver: () -> Unit,
    onCrearCargo: (String, String, Int, String, String, String) -> Unit,
    onRegistrarPago: (String, String, String) -> Unit,
    onRegistrarGasto: (String, String, String, Long) -> Unit,
    onAplicarReparto: (Boolean) -> Unit,
    onCerrarActividad: () -> Unit
) {
    var socioSeleccionado by remember(socios) { mutableStateOf(socios.firstOrNull()?.id.orEmpty()) }
    var mostrarSocios by remember { mutableStateOf(false) }
    val nombres = socios.associate { it.id to it.nombre }
    val abierta = actividad.estado == ActividadCaja.Estado.ABIERTA
    val sinReparto = reparto == null

    Tarjeta(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(actividad.nombre, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onVolver) { Text("Cerrar detalle") }
            }
            ResumenEncabezado(cargos, pagos, reparto, resumen)
            if (abierta) {
                OutlinedButton(onClick = onCerrarActividad, enabled = !cargando) {
                    Text("Cerrar actividad")
                }
            }
            ActivityRepartoSection(reparto, nombres, !abierta, cargos.isNotEmpty(), cargando, onAplicarReparto)
            ActivityCargoForm(
                actividad = actividad,
                socioSeleccionado = socioSeleccionado,
                nombreSocioSeleccionado = nombres[socioSeleccionado] ?: "Seleccionar socio",
                habilitado = abierta && sinReparto && socios.isNotEmpty(),
                cargando = cargando,
                onElegirSocio = { mostrarSocios = true },
                onCrearCargo = onCrearCargo
            )
            ActivityPaymentForm(
                socioSeleccionado = socioSeleccionado,
                habilitado = socios.isNotEmpty(),
                cargando = cargando,
                onRegistrarPago = onRegistrarPago
            )
            ActivityExpenseForm(
                habilitado = abierta && sinReparto,
                cargando = cargando,
                onRegistrarGasto = onRegistrarGasto
            )
            if (mensaje != null) {
                Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
            if (cargando) CircularProgressIndicator()
            SaldosYMovimientosActividad(nombres, cargos, pagos, gastos, reparto)
        }
    }
    if (mostrarSocios) SelectorSocioDialog(socios, { socioSeleccionado = it; mostrarSocios = false }) {
        mostrarSocios = false
    }
}

@Composable
private fun ResumenEncabezado(
    cargos: List<CargoActividad>,
    pagos: List<PagoActividad>,
    reparto: RepartoActividad?,
    resumen: ResumenActividad?
) {
    val totalCargos = cargos.fold(Dinero.de("0.00")) { acc, c -> acc.sumar(Dinero.de(c.monto)) }
    val totalPagos = pagos.fold(Dinero.de("0.00")) { acc, p -> acc.sumar(Dinero.de(p.monto)) }
    val pendiente = resumen?.pendiente ?: totalCargos.restar(totalPagos).toString()
    Text("Total cargos (incluye pendientes): L $totalCargos · Recibido: L $totalPagos")
    if (reparto != null) {
        Text("Compensado por reparto: L ${reparto.totalCompensado()}")
    }
    Text("Pendiente por cobrar: L $pendiente", style = MaterialTheme.typography.titleSmall)
    if (resumen != null) {
        Text("Gastos: L ${resumen.totalGastos} · Ganancia/pérdida: L ${resumen.resultadoNeto}")
    }
}

@Composable
private fun SaldosYMovimientosActividad(
    nombres: Map<String, String>,
    cargos: List<CargoActividad>,
    pagos: List<PagoActividad>,
    gastos: List<GastoActividad>,
    reparto: RepartoActividad?
) {
    Text("Saldos por socio", style = MaterialTheme.typography.titleSmall)
    val idsSocios = (cargos.map { it.socioId } + pagos.map { it.socioId }).distinct()
    if (idsSocios.isEmpty()) Text("Todavía no hay participantes registrados.")
    idsSocios.forEach { id ->
        val adeudado = cargos.filter { it.socioId == id }
            .fold(Dinero.de("0.00")) { acc, c -> acc.sumar(Dinero.de(c.monto)) }
        val abonado = pagos.filter { it.socioId == id }
            .fold(Dinero.de("0.00")) { acc, p -> acc.sumar(Dinero.de(p.monto)) }
        val r = reparto?.porSocio(id)?.orElse(null)
        val compensado = r?.compensado ?: Dinero.de("0.00")
        val perdida = r?.perdidaAsumida() ?: Dinero.de("0.00")
        val saldo = adeudado.sumar(perdida).restar(abonado).restar(compensado)
        val saldoFinal = if (saldo.esNegativo()) Dinero.de("0.00") else saldo
        Text(
            "${nombres[id] ?: "Socio"}: cargo L $adeudado · pagado L $abonado" +
                (if (compensado.esPositivo()) " · compensado L $compensado" else "") +
                " · pendiente L $saldoFinal"
        )
    }
    if (cargos.isNotEmpty()) {
        Text("Cargos", style = MaterialTheme.typography.titleSmall)
        cargos.forEach { c ->
            Text("${nombres[c.socioId] ?: "Socio"} · ${c.concepto}: ${c.cantidad} × L ${c.precioUnitario} = L ${c.monto}")
        }
    }
    if (pagos.isNotEmpty()) {
        Text("Pagos recibidos", style = MaterialTheme.typography.titleSmall)
        pagos.forEach { p ->
            Text("${nombres[p.socioId] ?: "Socio"} · L ${p.monto}${if (p.observacion.isBlank()) "" else " · ${p.observacion}"}")
        }
    }
    if (gastos.isNotEmpty()) {
        Text("Gastos", style = MaterialTheme.typography.titleSmall)
        gastos.forEach { g ->
            Text("${g.concepto} · L ${g.monto} · pagado por ${g.pagadoPor}")
        }
    }
}

@Composable
private fun SelectorSocioDialog(
    socios: List<Socio>,
    onSeleccionar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Seleccionar socio") },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(socios, key = { it.id }) { socio ->
                    TextButton(onClick = { onSeleccionar(socio.id) }) { Text(socio.nombre) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

internal fun ActividadCaja.Tipo.etiqueta(): String = when (this) {
    ActividadCaja.Tipo.COMIDA -> "Comida"
    ActividadCaja.Tipo.RIFA -> "Rifa"
    ActividadCaja.Tipo.OTRA -> "Otra"
}
