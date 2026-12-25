package com.larrysuarez.sirca.domain.acceso.contratos;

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
     * Guarda el registro solo si el socio todavía no tiene PIN configurado.
     *
     * @param socioId identificador del socio
     * @param hash registro generado por HashPin
     */
    boolean guardarHashSiNoExiste(String socioId, String hash);

    /** Actualiza un hash existente (por ejemplo, al migrar el número de iteraciones). */
    default void actualizarHash(String socioId, String hash) {
    }
}
