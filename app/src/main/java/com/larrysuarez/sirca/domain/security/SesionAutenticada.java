package com.larrysuarez.sirca.domain.security;

/** Identidad en memoria creada únicamente tras autenticar correctamente un PIN. */
public final class SesionAutenticada {

    private final String socioId;

    /** Solo la capa de seguridad puede crear una sesión autenticada. */
    SesionAutenticada(String socioId) {
        if (socioId == null || socioId.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del socio no puede estar vacío");
        }
        this.socioId = socioId.trim();
    }

    /** @return identificador del socio autenticado */
    public String getSocioId() {
        return socioId;
    }
}
