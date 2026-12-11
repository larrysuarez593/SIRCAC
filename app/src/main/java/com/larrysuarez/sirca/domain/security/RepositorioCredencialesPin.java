package com.larrysuarez.sirca.domain.security;

/**
 * Puerto para leer y guardar hashes de PIN sin exponer contraseñas en texto claro.
 * La implementación de datos debe guardar solo el registro producido por HashPin.
 */
public interface RepositorioCredencialesPin {

    /**
     * Busca el hash guardado para un socio.
     *
     * @param socioId identificador del socio
     * @return registro de hash, o null si el socio aún no tiene PIN configurado
     */
    String obtenerHash(String socioId);

    /**
     * Guarda o reemplaza el registro de hash de un socio.
     *
     * @param socioId identificador del socio
     * @param hash registro generado por HashPin
     */
    void guardarHash(String socioId, String hash);
}
