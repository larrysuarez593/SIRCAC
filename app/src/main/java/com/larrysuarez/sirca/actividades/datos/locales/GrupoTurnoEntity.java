package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Grupo responsable de una o más actividades de la caja. */
@Entity(tableName = "grupos_turno", indices = {
        @Index("nombreCaja"), @Index("ordenRotacion"),
        @Index(value = {"nombreCaja", "nombre"}, unique = true)
})
public final class GrupoTurnoEntity {
    @PrimaryKey @NonNull public String id;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String nombre;
    public int ordenRotacion;
    public boolean activo;
    public GrupoTurnoEntity() {
        id = "";
        nombreCaja = "";
        nombre = "";
    }
}
