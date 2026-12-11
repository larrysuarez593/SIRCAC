package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ArqueoCajaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(ArqueoCajaEntity arqueo);

    @Query("SELECT * FROM arqueos_caja WHERE nombreCaja = :caja COLLATE NOCASE "
            + "ORDER BY fechaMillis DESC, id DESC LIMIT :limite")
    List<ArqueoCajaEntity> listarPorCaja(String caja, int limite);
}
