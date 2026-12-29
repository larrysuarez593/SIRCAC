package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo

/** Resultado temporal de la consulta de las secciones visibles para una sesión. */
internal class DatosCajaEnCarga {
    var historial = emptyList<MovimientoCaja>()
    var saldoCartera: String? = null
    var siguienteFecha: Long? = null
    var errorProximo = false
    var prestamos = emptyList<Prestamo>()
    var errorPrestamosLocal = false
    var puedeSolicitar = false
    var puedeAprobar = false
    var puedeValidar = false
    var puedeDesembolsar = false
    var saldoDeCustodia: String? = null
    var enTransito: String? = null
    var historialCustodia = emptyList<TransferenciaEfectivo>()
    var custodios = emptyList<Pair<String, String>>()
    var nombresCustodiosCaja = emptyMap<String, String>()
    var aperturaRegistrada = false
    var errorCustodiaLocal = false
    var puedeArqueo = false
    var arqueosRecientes = emptyList<ArqueoCaja>()
    var nombresOperadores = emptyMap<String, String>()
    var errorArqueosLocal = false
    var puedeGestion = false
    var puedeAhorro = false
    var puedeActividades = false
    var actividades = emptyList<ActividadCaja>()
    var resumenes = emptyList<ResumenActividad>()
    var grupos = emptyList<GrupoTurno>()
    var configRotacion = ConfiguracionRotacion(0L, false)
    var errorActividadesLocal = false
    var puedeRespaldar = false
    var miembrosCaja = emptyList<Socio>()
    var cargosPermitidos = emptyList<Cargo>()
    var errorSociosLocal = false
    var aportesRecientes = emptyList<Aporte>()
    var totalAportes: String? = null
    var errorAportesLocal = false
    var solicitudesPorAprobar = emptyList<Prestamo>()
    var errorSolicitudes = false
    var prestamosAprobados = emptyList<Prestamo>()
    var errorExpedientes = false
    var prestamosListosParaDesembolso = emptyList<Prestamo>()
    var errorDesembolsos = false
    var prestamosDesembolsados = emptyList<Prestamo>()
    var errorPagos = false
    var nombresSocios = emptyMap<String, String>()
    val errores = mutableListOf<String>()
}
