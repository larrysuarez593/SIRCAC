package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.caja.ui.acciones.cerrarObservacionLiquidez

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import com.larrysuarez.sirca.acceso.seguridad.AlmacenUltimoAccesoCifrado
import com.larrysuarez.sirca.acceso.ui.acciones.cerrarSesion

class MainActivity : MainActivityState() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        val ultimoAcceso = AlmacenUltimoAccesoCifrado(this)
        loginViewModel.inicializarUltimoAcceso(
            ultimoAcceso.leerUltimoDni(),
            ultimoAcceso.leerUltimaCaja()
        )
        enableEdgeToEdge()
        setContent { AppNavigation() }
    }

    override fun onResume() {
        super.onResume()
        if (accesoRemoto && !authSupabase.activa()) {
            cerrarSesion()
            modoRegistro = false
            mensaje = "La sesión remota venció. Ingresa de nuevo."
        }
        if (nombreSocio != null
            && aplicacion.gestorSesion.obtenerSesionActiva(SystemClock.elapsedRealtime()).isEmpty
        ) {
            cerrarSesion()
            mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
        }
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
