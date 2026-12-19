package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.ui.dashboard.components.AvatarMenu

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(
    state: DashboardUiState,
    actions: DashboardActions,
    modifier: Modifier = Modifier
) {
    var destinoSeleccionado by remember(
        state.puedeGestionarSocios, state.puedeRespaldarDatos, state.puedeRegistrarAhorros,
        state.puedeGestionarActividades
    ) {
        mutableStateOf(DestinoPrincipal.INICIO)
    }
    val destinos = buildList {
        add(DestinoPrincipal.INICIO)
        add(DestinoPrincipal.CREDITOS)
        if (state.puedeRegistrarAhorros) add(DestinoPrincipal.AHORROS)
        if (state.puedeGestionarActividades) add(DestinoPrincipal.ACTIVIDADES)
        add(DestinoPrincipal.CAJA)
        if (state.puedeGestionarSocios || state.puedeRespaldarDatos) add(DestinoPrincipal.GESTION)
    }
    var subpantallaCreditos by remember { mutableStateOf<SubpantallaCreditos?>(null) }
    var saldoOculto by rememberSaveable { mutableStateOf(false) }
    val inicio = AccionesInicio(
        saldoOculto = saldoOculto,
        onAlternarSaldo = { saldoOculto = !saldoOculto },
        onIrADestino = { subpantallaCreditos = null; destinoSeleccionado = it },
        onIrASubpantalla = { destinoSeleccionado = DestinoPrincipal.CREDITOS; subpantallaCreditos = it }
    )
    Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
        navigationIcon = {
            if (destinoSeleccionado == DestinoPrincipal.CREDITOS && subpantallaCreditos != null) {
                TextButton(onClick = { subpantallaCreditos = null }) {
                    Text(
                        text = "← Volver",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        title = {
            Column {
                Text(
                    text = if (destinoSeleccionado == DestinoPrincipal.CREDITOS && subpantallaCreditos != null) {
                        subpantallaCreditos!!.titulo
                    } else {
                        "Bienvenido, ${state.nombreSocio}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = state.nombreCaja,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        },
        actions = {
            AvatarMenu(
                nombre = state.nombreSocio,
                caja = state.nombreCaja,
                onCerrarSesion = actions.onCerrarSesion
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        dashboardSummaryItems(state, actions, destinoSeleccionado, inicio)
        dashboardCreditItems(
            state = state,
            actions = actions,
            destinoSeleccionado = destinoSeleccionado,
            subpantallaCreditos = subpantallaCreditos,
            onSeleccionarSubpantalla = { subpantallaCreditos = it }
        )
        dashboardSupportItems(state, actions, destinoSeleccionado)
    }
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        destinos.forEach { destino ->
            NavigationBarItem(
                selected = destinoSeleccionado == destino,
                onClick = { subpantallaCreditos = null; destinoSeleccionado = destino },
                icon = { Icon(imageVector = destino.icono, contentDescription = destino.etiqueta) },
                label = { Text(destino.etiqueta) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
    }
}

