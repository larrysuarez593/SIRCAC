package com.larrysuarez.sirca.acceso.seguridad;

import android.content.Context;

import com.larrysuarez.sirca.comun.seguridad.AlmacenPreferenciasCifradas;
import android.content.SharedPreferences;

/**
 * Conserva cifrados el último DNI y la última caja usados en el acceso.
 * Migra y elimina el archivo legado en texto plano (sirca_ultimo_acceso) si existe.
 */
public final class AlmacenUltimoAccesoCifrado {

    private static final String ARCHIVO_CIFRADO = "ultimo_acceso_cifrado";
    private static final String ALIAS_CLAVE = "sirca_ultimo_acceso_v1";
    private static final String ALIAS_INDICE = "sirca_indice_ultimo_acceso_v1";
    private static final String CLAVE_DNI = "ultimo_dni";
    private static final String CLAVE_CAJA = "ultima_caja";
    private static final String ARCHIVO_LEGADO = "sirca_ultimo_acceso";

    private final AlmacenPreferenciasCifradas almacen;

    public AlmacenUltimoAccesoCifrado(Context context) {
        Context app = context.getApplicationContext();
        this.almacen = new AlmacenPreferenciasCifradas(
                app,
                ARCHIVO_CIFRADO,
                ALIAS_CLAVE,
                ALIAS_INDICE
        );
        migrarDesdeLegado(app);
    }

    public synchronized String leerUltimoDni() {
        String valor = almacen.leer(CLAVE_DNI);
        return valor == null ? "" : valor;
    }

    public synchronized String leerUltimaCaja() {
        String valor = almacen.leer(CLAVE_CAJA);
        return valor == null ? "" : valor;
    }

    public synchronized void guardar(String dni, String caja) {
        almacen.guardar(CLAVE_DNI, dni == null ? "" : dni.trim());
        almacen.guardar(CLAVE_CAJA, caja == null ? "" : caja.trim());
    }

    private void migrarDesdeLegado(Context app) {
        SharedPreferences legado = app.getSharedPreferences(ARCHIVO_LEGADO, Context.MODE_PRIVATE);
        if (!legado.contains(CLAVE_DNI) && !legado.contains(CLAVE_CAJA)) {
            return;
        }
        String dni = legado.getString(CLAVE_DNI, "");
        String caja = legado.getString(CLAVE_CAJA, "");
        almacen.guardarSiAusente(CLAVE_DNI, dni == null ? "" : dni.trim());
        almacen.guardarSiAusente(CLAVE_CAJA, caja == null ? "" : caja.trim());
        legado.edit().clear().commit();
        app.deleteSharedPreferences(ARCHIVO_LEGADO);
    }
}
