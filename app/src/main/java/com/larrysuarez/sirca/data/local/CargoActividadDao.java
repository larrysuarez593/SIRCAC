package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CargoActividadDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(CargoActividadEntity cargo);

    @Query("SELECT * FROM cargos_actividad WHERE actividadId = :actividadId "
            + "ORDER BY fechaMillis DESC, id DESC")
    List<CargoActividadEntity> listarPorActividad(String actividadId);

    @Query("SELECT monto FROM cargos_actividad WHERE actividadId = :actividadId AND socioId = :socioId")
    List<String> montosPorSocio(String actividadId, String socioId);
}
