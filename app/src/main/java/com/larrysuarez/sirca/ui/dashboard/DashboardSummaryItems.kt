package com.larrysuarez.sirca.ui.dashboard

import com.larrysuarez.sirca.ui.dashboard.activities.PantallaActividades
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaGestionSocios
import com.larrysuarez.sirca.ui.dashboard.components.*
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
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import com.larrysuarez.sirca.ui.theme.CristalBorde
import androidx.compose.foundation.lazy.LazyListScope

internal fun LazyListScope.dashboardSummaryItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal
) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CristalBorde)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hola, ${state.nombreSocio}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            state.nombreCaja,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = actions.onCerrarSesion) {
                        Text("Salir")
                    }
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
                    if (state.saldoCaja == null) {
                        if (state.error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L ${state.saldoCaja}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && state.puedeCustodiar) {
            item {
                TarjetaCustodiaEfectivo(
                    socioId = state.socioIdActivo.orEmpty(),
                    tieneSaldoApertura = state.tieneSaldoApertura,
                    saldo = state.saldoCustodia,
                    enTransito = state.efectivoEnTransito,
                    transferencias = state.transferenciasCustodia,
                    nombres = state.nombresCustodios,
                    custodios = state.custodiosActivos,
                    mensaje = state.mensajeCustodia,
                    error = state.errorCustodia,
                    procesando = state.procesandoCustodia,
                    onEnviar = actions.onIniciarTransferencia,
                    onRegistrarApertura = actions.onRegistrarSaldoApertura,
                    onConfirmar = actions.onConfirmarTransferencia,
                    onCancelar = actions.onCancelarTransferencia
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.CAJA && state.puedeRegistrarArqueo) {
            item {
                TarjetaArqueoCaja(
                    arqueos = state.arqueosCaja,
                    nombresOperadores = state.nombresOperadoresArqueo,
                    cargando = state.cargandoArqueos,
                    procesando = state.procesandoArqueo,
                    mensaje = state.mensajeArqueo,
                    error = state.errorArqueo,
                    onRealizar = actions.onRealizarArqueo
                )
            }
        }

        if (destinoSeleccionado == DestinoPrincipal.GESTION && state.puedeGestionarSocios) {
            item {
                TarjetaGestionSocios(
                    socioIdActual = state.socioIdActivo.orEmpty(),
                    socios = state.sociosCaja,
                    cargosAsignables = state.cargosAsignables,
                    cargando = state.cargandoSociosCaja,
                    procesando = state.procesandoSocio,
                    mensaje = state.mensajeGestionSocios,
                    error = state.errorGestionSocios,
                    onRegistrar = actions.onRegistrarSocio,
                    onCambiarCargo = actions.onCambiarCargoSocio,
                    onCambiarEstado = actions.onCambiarEstadoSocio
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
                    if (state.cargandoProximoVencimiento) {
                        CircularProgressIndicator()
                    } else if (state.errorProximoVencimiento) {
                        Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else if (state.proximoVencimiento == null) {
                        Text("No hay cuotas pendientes.", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        val fecha = DateFormat.getDateInstance(DateFormat.MEDIUM)
                            .format(Date(state.proximoVencimiento))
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
                    if (state.carteraActiva == null) {
                        if (state.error == null) CircularProgressIndicator()
                        else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(
                            "L ${state.carteraActiva}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }


}
