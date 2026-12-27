package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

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

/** Rechaza una solicitud o anula una aprobación antes de iniciar papeleo. */
public final class RechazarPrestamoUseCase {

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final GestorSesion gestorSesion;

    public RechazarPrestamoUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            GestorSesion gestorSesion
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /** Rechaza SOLICITADO o APROBADO con VALIDAR_EXPEDIENTE en la misma caja. */
    public synchronized Prestamo ejecutar(String prestamoId, long ahoraMonotonoMillis) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }
        Optional<SesionAutenticada> sesion =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesion.isEmpty()) {
            throw new SecurityException("Se requiere una sesión autenticada para anular el expediente");
        }
        Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                .orElseThrow(() -> new SecurityException("El operador no existe o está inactivo"));
        if (!operador.esActivo() || !operador.puede(Permiso.VALIDAR_EXPEDIENTE)) {
            throw new SecurityException("El cargo actual no permite anular expedientes de préstamo");
        }

        Prestamo prestamo = prestamos.obtenerPorId(prestamoId.trim())
                .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe"));
        if (!operador.getNombreCaja().equalsIgnoreCase(prestamo.getNombreCaja())) {
            throw new SecurityException("El préstamo pertenece a otra caja rural");
        }

        Prestamo rechazado = TransicionesPrestamo.rechazar(prestamo);
        prestamos.guardar(rechazado);
        return rechazado;
    }
}
