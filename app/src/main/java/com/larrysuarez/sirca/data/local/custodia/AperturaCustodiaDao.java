package com.larrysuarez.sirca.data.local.custodia;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface AperturaCustodiaDao {
    @Query("SELECT * FROM aperturas_custodia WHERE nombreCaja = :caja COLLATE NOCASE AND socioId = :socioId LIMIT 1")
    AperturaCustodiaEntity obtener(String caja, String socioId);

    @Query("SELECT monto FROM aperturas_custodia WHERE nombreCaja = :caja COLLATE NOCASE")
    List<String> listarMontos(String caja);

    @Query("SELECT MIN(fechaMillis) FROM aperturas_custodia WHERE nombreCaja = :caja COLLATE NOCASE")
    Long obtenerPrimeraFecha(String caja);

    @Insert()
    void insertar(AperturaCustodiaEntity fila);
}
