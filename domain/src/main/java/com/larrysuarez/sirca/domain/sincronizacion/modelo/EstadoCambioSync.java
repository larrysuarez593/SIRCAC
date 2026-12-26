package com.larrysuarez.sirca.domain.sincronizacion.modelo;

/**
 * Estado de un cambio en la bandeja de salida local hacia Supabase.
 */
public enum EstadoCambioSync {
    PENDIENTE,
    SINCRONIZADO,
    CONFLICTO
}
