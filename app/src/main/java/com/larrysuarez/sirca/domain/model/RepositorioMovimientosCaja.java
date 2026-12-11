package com.larrysuarez.sirca.domain.model;

import com.larrysuarez.sirca.core.util.Dinero;

import java.util.List;
import java.util.concurrent.Executor;

/** Puerto de consulta del libro de ingresos y egresos de caja. */
public interface RepositorioMovimientosCaja {

    /** Recibe cada nuevo saldo tras una escritura en el libro de caja. */
    interface ObservadorLiquidezCaja {
        void alActualizar(Dinero saldo);
        void alError(RuntimeException error);
    }

    /** Lista movimientos recientes de una caja, limitados para paginar el historial. */
    List<MovimientoCaja> listarPorCaja(String nombreCaja, int limite);

    /** Lista los movimientos de un préstamo, del más reciente al más antiguo. */
    List<MovimientoCaja> listarPorPrestamo(String prestamoId, int limite);

    /** Calcula el efectivo neto de la caja con aritmética decimal exacta. */
    Dinero calcularLiquidezCaja(String nombreCaja);

    /**
     * Consulta desde un ejecutor de fondo y notifica desde el ejecutor de UI.
     * El llamador debe cerrar la suscripción al salir de la pantalla.
     */
    AutoCloseable observarLiquidezCaja(
            String nombreCaja,
            Executor ejecutorConsulta,
            Executor ejecutorNotificacion,
            ObservadorLiquidezCaja observador
    );
}
