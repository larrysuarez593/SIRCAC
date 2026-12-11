package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Query;

import java.util.List;

/** Consultas de lectura del libro de caja y del historial de cada préstamo. */
@Dao
public interface MovimientoCajaDao {

    @Query("SELECT * FROM movimientos_caja WHERE nombreCaja = :nombreCaja "
            + "AND eliminado = 0 ORDER BY fecha DESC, id DESC LIMIT :limite")
    List<MovimientoCajaEntity> listarPorCaja(String nombreCaja, int limite);

    @Query("SELECT * FROM movimientos_caja WHERE prestamoId = :prestamoId "
            + "AND eliminado = 0 ORDER BY fecha DESC, id DESC LIMIT :limite")
    List<MovimientoCajaEntity> listarPorPrestamo(String prestamoId, int limite);

    @Query("SELECT monto FROM movimientos_caja WHERE nombreCaja = :nombreCaja "
            + "AND eliminado = 0")
    List<String> listarMontosActivosPorCaja(String nombreCaja);
}
