package com.larrysuarez.sirca.data.local;

import androidx.room.InvalidationTracker;

import com.larrysuarez.sirca.core.util.Dinero;
import com.larrysuarez.sirca.domain.model.MovimientoCaja;
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/** Lee ingresos y egresos persistidos en la base cifrada. */
public final class RepositorioMovimientosCajaRoom implements RepositorioMovimientosCaja {

    private static final int LIMITE_MAXIMO = 200;
    private final AppDatabase baseDatos;
    private final MovimientoCajaDao dao;

    public RepositorioMovimientosCajaRoom(AppDatabase baseDatos) {
        if (baseDatos == null) {
            throw new IllegalArgumentException("baseDatos no puede ser null");
        }
        this.baseDatos = baseDatos;
        this.dao = baseDatos.movimientoCajaDao();
    }

    @Override
    public List<MovimientoCaja> listarPorCaja(String nombreCaja, int limite) {
        return convertir(dao.listarPorCaja(validarTexto(nombreCaja, "nombreCaja"), validarLimite(limite)));
    }

    @Override
    public List<MovimientoCaja> listarPorPrestamo(String prestamoId, int limite) {
        return convertir(dao.listarPorPrestamo(validarTexto(prestamoId, "prestamoId"), validarLimite(limite)));
    }

    @Override
    public Dinero calcularLiquidezCaja(String nombreCaja) {
        String caja = validarTexto(nombreCaja, "nombreCaja");
        Long aperturaInicial = baseDatos.aperturaCustodiaDao().obtenerPrimeraFecha(caja);
        List<String> montos = aperturaInicial == null
                ? dao.listarMontosActivosPorCaja(caja)
                : dao.listarMontosActivosDesde(caja, aperturaInicial);
        Dinero total = Dinero.de("0.00");
        for (String monto : montos) {
            try {
                total = total.sumar(Dinero.de(monto));
            } catch (IllegalArgumentException | NullPointerException exception) {
                throw new IllegalStateException("La caja contiene un monto almacenado inválido", exception);
            }
        }
        total = total.sumar(SaldoCustodiaEfectivo.sumar(
                baseDatos.aperturaCustodiaDao().listarMontos(caja)));
        total = total.sumar(sumarMontos(baseDatos.pagoActividadDao()
                .montosRecibidosPorCaja(caja,
                        aperturaInicial == null ? Long.MIN_VALUE : aperturaInicial)));
        total = total.restar(sumarMontos(baseDatos.gastoActividadDao()
                .montosPagadosPorCaja(caja,
                        aperturaInicial == null ? Long.MIN_VALUE : aperturaInicial)));
        return total;
    }

    @Override
    public AutoCloseable observarLiquidezCaja(
            String nombreCaja,
            Executor ejecutorConsulta,
            Executor ejecutorNotificacion,
            ObservadorLiquidezCaja observador
    ) {
        String caja = validarTexto(nombreCaja, "nombreCaja");
        if (ejecutorConsulta == null || ejecutorNotificacion == null || observador == null) {
            throw new IllegalArgumentException("Los ejecutores y el observador son obligatorios");
        }

        AtomicBoolean activo = new AtomicBoolean(true);
        InvalidationTracker.Observer invalidationObserver =
                new InvalidationTracker.Observer("movimientos_caja", "transferencias_efectivo",
                        "aperturas_custodia", "pagos_actividad", "gastos_actividad") {
                    @Override
                    public void onInvalidated(Set<String> tablas) {
                        publicarSaldo(caja, ejecutorConsulta, ejecutorNotificacion,
                                observador, activo);
                    }
                };
        baseDatos.getInvalidationTracker().addObserver(invalidationObserver);
        publicarSaldo(caja, ejecutorConsulta, ejecutorNotificacion, observador, activo);

        return () -> {
            activo.set(false);
            baseDatos.getInvalidationTracker().removeObserver(invalidationObserver);
        };
    }

    private void publicarSaldo(
            String caja,
            Executor ejecutorConsulta,
            Executor ejecutorNotificacion,
            ObservadorLiquidezCaja observador,
            AtomicBoolean activo
    ) {
        ejecutorConsulta.execute(() -> {
            if (!activo.get()) {
                return;
            }
            try {
                Dinero saldo = calcularLiquidezCaja(caja);
                ejecutorNotificacion.execute(() -> {
                    if (activo.get()) {
                        observador.alActualizar(saldo);
                    }
                });
            } catch (RuntimeException error) {
                if (activo.get()) {
                    ejecutorNotificacion.execute(() -> {
                        if (activo.get()) {
                            observador.alError(error);
                        }
                    });
                }
            }
        });
    }

    private static List<MovimientoCaja> convertir(List<MovimientoCajaEntity> filas) {
        List<MovimientoCaja> movimientos = new ArrayList<>(filas.size());
        for (MovimientoCajaEntity fila : filas) {
            movimientos.add(MovimientoCajaMapper.aDominio(fila));
        }
        return movimientos;
    }

    private static Dinero sumarMontos(List<String> montos) {
        Dinero total = Dinero.de("0.00");
        for (String monto : montos) total = total.sumar(Dinero.de(monto));
        return total;
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    private static int validarLimite(int limite) {
        if (limite <= 0 || limite > LIMITE_MAXIMO) {
            throw new IllegalArgumentException("El límite debe estar entre 1 y " + LIMITE_MAXIMO);
        }
        return limite;
    }
}
