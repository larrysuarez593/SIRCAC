package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.prestamos.contratos.RepositorioPrestamos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Registra solicitudes usando la sesión y los perfiles confiables de la caja. */
public final class SolicitarPrestamoUseCase {

    /** Tope razonable del plazo; ajústalo al reglamento de la caja. */
    public static final int PLAZO_MAXIMO_MESES = 60;

    private final RepositorioSocios socios;
    private final RepositorioPrestamos prestamos;
    private final GestorSesion gestorSesion;

    /** Crea el caso de uso con repositorios locales y el gestor de sesiones. */
    public SolicitarPrestamoUseCase(
            RepositorioSocios socios,
            RepositorioPrestamos prestamos,
            GestorSesion gestorSesion
    ) {
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /**
     * Registra una solicitud si el operador tiene permiso y el titular está activo
     * en la misma caja. Las consultas y la escritura deben ejecutarse fuera del hilo UI.
     */
    public Prestamo ejecutar(
            String titularId,
            Dinero montoSolicitado,
            int plazoMeses,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        String idTitular = validarId(titularId);
        Objects.requireNonNull(montoSolicitado, "montoSolicitado no puede ser null");
        if (!montoSolicitado.esPositivo()) {
            throw new IllegalArgumentException("El monto solicitado debe ser mayor que cero");
        }
        if (plazoMeses <= 0 || plazoMeses > PLAZO_MAXIMO_MESES) {
            throw new IllegalArgumentException(
                    "El plazo debe estar entre 1 y " + PLAZO_MAXIMO_MESES + " meses");
        }
        if (ahoraEpochMillis <= 0L) {
            throw new IllegalArgumentException("La fecha de solicitud debe ser válida");
        }

        Optional<SesionAutenticada> sesion =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesion.isEmpty()) {
            throw new SecurityException("Se requiere una sesión autenticada para solicitar un préstamo");
        }

        Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                .orElseThrow(() -> new SecurityException("El operador no existe o está inactivo"));
        if (!operador.esActivo() || !operador.puede(Permiso.GESTIONAR_PRESTAMOS)) {
            throw new SecurityException("El cargo actual no permite gestionar préstamos");
        }

        Socio titular = socios.obtenerPorId(idTitular)
                .orElseThrow(() -> new IllegalArgumentException("El socio titular no existe o está inactivo"));
        if (!titular.esActivo()) {
            throw new IllegalArgumentException("El socio titular no está activo");
        }
        if (!operador.getNombreCaja().equalsIgnoreCase(titular.getNombreCaja())) {
            throw new SecurityException("El titular debe pertenecer a la misma caja que el operador");
        }

        Prestamo solicitud = Prestamo.solicitar(
                UUID.randomUUID().toString(),
                titular.getId(),
                titular.getNombreCaja(),
                montoSolicitado,
                plazoMeses,
                ahoraEpochMillis
        );
        prestamos.guardar(solicitud);
        return solicitud;
    }

    private static String validarId(String titularId) {
        if (titularId == null || titularId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del titular no puede estar vacío");
        }
        return titularId.trim();
    }
}
