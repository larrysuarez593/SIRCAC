package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

@Dao
public interface RepartoActividadDao {
    @Insert
    void insertar(RepartoActividadEntity reparto);

    @Query("SELECT * FROM repartos_actividad WHERE actividadId = :actividadId LIMIT 1")
    RepartoActividadEntity obtener(String actividadId);
}
