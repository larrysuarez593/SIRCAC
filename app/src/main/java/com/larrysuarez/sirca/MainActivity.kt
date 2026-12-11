package com.larrysuarez.sirca

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import com.larrysuarez.sirca.ui.theme.SIRCATheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var nombreSocio by mutableStateOf<String?>(null)
    private var nombreCaja by mutableStateOf<String?>(null)
    private var cargando by mutableStateOf(false)
    private var mensaje by mutableStateOf<String?>(null)

    private val aplicacion: SIRCAApplication
        get() = application as SIRCAApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SIRCATheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val socio = nombreSocio
                    val caja = nombreCaja
                    if (socio != null && caja != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Bienvenido, $socio", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(8.dp))
                            Text(caja, style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(24.dp))
                            Button(onClick = ::cerrarSesion) {
                                Text("Cerrar sesión")
                            }
                        }
                    } else {
                        PantallaLogin(
                            cargando = cargando,
                            mensaje = mensaje,
                            modifier = Modifier.padding(innerPadding),
                            onIngresar = ::iniciarSesion
                        )
                    }
                }
            }
        }
    }

    private fun iniciarSesion(dni: String, caja: String, pin: CharArray) {
        if (cargando) {
            pin.fill('\u0000')
            return
        }
        cargando = true
        mensaje = null
        lifecycleScope.launch {
            val resultado = try {
                withContext(Dispatchers.IO) {
                    aplicacion.autenticarSocioUseCase.ejecutar(
                        dni,
                        caja,
                        pin,
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
            } catch (error: RuntimeException) {
                pin.fill('\u0000')
                null
            }
            cargando = false
            if (resultado == null) {
                mensaje = "No se pudo completar el acceso. Intenta de nuevo."
                return@launch
            }
            when (resultado.tipo) {
                AutenticarSocioUseCase.TipoResultado.AUTENTICADO -> {
                    nombreSocio = resultado.nombreSocio
                    nombreCaja = resultado.nombreCaja
                }
                AutenticarSocioUseCase.TipoResultado.BLOQUEADO -> {
                    val segundos = (resultado.esperaRestanteMillis + 999L) / 1000L
                    mensaje = "Demasiados intentos. Intenta de nuevo en $segundos s."
                }
                AutenticarSocioUseCase.TipoResultado.CREDENCIALES_INVALIDAS -> {
                    mensaje = "No se pudo iniciar sesión. Revisa el documento, la caja y el PIN."
                }
            }
        }
    }

    private fun cerrarSesion() {
        aplicacion.gestorSesion.cerrar()
        nombreSocio = null
        nombreCaja = null
        mensaje = null
    }
}
