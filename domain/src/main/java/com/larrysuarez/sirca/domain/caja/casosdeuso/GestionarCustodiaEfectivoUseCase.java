package com.larrysuarez.sirca.domain.caja.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioCustodiaEfectivo;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Objects;

/** Aplica sesión, permisos y pertenencia a caja antes de cambiar una custodia. */
public final class GestionarCustodiaEfectivoUseCase {
    private final RepositorioCustodiaEfectivo custodia;
    private final RepositorioSocios socios;
    private final GestorSesion sesion;

    public GestionarCustodiaEfectivoUseCase(RepositorioCustodiaEfectivo custodia,
                                           RepositorioSocios socios, GestorSesion sesion) {
        this.custodia = Objects.requireNonNull(custodia);
        this.socios = Objects.requireNonNull(socios);
        this.sesion = Objects.requireNonNull(sesion);
    }

    public TransferenciaEfectivo iniciar(String destinatarioId, Dinero monto,
                                        long ahoraEpochMillis, long ahoraMonotonoMillis) {
        Socio remitente = actor(ahoraMonotonoMillis);
        Socio destinatario = socios.obtenerPorId(texto(destinatarioId))
                .orElseThrow(() -> new SecurityException("El custodio destinatario no está activo"));
        if (!destinatario.puede(Permiso.CUSTODIAR_EFECTIVO)
                || !remitente.getNombreCaja().equalsIgnoreCase(destinatario.getNombreCaja())) {
            throw new SecurityException("El destinatario debe ser un custodio activo de la misma caja");
        }
        TransferenciaEfectivo transferencia = TransferenciaEfectivo.pendiente(
                remitente.getNombreCaja(), remitente.getId(), destinatario.getId(), monto, ahoraEpochMillis);
        custodia.iniciar(transferencia);
        return transferencia;
    }

    public void registrarSaldoApertura(Dinero monto, long ahoraEpochMillis, long ahoraMonotonoMillis) {
        Socio custodio = actor(ahoraMonotonoMillis);
        if (monto == null || monto.esNegativo()) {
            throw new IllegalArgumentException("El saldo inicial no puede ser negativo");
        }
        custodia.registrarSaldoApertura(custodio.getNombreCaja(), custodio.getId(), monto, ahoraEpochMillis);
    }

    public TransferenciaEfectivo confirmar(String transferenciaId, long ahoraEpochMillis,
                                           long ahoraMonotonoMillis) {
        Socio receptor = actor(ahoraMonotonoMillis);
        return custodia.confirmarRecepcion(texto(transferenciaId), receptor.getId(), ahoraEpochMillis);
    }

    public TransferenciaEfectivo cancelar(String transferenciaId, long ahoraEpochMillis,
                                          long ahoraMonotonoMillis) {
        Socio remitente = actor(ahoraMonotonoMillis);
        return custodia.cancelar(texto(transferenciaId), remitente.getId(), ahoraEpochMillis);
    }

    private Socio actor(long ahoraMonotonoMillis) {
        SesionAutenticada actual = sesion.obtenerSesionActiva(ahoraMonotonoMillis)
                .orElseThrow(() -> new SecurityException("Se requiere una sesión autenticada"));
        Socio socio = socios.obtenerPorId(actual.getSocioId())
                .orElseThrow(() -> new SecurityException("El custodio no existe o está inactivo"));
        if (!socio.puede(Permiso.CUSTODIAR_EFECTIVO)) {
            throw new SecurityException("El cargo actual no puede custodiar efectivo");
        }
        return socio;
    }

    private static String texto(String valor) {
        if (valor == null || valor.trim().isEmpty()) throw new IllegalArgumentException("El dato es obligatorio");
        return valor.trim();
    }
}
