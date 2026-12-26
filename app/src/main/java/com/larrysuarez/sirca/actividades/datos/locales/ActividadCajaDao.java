package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ActividadCajaDao {
    @Insert()
    void insertar(ActividadCajaEntity actividad);

    @Query("SELECT * FROM actividades_caja WHERE nombreCaja = :caja COLLATE NOCASE "
            + "ORDER BY fechaMillis DESC, creadoEnMillis DESC")
    List<ActividadCajaEntity> listarPorCaja(String caja);

    @Query("SELECT * FROM actividades_caja WHERE id = :actividadId LIMIT 1")
    ActividadCajaEntity obtenerPorId(String actividadId);

    @Query("UPDATE actividades_caja SET estado = :estado WHERE id = :actividadId")
    void actualizarEstado(String actividadId, String estado);
}
