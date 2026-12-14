package com.larrysuarez.sirca.ui.dashboard.activities.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.core.util.Dinero
import com.larrysuarez.sirca.domain.model.ActividadCaja
import java.math.BigDecimal
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
internal fun ActivityCargoForm(
    actividad: ActividadCaja,
    socioSeleccionado: String,
    nombreSocioSeleccionado: String,
    habilitado: Boolean,
    cargando: Boolean,
    onElegirSocio: () -> Unit,
    onCrearCargo: (String, String, Int, String, String, String) -> Unit
) {
    var concepto by remember(actividad.id) { mutableStateOf(conceptoInicialPorTipo(actividad.tipo)) }
    var cantidad by remember(actividad.id) { mutableStateOf("1") }
    var precio by remember(actividad.id) { mutableStateOf(actividad.precioPredeterminado) }
    var pagoInicial by remember(actividad.id) { mutableStateOf("") }
    var observacion by remember(actividad.id) { mutableStateOf("") }

    val totalEstimado = calcularTotalEstimado(precio, cantidad)
    val precioValido = (precio.toBigDecimalOrNull()?.signum() ?: 0) > 0
    val pagoValido = validarPagoInicial(pagoInicial, totalEstimado)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Registrar participación", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = onElegirSocio, enabled = habilitado) {
            Text(nombreSocioSeleccionado)
        }
        OutlinedTextField(
            value = concepto, onValueChange = { concepto = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Concepto") }, singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cantidad, onValueChange = { cantidad = it.filter(Char::isDigit) },
                modifier = Modifier.weight(1f), label = { Text("Cantidad") }, singleLine = true
            )
            OutlinedTextField(
                value = precio, onValueChange = { precio = it },
                modifier = Modifier.weight(1f), label = { Text("Precio por unidad (L)") }, singleLine = true
            )
        }
        Text("Total calculado: L ${totalEstimado ?: "—"}")
        OutlinedTextField(
            value = pagoInicial, onValueChange = { pagoInicial = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Pago recibido ahora (L, opcional)") }, singleLine = true
        )
        if (pagoInicial.isNotBlank()) {
            OutlinedTextField(
                value = observacion, onValueChange = { observacion = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Observación del pago (opcional)") }
            )
        }
        Button(
            onClick = {
                onCrearCargo(
                    socioSeleccionado, concepto.trim(), cantidad.toIntOrNull() ?: 0,
                    precio.trim(), pagoInicial.trim(), observacion.trim()
                )
                cantidad = "1"
                precio = actividad.precioPredeterminado
                pagoInicial = ""
                observacion = ""
            },
            enabled = !cargando && habilitado && socioSeleccionado.isNotBlank() &&
                concepto.isNotBlank() && (cantidad.toIntOrNull() ?: 0) > 0 && precioValido && pagoValido
        ) { Text("Agregar cargo") }
    }
}

@Composable
internal fun ActivityPaymentForm(
    socioSeleccionado: String,
    habilitado: Boolean,
    cargando: Boolean,
    onRegistrarPago: (String, String, String) -> Unit
) {
    var montoPago by remember { mutableStateOf("") }
    var observacionPago by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Registrar pago de saldo pendiente", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = montoPago, onValueChange = { montoPago = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Monto recibido (L)") }, singleLine = true
        )
        OutlinedTextField(
            value = observacionPago, onValueChange = { observacionPago = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Observación (opcional)") }
        )
        Button(
            onClick = {
                onRegistrarPago(socioSeleccionado, montoPago.trim(), observacionPago.trim())
                montoPago = ""
                observacionPago = ""
            },
            enabled = !cargando && habilitado && socioSeleccionado.isNotBlank() &&
                (montoPago.toBigDecimalOrNull()?.signum() ?: 0) > 0
        ) { Text("Registrar pago") }
    }
}

@Composable
internal fun ActivityExpenseForm(
    habilitado: Boolean,
    cargando: Boolean,
    onRegistrarGasto: (String, String, String, Long) -> Unit
) {
    val contexto = LocalContext.current
    var conceptoGasto by remember { mutableStateOf("") }
    var montoGasto by remember { mutableStateOf("") }
    var pagadoPor by remember { mutableStateOf("") }
    var fechaGasto by remember { mutableLongStateOf(System.currentTimeMillis()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Registrar gasto pagado", style = MaterialTheme.typography.titleSmall)
        Text("El gasto se descuenta de la liquidez de caja.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = conceptoGasto, onValueChange = { conceptoGasto = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Concepto del gasto") }, singleLine = true
        )
        OutlinedTextField(
            value = montoGasto, onValueChange = { montoGasto = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Monto pagado (L)") }, singleLine = true
        )
        OutlinedTextField(
            value = pagadoPor, onValueChange = { pagadoPor = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Quién pagó") }, singleLine = true
        )
        OutlinedButton(onClick = {
            val calendario = Calendar.getInstance().apply { timeInMillis = fechaGasto }
            DatePickerDialog(
                contexto,
                { _, anio, mes, dia ->
                    fechaGasto = Calendar.getInstance().apply {
                        set(anio, mes, dia, 12, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                },
                calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH),
                calendario.get(Calendar.DAY_OF_MONTH)
            ).show()
        }) {
            Text("Fecha del gasto: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(fechaGasto))}")
        }
        Button(
            onClick = {
                onRegistrarGasto(conceptoGasto.trim(), montoGasto.trim(), pagadoPor.trim(), fechaGasto)
                conceptoGasto = ""
                montoGasto = ""
                pagadoPor = ""
            },
            enabled = !cargando && habilitado && conceptoGasto.isNotBlank() &&
                (montoGasto.toBigDecimalOrNull()?.signum() ?: 0) > 0 && pagadoPor.isNotBlank()
        ) { Text("Guardar gasto") }
    }
}

private fun conceptoInicialPorTipo(tipo: ActividadCaja.Tipo): String = when (tipo) {
    ActividadCaja.Tipo.COMIDA -> "Plato de comida"
    ActividadCaja.Tipo.RIFA -> "Número de rifa"
    ActividadCaja.Tipo.OTRA -> "Unidad"
}

private fun calcularTotalEstimado(precio: String, cantidad: String): Dinero? {
    val precioDecimal = precio.toBigDecimalOrNull() ?: return null
    if (precioDecimal.signum() < 0) return null
    val unidades = cantidad.toIntOrNull() ?: 0
    return Dinero.de(precioDecimal.toPlainString()).multiplicar(BigDecimal.valueOf(unidades.toLong()))
}

private fun validarPagoInicial(pagoInicial: String, totalEstimado: Dinero?): Boolean {
    if (pagoInicial.isBlank()) return true
    val pago = pagoInicial.toBigDecimalOrNull() ?: return false
    if (pago.signum() < 0 || totalEstimado == null) return false
    return !Dinero.de(pago.toPlainString()).restar(totalEstimado).esPositivo()
}
