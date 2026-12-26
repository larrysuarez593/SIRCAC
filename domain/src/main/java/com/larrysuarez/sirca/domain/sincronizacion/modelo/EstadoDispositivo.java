package com.larrysuarez.sirca.domain.sincronizacion.modelo;

import java.util.Locale;

/** Estado de vinculación de un dispositivo en el flujo de emparejamiento. */
public enum EstadoDispositivo {
    PENDIENTE,
    APROBADO,
    REVOCADO;

    public static EstadoDispositivo desdeTexto(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("estado de dispositivo es obligatorio");
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        switch (normalizado) {
            case "PENDIENTE":
                return PENDIENTE;
            case "APROBADO":
                return APROBADO;
            case "REVOCADO":
                return REVOCADO;
            default:
                throw new IllegalArgumentException("Estado de dispositivo no reconocido: " + normalizado);
        }
    }
}
