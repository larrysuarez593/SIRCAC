package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface GrupoTurnoDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(GrupoTurnoEntity grupo);

    @Query("SELECT * FROM grupos_turno WHERE nombreCaja = :caja COLLATE NOCASE AND activo = 1 ORDER BY ordenRotacion")
    List<GrupoTurnoEntity> listarActivos(String caja);

    @Query("SELECT * FROM grupos_turno WHERE id = :id LIMIT 1")
    GrupoTurnoEntity obtener(String id);

    @Query("UPDATE grupos_turno SET ordenRotacion = :orden WHERE id = :id")
    void actualizarOrden(String id, int orden);

    @Query("SELECT COUNT(*) FROM grupos_turno WHERE nombreCaja = :caja COLLATE NOCASE AND activo = 1")
    int contarActivos(String caja);
}
