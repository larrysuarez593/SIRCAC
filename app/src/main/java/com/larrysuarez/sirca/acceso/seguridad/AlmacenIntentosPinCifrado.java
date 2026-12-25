package com.larrysuarez.sirca.acceso.seguridad;

import android.content.Context;

import com.larrysuarez.sirca.comun.seguridad.AlmacenPreferenciasCifradas;

import com.larrysuarez.sirca.domain.acceso.contratos.AlmacenIntentosPin;
import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;

/** Guarda los intentos de PIN cifrados con Android Keystore. */
public final class AlmacenIntentosPinCifrado implements AlmacenIntentosPin {

    // Se conservan estos nombres para poder leer datos guardados por versiones anteriores.
    private static final String ARCHIVO_PREFERENCIAS = "intentos_pin_cifrados";
    private static final String ALIAS_CLAVE = "sirca_intentos_pin_v1";
    private static final String ALIAS_INDICE = "sirca_indice_intentos_pin_v1";

    private final AlmacenPreferenciasCifradas almacen;

    /** Crea el almacenamiento seguro de intentos asociado al contexto de aplicación. */
    public AlmacenIntentosPinCifrado(Context context) {
        almacen = new AlmacenPreferenciasCifradas(
                context,
                ARCHIVO_PREFERENCIAS,
                ALIAS_CLAVE,
                ALIAS_INDICE
        );
    }

    @Override
    public synchronized EstadoIntentosPin cargar(String socioId) {
        String valor = almacen.leer(socioId);
        return valor == null ? null : decodificarEstado(valor);
    }

    @Override
    public synchronized void guardar(String socioId, EstadoIntentosPin estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado de intentos no puede ser null");
        }

        String valor = estado.getFallosConsecutivos() + ":" + estado.getBloqueadoHastaMillis();
        almacen.guardar(socioId, valor);
    }

    /** Convierte el formato persistido en un estado validado. */
    private static EstadoIntentosPin decodificarEstado(String valor) {
        String[] partes = valor.split(":", -1);
        if (partes.length != 2) {
            throw new IllegalStateException("El estado de intentos guardado está malformado");
        }

        try {
            return new EstadoIntentosPin(
                    Integer.parseInt(partes[0]),
                    Long.parseLong(partes[1])
            );
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("El estado de intentos guardado está malformado", exception);
        }
    }
}
