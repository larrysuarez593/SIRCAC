package com.larrysuarez.sirca.ui.navigation

internal fun MainActivity.aplicarDatosCaja(caja: String, socioId: String, datos: DatosCajaEnCarga) {
    if (actividadDestruida || nombreCaja != caja || socioIdActivo != socioId) return
    aplicarDatosFinancieros(datos)
    aplicarPermisosYSocios(datos)
    aplicarDatosActividades(datos)
    aplicarDatosAportes(datos)
    aplicarDatosArqueos(datos)
    aplicarDatosPrestamos(datos)
    aplicarDatosCustodia(datos)
    if (errorLiquidez) datos.errores.add("No se pudo actualizar la información de caja.")
    errorCaja = datos.errores.takeIf { it.isNotEmpty() }?.joinToString(" ")
}

private fun MainActivity.aplicarDatosFinancieros(datos: DatosCajaEnCarga) {
    movimientos = datos.historial
    carteraActiva = datos.saldoCartera
    proximoVencimiento = datos.siguienteFecha
    cargandoProximoVencimiento = false
    errorProximoVencimiento = datos.errorProximo
    prestamosSocio = datos.prestamos
    cargandoPrestamos = false
    errorPrestamos = datos.errorPrestamosLocal
}

private fun MainActivity.aplicarPermisosYSocios(datos: DatosCajaEnCarga) {
    puedeSolicitarPrestamo = datos.puedeSolicitar
    puedeAprobarPrestamos = datos.puedeAprobar
    puedeValidarExpedientes = datos.puedeValidar
    puedeDesembolsarPrestamos = datos.puedeDesembolsar
    puedeCustodiar = datos.puedeDesembolsar
    puedeRegistrarArqueo = datos.puedeArqueo
    puedeGestionarSocios = datos.puedeGestion
    puedeRegistrarAhorros = datos.puedeAhorro
    puedeGestionarActividades = datos.puedeActividades
    puedeRespaldarDatos = datos.puedeRespaldar
    sociosCaja = datos.miembrosCaja
    cargosAsignables = datos.cargosPermitidos
    cargandoSociosCaja = false
    if (datos.errorSociosLocal && !procesandoSocio) {
        mensajeGestionSocios = "No se pudo cargar el catálogo de socios."
        errorGestionSocios = true
    }
}

private fun MainActivity.aplicarDatosActividades(datos: DatosCajaEnCarga) {
    actividadesCaja = datos.actividades
    resumenesActividad = datos.resumenes
    gruposTurno = datos.grupos
    configuracionRotacion = datos.configRotacion
    cargandoActividades = false
    if (datos.errorActividadesLocal && !procesandoActividad) {
        mensajeActividad = "No se pudieron cargar las actividades."
        errorActividad = true
    }
}

private fun MainActivity.aplicarDatosAportes(datos: DatosCajaEnCarga) {
    aportesCaja = datos.aportesRecientes
    totalAportesCaja = datos.totalAportes
    cargandoAportes = false
    if (datos.errorAportesLocal && !procesandoAporte) {
        mensajeAporte = "No se pudo cargar el historial de ahorros."
        errorAporte = true
    }
}

private fun MainActivity.aplicarDatosArqueos(datos: DatosCajaEnCarga) {
    arqueosCaja = datos.arqueosRecientes
    nombresOperadoresArqueo = datos.nombresOperadores
    cargandoArqueos = false
    if (datos.errorArqueosLocal && !procesandoArqueo) {
        mensajeArqueo = "No se pudo cargar el historial de arqueos."
        errorArqueo = true
    }
}

private fun MainActivity.aplicarDatosPrestamos(datos: DatosCajaEnCarga) {
    solicitudesPendientes = datos.solicitudesPorAprobar
    nombresSociosPorPrestamo = datos.nombresSocios
    cargandoSolicitudesPendientes = false
    errorSolicitudesPendientes = datos.errorSolicitudes
    expedientesAprobados = datos.prestamosAprobados
    cargandoExpedientesAprobados = false
    errorExpedientesAprobados = datos.errorExpedientes
    prestamosEnPapeleo = datos.prestamosListosParaDesembolso
    cargandoPrestamosEnPapeleo = false
    errorPrestamosEnPapeleo = datos.errorDesembolsos
    prestamosParaCobro = datos.prestamosDesembolsados
    cargandoPrestamosParaCobro = false
    errorPrestamosParaCobro = datos.errorPagos
}

private fun MainActivity.aplicarDatosCustodia(datos: DatosCajaEnCarga) {
    saldoCustodia = datos.saldoDeCustodia
    efectivoEnTransito = datos.enTransito
    transferenciasCustodia = datos.historialCustodia
    custodiosActivos = datos.custodios
    tieneSaldoApertura = datos.puedeDesembolsar && datos.aperturaRegistrada
    nombresCustodios = datos.nombresCustodiosCaja
    if (datos.errorCustodiaLocal) {
        mensajeCustodia = "No se pudo consultar el saldo de custodia."
        errorCustodia = true
    } else if (!procesandoCustodia) {
        errorCustodia = false
    }
}
