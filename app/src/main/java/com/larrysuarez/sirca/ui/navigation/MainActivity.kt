package com.larrysuarez.sirca.ui.navigation

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : MainActivityState() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        val prefs = getSharedPreferences("sirca_ultimo_acceso", MODE_PRIVATE)
        loginViewModel.inicializarUltimoAcceso(
            prefs.getString("ultimo_dni", "") ?: "",
            prefs.getString("ultima_caja", "") ?: ""
        )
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
        aplicacion.gestorSesion.cerrar()
        cerrarObservacionLiquidez()
        ejecutorConsultas.shutdownNow()
        super.onDestroy()
    }

}
