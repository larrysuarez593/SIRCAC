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

/** Autoriza y persiste el paso de un préstamo aprobado a preparación de expediente. */
public final class PasarPrestamoAPapeleoUseCase {

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final GestorSesion gestorSesion;

    /** Crea el caso de uso con los repositorios y la sesión de la aplicación. */
    public PasarPrestamoAPapeleoUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            GestorSesion gestorSesion
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /** Cambia APROBADO a EN_PAPELEO solo para un directivo activo autorizado en la misma caja. */
    public synchronized Prestamo ejecutar(String prestamoId, long ahoraMonotonoMillis) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }

        Optional<SesionAutenticada> sesion =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesion.isEmpty()) {
            throw new SecurityException("Se requiere una sesión autenticada para validar el expediente");
        }
        Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                .orElseThrow(() -> new SecurityException("El operador no existe o está inactivo"));
        if (!operador.esActivo() || !operador.puede(Permiso.VALIDAR_EXPEDIENTE)) {
            throw new SecurityException("El cargo actual no permite validar expedientes de préstamo");
        }

        Prestamo prestamo = prestamos.obtenerPorId(prestamoId.trim())
                .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe"));
        if (!operador.getNombreCaja().equalsIgnoreCase(prestamo.getNombreCaja())) {
            throw new SecurityException("El préstamo pertenece a otra caja rural");
        }

        Prestamo enPapeleo = TransicionesPrestamo.pasarAPapeleo(prestamo);
        prestamos.guardar(enPapeleo);
        return enPapeleo;
    }
}
