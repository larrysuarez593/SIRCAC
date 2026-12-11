package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TransferenciaEfectivoDao {
    @Query("SELECT * FROM transferencias_efectivo WHERE nombreCaja = :caja COLLATE NOCASE "
            + "AND (remitenteId = :socioId OR destinatarioId = :socioId) "
            + "ORDER BY creadaEnMillis DESC")
    List<TransferenciaEfectivoEntity> listarPorCustodio(String caja, String socioId);

    @Query("SELECT * FROM transferencias_efectivo WHERE id = :id LIMIT 1")
    TransferenciaEfectivoEntity obtenerPorId(String id);

    @Query("SELECT monto FROM transferencias_efectivo WHERE nombreCaja = :caja COLLATE NOCASE "
            + "AND remitenteId = :socioId AND estado IN ('PENDIENTE', 'RECIBIDA')")
    List<String> listarMontosEnviados(String caja, String socioId);

    @Query("SELECT monto FROM transferencias_efectivo WHERE nombreCaja = :caja COLLATE NOCASE "
            + "AND destinatarioId = :socioId AND estado = 'RECIBIDA'")
    List<String> listarMontosRecibidos(String caja, String socioId);

    @Query("SELECT monto FROM transferencias_efectivo WHERE nombreCaja = :caja COLLATE NOCASE "
            + "AND estado = 'PENDIENTE'")
    List<String> listarMontosPendientes(String caja);

    @Query("SELECT COUNT(*) FROM transferencias_efectivo WHERE nombreCaja = :caja COLLATE NOCASE "
            + "AND estado = 'PENDIENTE' AND (remitenteId = :socioId OR destinatarioId = :socioId)")
    int contarPendientesPorCustodio(String caja, String socioId);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(TransferenciaEfectivoEntity fila);

    @Update
    int actualizar(TransferenciaEfectivoEntity fila);
}
