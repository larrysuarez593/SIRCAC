package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.prestamos.modelo.TransicionesPrestamo;
import com.larrysuarez.sirca.domain.prestamos.contratos.RepositorioPrestamos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;

/** Desembolsa un préstamo con permiso de custodia y registra el egreso contable. */
public final class DesembolsarPrestamoUseCase {

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final GestorSesion gestorSesion;

    public DesembolsarPrestamoUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            GestorSesion gestorSesion
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /** Cambia EN_PAPELEO a DESEMBOLSADO y registra el egreso en la misma transacción. */
    public synchronized Prestamo ejecutar(
            String prestamoId,
            long primerVencimientoMillis,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }
        if (ahoraEpochMillis <= 0L) {
            throw new IllegalArgumentException("La fecha del desembolso debe ser válida");
        }

        Optional<SesionAutenticada> sesion =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesion.isEmpty()) {
            throw new SecurityException("Se requiere una sesión autenticada para desembolsar");
        }
        Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                .orElseThrow(() -> new SecurityException("El custodio no existe o está inactivo"));
        if (!operador.esActivo() || !operador.puede(Permiso.DESEMBOLSAR)) {
            throw new SecurityException("El cargo actual no permite desembolsar préstamos");
        }

        Prestamo preparado = prestamos.obtenerPorId(prestamoId.trim())
                .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe"));
        if (!operador.getNombreCaja().equalsIgnoreCase(preparado.getNombreCaja())) {
            throw new SecurityException("El préstamo pertenece a otra caja rural");
        }
        if (operador.getId().equals(preparado.getSocioId())) {
            throw new SecurityException("No puedes desembolsar tu propio préstamo");
        }

        Prestamo desembolsado = TransicionesPrestamo.desembolsar(
                preparado,
                primerVencimientoMillis
        );
        MovimientoCaja egreso = MovimientoCaja.desembolso(
                desembolsado.getSocioId(),
                desembolsado.getNombreCaja(),
                desembolsado.getMontoBase(),
                desembolsado.getId(),
                operador.getId(),
                ahoraEpochMillis
        );
        prestamos.guardarDesembolso(desembolsado, egreso);
        return desembolsado;
    }
}
