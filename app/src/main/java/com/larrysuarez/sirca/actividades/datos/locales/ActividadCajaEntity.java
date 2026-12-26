package com.larrysuarez.sirca.actividades.datos.locales;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Cabecera de una actividad; sus cuentas permanecen separadas del libro de préstamos. */
@Entity(tableName = "actividades_caja", indices = {
        @Index("nombreCaja"), @Index("fechaMillis"), @Index("estado")
})
public final class ActividadCajaEntity {
    @PrimaryKey @NonNull public String id;
    @ColumnInfo(collate = ColumnInfo.NOCASE) @NonNull public String nombreCaja;
    @NonNull public String nombre;
    @NonNull public String tipo;
    @NonNull public String descripcion;
    @ColumnInfo(name = "fechaMillis") public long fechaMillis;
    @NonNull public String grupoResponsable;
    @NonNull public String asignacionGrupo;
    @NonNull public String estado;
    @NonNull public String creadoPor;
    @ColumnInfo(name = "creadoEnMillis") public long creadoEnMillis;
    @NonNull public String precioPredeterminado;

    public ActividadCajaEntity() {
        id = "";
        nombreCaja = "";
        nombre = "";
        tipo = "";
        descripcion = "";
        grupoResponsable = "";
        asignacionGrupo = "";
        estado = "";
        creadoPor = "";
        precioPredeterminado = "0.00";
    }
}
