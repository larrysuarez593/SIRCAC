package com.larrysuarez.sirca.sincronizacion.datos.locales;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

/**
 * DAO para operar la bandeja de salida de sincronización.
 */
@Dao
public interface CambioPendienteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertar(CambioPendienteEntity entidad);

    @Query("SELECT * FROM cambios_pendientes_sync WHERE estado = 'PENDIENTE' ORDER BY registrado_en ASC LIMIT :limite")
    List<CambioPendienteEntity> obtenerPendientes(int limite);

    @Query("UPDATE cambios_pendientes_sync SET estado = 'SINCRONIZADO', codigo_conflicto = NULL WHERE cambio_id = :cambioId")
    void marcarSincronizado(String cambioId);

    @Query("UPDATE cambios_pendientes_sync SET estado = 'CONFLICTO', codigo_conflicto = :codigoConflicto WHERE cambio_id = :cambioId")
    void marcarConflicto(String cambioId, String codigoConflicto);

    @Query("SELECT COUNT(*) FROM cambios_pendientes_sync WHERE estado = 'PENDIENTE'")
    int contarPendientes();
}
