package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface IntegranteGrupoDao {
    @Insert()
    void insertar(IntegranteGrupoEntity integrante);

    @Query("DELETE FROM integrantes_grupo WHERE grupoId = :grupoId")
    void eliminarDelGrupo(String grupoId);

    @Query("SELECT socioId FROM integrantes_grupo WHERE grupoId = :grupoId ORDER BY socioId")
    List<String> listarSocios(String grupoId);
}
