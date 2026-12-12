package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.core.di.AppContainer

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import com.larrysuarez.sirca.ui.reportes.ExportadorReportes
import com.larrysuarez.sirca.ui.reportes.ExportadorCsv
import com.larrysuarez.sirca.ui.reportes.GeneradorReciboPagoPdf
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.model.DatosCaja
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.security.Permiso
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso
import com.larrysuarez.sirca.data.local.RespaldoDatosManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.core.util.Dinero
import com.larrysuarez.sirca.ui.theme.SIRCATheme
import com.larrysuarez.sirca.ui.dashboard.PantallaPrincipal
import com.larrysuarez.sirca.ui.onboarding.PantallaRegistroCaja
import com.larrysuarez.sirca.ui.login.LoginScreen
import com.larrysuarez.sirca.ui.login.LoginViewModel
import androidx.activity.viewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class MainActivity : MainActivityState() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppNavigation() }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (nombreSocio != null
            && !aplicacion.gestorSesion.registrarActividad(SystemClock.elapsedRealtime())
        ) {
            cerrarSesion()
            mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
        }
    }

    override fun onDestroy() {
        actividadDestruida = true
        cerrarObservacionLiquidez()
        ejecutorConsultas.shutdownNow()
        super.onDestroy()
    }

}
