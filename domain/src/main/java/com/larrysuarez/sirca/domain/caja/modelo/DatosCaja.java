package com.larrysuarez.sirca.domain.caja.modelo;

/** Datos institucionales mínimos registrados durante el alta inicial de una caja. */
public final class DatosCaja {
    private final String nombre;
    private final String rtn;
    private final String ubicacion;
    private final String telefono;

    public DatosCaja(String nombre, String rtn, String ubicacion, String telefono) {
        this.nombre = obligatorio(nombre, "nombre");
        this.rtn = obligatorio(rtn, "RTN");
        this.ubicacion = obligatorio(ubicacion, "ubicación");
        this.telefono = obligatorio(telefono, "teléfono");
    }

    private static String obligatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    public String getNombre() { return nombre; }
    public String getRtn() { return rtn; }
    public String getUbicacion() { return ubicacion; }
    public String getTelefono() { return telefono; }
}
