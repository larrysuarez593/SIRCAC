package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface RepartoActividadDao {
    @Insert
    void insertar(RepartoActividadEntity reparto);

    @Query("SELECT * FROM repartos_actividad WHERE actividadId = :actividadId LIMIT 1")
    RepartoActividadEntity obtener(String actividadId);

    @Query("SELECT residuo FROM repartos_actividad WHERE modoCentavos = 'ACUMULAR' AND residuoConsumido = 0")
    List<String> residuosAcumulados();

    @Query("UPDATE repartos_actividad SET residuoConsumido = 1 WHERE modoCentavos = 'ACUMULAR' AND residuoConsumido = 0")
    void marcarResiduosAcumuladosComoConsumidos();
}
