package com.larrysuarez.sirca.sincronizacion.datos.locales;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Entidad Room para la bandeja de salida local de sincronización.
 */
@Entity(
        tableName = "cambios_pendientes_sync",
        indices = {
                @Index(value = {"estado", "registrado_en"})
        }
)
public class CambioPendienteEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "cambio_id")
    public String cambioId = "";

    @NonNull
    @ColumnInfo(name = "entidad")
    public String entidad = "";

    @NonNull
    @ColumnInfo(name = "entidad_id")
    public String entidadId = "";

    @ColumnInfo(name = "version_local")
    public long versionLocal;

    @ColumnInfo(name = "registrado_en")
    public long registradoEn;

    @ColumnInfo(name = "eliminado")
    public boolean eliminado;

    @NonNull
    @ColumnInfo(name = "datos_json")
    public String datosJson = "{}";

    @NonNull
    @ColumnInfo(name = "estado")
    public String estado = "PENDIENTE";

    @Nullable
    @ColumnInfo(name = "codigo_conflicto")
    public String codigoConflicto;
}
