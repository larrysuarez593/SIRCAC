package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso

internal fun MainActivity.cargarPermisosCaja(socioId: String, datos: DatosCajaEnCarga) {
    try {
        val cargo = aplicacion.repositorioSocios.obtenerCargoActivo(socioId).orElse(null)
        datos.puedeSolicitar = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_PRESTAMOS)
        datos.puedeAprobar = PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)
        datos.puedeValidar = PoliticaDeAcceso.puede(cargo, Permiso.VALIDAR_EXPEDIENTE)
        datos.puedeDesembolsar = PoliticaDeAcceso.puede(cargo, Permiso.CUSTODIAR_EFECTIVO)
        datos.puedeArqueo = PoliticaDeAcceso.puede(cargo, Permiso.VER_REPORTES)
        datos.puedeGestion = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_SOCIOS)
        datos.puedeAhorro = PoliticaDeAcceso.puede(cargo, Permiso.REGISTRAR_AHORROS)
        datos.puedeActividades = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_ACTIVIDADES)
        datos.puedeRespaldar = PoliticaDeAcceso.puede(cargo, Permiso.RESPALDAR_DATOS)
        if (datos.puedeGestion && cargo != null) {
            datos.cargosPermitidos = Cargo.entries.filter { PoliticaDeAcceso.puedeAsignarCargo(cargo, it) }
        }
    } catch (_: RuntimeException) {
        datos.desactivarPermisosTrasError()
        datos.errores.add("No se pudieron verificar tus permisos.")
    }
}

private fun DatosCajaEnCarga.desactivarPermisosTrasError() {
    puedeSolicitar = false
    puedeAprobar = false
    puedeValidar = false
    puedeDesembolsar = false
    puedeAhorro = false
    puedeActividades = false
    puedeRespaldar = false
}
