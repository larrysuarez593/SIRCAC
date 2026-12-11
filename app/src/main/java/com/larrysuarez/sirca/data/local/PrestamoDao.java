package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Consultas locales para préstamos y sus votos de aprobación. */
@Dao
public interface PrestamoDao {

    /** Busca un préstamo incluso si fue eliminado lógicamente. */
    @Query("SELECT * FROM prestamos WHERE id = :prestamoId LIMIT 1")
    PrestamoEntity buscarFilaPorId(String prestamoId);

    /** Busca un préstamo visible para la aplicación. */
    @Query("SELECT * FROM prestamos WHERE id = :prestamoId AND eliminado = 0 LIMIT 1")
    PrestamoEntity obtenerPorId(String prestamoId);

    /** Lista solicitudes y saldos de un socio, primero los más recientes. */
    @Query("SELECT * FROM prestamos WHERE socioId = :socioId AND eliminado = 0 ORDER BY fechaSolicitud DESC, id")
    List<PrestamoEntity> listarPorSocio(String socioId);

    /** Lista solicitudes y saldos de una caja rural, primero los más recientes. */
    @Query("SELECT * FROM prestamos WHERE nombreCaja = :nombreCaja AND eliminado = 0 ORDER BY fechaSolicitud DESC, id")
    List<PrestamoEntity> listarPorCaja(String nombreCaja);

    /** Lee las aprobaciones en orden estable para reconstruir la lista de dominio. */
    @Query("SELECT * FROM aprobaciones_prestamo WHERE prestamoId = :prestamoId ORDER BY miembroId")
    List<VotoAprobacionEntity> obtenerVotos(String prestamoId);

    /** Inserta sin reemplazar datos si ya existe el identificador. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(PrestamoEntity prestamo);

    /** Actualiza sin ignorar conflictos de integridad. */
    @Update(onConflict = OnConflictStrategy.ABORT)
    int actualizar(PrestamoEntity prestamo);

    /** Elimina el historial anterior antes de guardar la nueva instantánea. */
    @Query("DELETE FROM aprobaciones_prestamo WHERE prestamoId = :prestamoId")
    void eliminarVotos(String prestamoId);

    /** Inserta los votos como parte de la misma transacción que el préstamo. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertarVotos(List<VotoAprobacionEntity> votos);

    /** Registra el egreso vinculado al desembolso dentro de la transacción activa. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertarMovimiento(MovimientoCajaEntity movimiento);
}
