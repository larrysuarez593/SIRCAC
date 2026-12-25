package com.larrysuarez.sirca.domain.acceso.contratos;

import com.larrysuarez.sirca.domain.acceso.seguridad.EstadoIntentosPin;

/**
 * Puerto de persistencia para los intentos de PIN, separado de Android y de la base de datos.
 * La implementación debe conservar el estado por socio y guardarlo de forma durable.
 */
public interface AlmacenIntentosPin {

    /**
     * Lee el estado persistido de intentos de un socio.
     *
     * @param socioId identificador del socio
     * @return estado actual, o null cuando todavía no hay un registro
     */
    EstadoIntentosPin cargar(String socioId);

    /**
     * Guarda el estado actualizado de intentos de un socio.
     *
     * @param socioId identificador del socio
     * @param estado nuevo estado que se persistirá
     */
    void guardar(String socioId, EstadoIntentosPin estado);
}
