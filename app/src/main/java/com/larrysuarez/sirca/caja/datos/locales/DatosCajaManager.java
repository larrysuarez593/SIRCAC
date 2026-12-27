package com.larrysuarez.sirca.caja.datos.locales;

import android.content.Context;

import com.larrysuarez.sirca.comun.seguridad.AlmacenPreferenciasCifradas;
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja;
import com.larrysuarez.sirca.domain.caja.contratos.RepositorioDatosCaja;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Optional;

/** Conserva cifrada los datos institucionales usando claves propias de Android Keystore. */
public final class DatosCajaManager implements RepositorioDatosCaja {

    private static final String IDENTIFICADOR = "datos_caja";
    private final AlmacenPreferenciasCifradas almacen;

    public DatosCajaManager(Context context) {
        almacen = new AlmacenPreferenciasCifradas(
                context, "datos_caja_cifrados", "sirca_datos_caja_v1", "sirca_indice_datos_caja_v1"
        );
    }

    @Override
    public synchronized Optional<DatosCaja> obtener() {
        String serializado = almacen.leer(IDENTIFICADOR);
        if (serializado == null) {
            return Optional.empty();
        }
        try {
            JSONObject json = new JSONObject(serializado);
            return Optional.of(new DatosCaja(
                    json.getString("nombre"), json.getString("rtn"),
                    json.getString("ubicacion"), json.getString("telefono")
            ));
        } catch (JSONException | IllegalArgumentException exception) {
            throw new IllegalStateException("Los datos de la caja almacenados no son válidos", exception);
        }
    }

    @Override
    public synchronized boolean guardarSiNoExiste(DatosCaja datos) {
        return guardar(datos, true);
    }

    /** Restaura datos previamente validados desde una copia protegida. */
    public synchronized void restaurar(DatosCaja datos) {
        if (!guardar(datos, false)) {
            throw new IllegalStateException("No se pudieron restaurar los datos de la caja");
        }
    }

    private boolean guardar(DatosCaja datos, boolean soloSiNoExiste) {
        if (datos == null) {
            throw new IllegalArgumentException("datos no puede ser null");
        }
        JSONObject json = new JSONObject();
        try {
            json.put("nombre", datos.getNombre());
            json.put("rtn", datos.getRtn());
            json.put("ubicacion", datos.getUbicacion());
            json.put("telefono", datos.getTelefono());
        } catch (JSONException exception) {
            throw new IllegalStateException("No se pudieron serializar los datos de la caja", exception);
        }
        if (soloSiNoExiste) return almacen.guardarSiAusente(IDENTIFICADOR, json.toString());
        almacen.guardar(IDENTIFICADOR, json.toString());
        return true;
    }
}
