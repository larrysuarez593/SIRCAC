package com.larrysuarez.sirca.aportes.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AporteDao {
    @Insert()
    void insertar(AporteEntity aporte);

    @Query("SELECT * FROM aportes WHERE nombreCaja = :caja COLLATE NOCASE AND eliminado = 0 "
            + "ORDER BY fecha DESC, id DESC LIMIT :limite")
    List<AporteEntity> listarPorCaja(String caja, int limite);

    @Query("SELECT monto FROM aportes WHERE socioId = :socioId AND nombreCaja = :caja COLLATE NOCASE "
            + "AND eliminado = 0")
    List<String> listarMontosPorSocio(String socioId, String caja);

    @Query("SELECT monto FROM aportes WHERE nombreCaja = :caja COLLATE NOCASE AND eliminado = 0")
    List<String> listarMontosPorCaja(String caja);
}
