package com.larrysuarez.sirca.domain.prestamos.contratos;

import com.larrysuarez.sirca.domain.comun.util.Dinero;
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;

import java.util.List;
import java.util.Optional;

/** Puerto de dominio para conservar y consultar solicitudes y saldos de préstamos. */
public interface RepositorioPrestamos {

    /** Obtiene un préstamo no eliminado por su identificador estable. */
    Optional<Prestamo> obtenerPorId(String prestamoId);

    /** Lista los préstamos no eliminados de un socio, del más reciente al más antiguo. */
    List<Prestamo> listarPorSocio(String socioId);

    /** Encuentra el vencimiento más cercano de un préstamo activo del socio. */
    Optional<Prestamo> obtenerProximoVencimientoPorSocio(String socioId);

    /** Lista los préstamos no eliminados de una caja rural. */
    List<Prestamo> listarPorCaja(String nombreCaja);

    /** Suma con precisión decimal el saldo pendiente de los préstamos desembolsados. */
    Dinero calcularCarteraActivaCaja(String nombreCaja);

    /** Inserta o actualiza el préstamo y su historial de votos de forma atómica. */
    void guardar(Prestamo prestamo);

    /** Actualiza el préstamo e inserta su egreso en una única transacción. */
    void guardarDesembolso(Prestamo prestamo, MovimientoCaja movimiento);

    /** Actualiza saldos e inserta el ingreso del pago en una única transacción. */
    void guardarPago(Prestamo prestamo, MovimientoCaja movimiento);
}
