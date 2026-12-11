package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.finanzas.DevengoMora;
import com.larrysuarez.sirca.domain.finanzas.ImputadorPago;
import com.larrysuarez.sirca.domain.finanzas.ResultadoPago;
import com.larrysuarez.sirca.domain.security.GestorSesion;
import com.larrysuarez.sirca.domain.security.Permiso;
import com.larrysuarez.sirca.domain.security.SesionAutenticada;

import java.util.Objects;
import java.util.Optional;

/** Cobra una cuota, distribuye el pago y registra el ingreso en caja atómicamente. */
public final class RegistrarPagoPrestamoUseCase {

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final GestorSesion gestorSesion;
    private final DevengoMora devengoMora;
    private final ImputadorPago imputador;

    public RegistrarPagoPrestamoUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            GestorSesion gestorSesion,
            DevengoMora devengoMora,
            ImputadorPago imputador
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
        this.devengoMora = Objects.requireNonNull(devengoMora, "devengoMora no puede ser null");
        this.imputador = Objects.requireNonNull(imputador, "imputador no puede ser null");
    }

    /** Registra un pago de Tesorería, sin aceptar importes que excedan la deuda actual. */
    public synchronized ResultadoPago ejecutar(
            String prestamoId,
            Dinero montoRecibido,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        if (prestamoId == null || prestamoId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
        }
        Objects.requireNonNull(montoRecibido, "montoRecibido no puede ser null");
        if (!montoRecibido.esPositivo() || ahoraEpochMillis <= 0L) {
            throw new IllegalArgumentException("El pago y su fecha deben ser válidos");
        }
        Optional<SesionAutenticada> sesion =
                gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
        if (!sesion.isPresent()) {
            throw new SecurityException("Se requiere una sesión autenticada para registrar pagos");
        }
        Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                .orElseThrow(() -> new SecurityException("El tesorero no existe o está inactivo"));
        if (!operador.esActivo() || !operador.puede(Permiso.DESEMBOLSAR)) {
            throw new SecurityException("El cargo actual no permite cobrar cuotas");
        }

        Prestamo prestamo = prestamos.obtenerPorId(prestamoId.trim())
                .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe"));
        if (!operador.getNombreCaja().equalsIgnoreCase(prestamo.getNombreCaja())) {
            throw new SecurityException("El préstamo pertenece a otra caja rural");
        }
        Prestamo devengado = devengoMora.devengar(prestamo, ahoraEpochMillis, true);
        ResultadoPago resultado = imputador.imputar(devengado, montoRecibido);
        if (resultado.getImputacion().getNoAplicado().esPositivo()) {
            throw new IllegalArgumentException("El pago supera la deuda pendiente");
        }

        MovimientoCaja ingreso = MovimientoCaja.pagoCuota(
                prestamo.getSocioId(),
                prestamo.getNombreCaja(),
                montoRecibido,
                prestamo.getId(),
                operador.getId(),
                ahoraEpochMillis
        );
        prestamos.guardarPago(resultado.getPrestamo(), ingreso);
        return resultado;
    }
}
