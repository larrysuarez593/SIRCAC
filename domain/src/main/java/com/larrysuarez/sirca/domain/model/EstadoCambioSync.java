package com.larrysuarez.sirca.domain.model;

/**
 * Estado de un cambio en la bandeja de salida local hacia Supabase.
 */
public enum EstadoCambioSync {
    PENDIENTE,
    SINCRONIZADO,
    CONFLICTO
}
