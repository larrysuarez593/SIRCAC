package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface ConfiguracionRotacionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardar(ConfiguracionRotacionEntity configuracion);

    @Query("SELECT * FROM configuracion_rotacion WHERE nombreCaja = :caja COLLATE NOCASE LIMIT 1")
    ConfiguracionRotacionEntity obtener(String caja);
}
