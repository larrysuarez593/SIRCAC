package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.prestamos.modelo.TransicionesPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.VotoAprobacionPrestamo;
import com.larrysuarez.sirca.domain.prestamos.contratos.RepositorioPrestamos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;

/** Registra el voto del comité y aprueba el préstamo cuando se alcanza el quórum. */
public final class RegistrarVotoAprobacionUseCase {

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final CrearVotoAprobacionUseCase crearVoto;
    private final GestorSesion gestorSesion;

    /** Crea el flujo con los repositorios y las reglas de autenticación existentes. */
    public RegistrarVotoAprobacionUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            CrearVotoAprobacionUseCase crearVoto,
            GestorSesion gestorSesion
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.crearVoto = Objects.requireNonNull(crearVoto, "crearVoto no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
    }

    /**
     * Guarda el voto autenticado. El primer voto queda pendiente; el segundo o posterior
     * dentro del quórum cambia la solicitud a APROBADO en la misma escritura.
     */
    public synchronized Prestamo ejecutar(
            String prestamoId,
            Dinero montoPropuesto,
            long ahoraMonotonoMillis
    ) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }
        Objects.requireNonNull(montoPropuesto, "montoPropuesto no puede ser null");

        Prestamo solicitud = prestamos.obtenerPorId(prestamoId.trim())
                .orElseThrow(() -> new IllegalArgumentException("La solicitud no existe"));
        VotoAprobacionPrestamo voto = crearVoto.ejecutar(
                solicitud,
                montoPropuesto,
                ahoraMonotonoMillis
        );

        Optional<SesionAutenticada> sesion = gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (sesion.isEmpty() || !sesion.get().getSocioId().equals(voto.getMiembroId())) {
            throw new SecurityException("La sesión cambió antes de registrar el voto");
        }
        Socio votante = socios.obtenerPorId(voto.getMiembroId())
                .orElseThrow(() -> new SecurityException("El miembro del comité no está activo"));
        if (!votante.esActivo()
                || votante.getCargo() != voto.getCargo()
                || !votante.getNombreCaja().equalsIgnoreCase(solicitud.getNombreCaja())) {
            throw new SecurityException("El miembro debe estar activo en la misma caja del préstamo");
        }

        Prestamo conVoto = solicitud.conVoto(voto);
        Prestamo resultado = conVoto.getAprobaciones().size()
                >= PoliticaDeAcceso.APROBACIONES_REQUERIDAS
                ? TransicionesPrestamo.aprobar(conVoto, conVoto.getAprobaciones())
                : conVoto;
        prestamos.guardar(resultado);
        return resultado;
    }
}
