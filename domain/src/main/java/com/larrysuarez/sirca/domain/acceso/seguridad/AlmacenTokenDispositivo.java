package com.larrysuarez.sirca.domain.acceso.seguridad;

import java.util.Optional;

/**
 * Almacén seguro para el token de dispositivo y el UUID de instalación.
 */
public interface AlmacenTokenDispositivo {

    String obtenerOGenerarIdInstalacion();

    void guardarToken(String token);

    Optional<String> obtenerToken();

    void limpiarToken();
}
