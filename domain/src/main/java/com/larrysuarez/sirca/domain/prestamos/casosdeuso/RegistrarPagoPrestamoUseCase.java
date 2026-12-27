package com.larrysuarez.sirca.domain.prestamos.casosdeuso;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.prestamos.reglas.DevengoMora;
import com.larrysuarez.sirca.domain.prestamos.reglas.ImputadorPago;
import com.larrysuarez.sirca.domain.prestamos.reglas.ResultadoPago;
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.prestamos.contratos.RepositorioPrestamos;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarPinUseCase;
import com.larrysuarez.sirca.domain.acceso.seguridad.GestorSesion;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.ResultadoAutenticacionPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.SesionAutenticada;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** Cobra una cuota, distribuye el pago y registra el ingreso en caja atómicamente. */
public final class RegistrarPagoPrestamoUseCase {

    /** Pago mínimo que exige confirmar nuevamente el PIN del custodio activo. */
    public static final Dinero PIN_PAGO_MINIMO = Dinero.de("5000.00");

    private final RepositorioPrestamos prestamos;
    private final RepositorioSocios socios;
    private final GestorSesion gestorSesion;
    private final AutenticarPinUseCase autenticarPin;
    private final DevengoMora devengoMora;
    private final ImputadorPago imputador;

    public RegistrarPagoPrestamoUseCase(
            RepositorioPrestamos prestamos,
            RepositorioSocios socios,
            GestorSesion gestorSesion,
            AutenticarPinUseCase autenticarPin,
            DevengoMora devengoMora,
            ImputadorPago imputador
    ) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos no puede ser null");
        this.socios = Objects.requireNonNull(socios, "socios no puede ser null");
        this.gestorSesion = Objects.requireNonNull(gestorSesion, "gestorSesion no puede ser null");
        this.autenticarPin = Objects.requireNonNull(autenticarPin, "autenticarPin no puede ser null");
        this.devengoMora = Objects.requireNonNull(devengoMora, "devengoMora no puede ser null");
        this.imputador = Objects.requireNonNull(imputador, "imputador no puede ser null");
    }

    /** Registra un pago recibido por el custodio, sin aceptar importes que excedan la deuda. */
    public synchronized ResultadoPago ejecutar(
            String prestamoId,
            Dinero montoRecibido,
            char[] pinConfirmacion,
            long ahoraEpochMillis,
            long ahoraMonotonoMillis
    ) {
        try {
            if (prestamoId == null || prestamoId.trim().isEmpty()) {
                throw new IllegalArgumentException("El identificador del préstamo no puede estar vacío");
            }
            Objects.requireNonNull(montoRecibido, "montoRecibido no puede ser null");
            if (!montoRecibido.esPositivo() || ahoraEpochMillis <= 0L) {
                throw new IllegalArgumentException("El pago y su fecha deben ser válidos");
            }
            Optional<SesionAutenticada> sesion =
                    gestorSesion.obtenerSesionActiva(ahoraMonotonoMillis);
            if (sesion.isEmpty()) {
                throw new SecurityException("Se requiere una sesión autenticada para registrar pagos");
            }
            Socio operador = socios.obtenerPorId(sesion.get().getSocioId())
                    .orElseThrow(() -> new SecurityException("El custodio no existe o está inactivo"));
            if (!operador.esActivo() || !operador.puede(Permiso.CUSTODIAR_EFECTIVO)) {
                throw new SecurityException("El cargo actual no permite cobrar cuotas");
            }

            Prestamo prestamo = prestamos.obtenerPorId(prestamoId.trim())
                    .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe"));
            if (!operador.getNombreCaja().equalsIgnoreCase(prestamo.getNombreCaja())) {
                throw new SecurityException("El préstamo pertenece a otra caja rural");
            }
            if (requiereConfirmacionPin(montoRecibido)) {
                if (pinConfirmacion == null || pinConfirmacion.length == 0) {
                    throw new SecurityException("Se requiere el PIN para confirmar este pago");
                }
                ResultadoAutenticacionPin resultadoPin = autenticarPin.ejecutar(
                        operador.getId(),
                        pinConfirmacion,
                        ahoraEpochMillis
                );
                if (resultadoPin.getTipo() != ResultadoAutenticacionPin.Tipo.AUTENTICADO) {
                    throw new SecurityException("El PIN de confirmación no fue aceptado");
                }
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
        } finally {
            if (pinConfirmacion != null) {
                Arrays.fill(pinConfirmacion, '\0');
            }
        }
    }

    private static boolean requiereConfirmacionPin(Dinero monto) {
        return monto.minimo(PIN_PAGO_MINIMO).equals(PIN_PAGO_MINIMO);
    }
}
