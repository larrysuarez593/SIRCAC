package com.larrysuarez.sirca.domain.model;

import java.util.List;

/** Puerto de consulta del libro de ingresos y egresos de caja. */
public interface RepositorioMovimientosCaja {

    /** Lista movimientos recientes de una caja, limitados para paginar el historial. */
    List<MovimientoCaja> listarPorCaja(String nombreCaja, int limite);

    /** Lista los movimientos de un préstamo, del más reciente al más antiguo. */
    List<MovimientoCaja> listarPorPrestamo(String prestamoId, int limite);
}
