package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PagoActividadDao {
    @Insert()
    void insertar(PagoActividadEntity pago);

    @Query("SELECT * FROM pagos_actividad WHERE actividadId = :actividadId "
            + "ORDER BY fechaMillis DESC, id DESC")
    List<PagoActividadEntity> listarPorActividad(String actividadId);

    @Query("SELECT monto FROM pagos_actividad WHERE actividadId = :actividadId AND socioId = :socioId")
    List<String> montosPorSocio(String actividadId, String socioId);

    @Query("SELECT p.monto FROM pagos_actividad p INNER JOIN actividades_caja a "
            + "ON a.id = p.actividadId WHERE a.nombreCaja = :caja COLLATE NOCASE "
            + "AND p.fechaMillis >= :desdeMillis")
    List<String> montosRecibidosPorCaja(String caja, long desdeMillis);
}
