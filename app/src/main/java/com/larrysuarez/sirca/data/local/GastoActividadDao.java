package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface GastoActividadDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(GastoActividadEntity gasto);

    @Query("SELECT * FROM gastos_actividad WHERE actividadId = :actividadId "
            + "ORDER BY fechaMillis DESC, id DESC")
    List<GastoActividadEntity> listarPorActividad(String actividadId);

    @Query("SELECT monto FROM gastos_actividad WHERE actividadId = :actividadId")
    List<String> montosPorActividad(String actividadId);

    @Query("SELECT g.monto FROM gastos_actividad g INNER JOIN actividades_caja a "
            + "ON a.id = g.actividadId WHERE a.nombreCaja = :caja COLLATE NOCASE "
            + "AND g.fechaMillis >= :desdeMillis")
    List<String> montosPagadosPorCaja(String caja, long desdeMillis);
}
