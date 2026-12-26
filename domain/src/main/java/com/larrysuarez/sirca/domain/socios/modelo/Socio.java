package com.larrysuarez.sirca.domain.socios.modelo;

import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;
import com.larrysuarez.sirca.domain.acceso.seguridad.PoliticaDeAcceso;

import java.util.Objects;

/** Perfil inmutable de un miembro de una caja rural. No contiene credenciales ni PIN. */
public final class Socio {

    private final String id;
    private final String dni;
    private final String nombre;
    private final String telefono;
    private final Cargo cargo;
    private final String nombreCaja;
    private final boolean activo;
    private final long creadoEnMillis;
    private final long actualizadoEnMillis;
    private final boolean eliminado;

    /**
     * Crea un perfil validado para almacenarlo o utilizarlo en reglas de dominio.
     *
     * @param id identificador interno estable
     * @param dni documento de identidad del socio
     * @param nombre nombre completo
     * @param telefono teléfono, que puede estar vacío
     * @param cargo cargo actual dentro de la caja
     * @param nombreCaja nombre de la caja rural a la que pertenece
     * @param activo indica si el socio puede operar actualmente
     * @param creadoEnMillis instante de creación
     * @param actualizadoEnMillis instante de la última actualización
     * @param eliminado indica si el registro se eliminó lógicamente
     */
    public Socio(
            String id,
            String dni,
            String nombre,
            String telefono,
            Cargo cargo,
            String nombreCaja,
            boolean activo,
            long creadoEnMillis,
            long actualizadoEnMillis,
            boolean eliminado
    ) {
        this.id = textoObligatorio(id, "id", 128);
        this.dni = textoObligatorio(dni, "dni", 32);
        this.nombre = textoObligatorio(nombre, "nombre", 150);
        this.telefono = textoOpcional(telefono, "telefono", 30);
        this.cargo = Objects.requireNonNull(cargo, "cargo no puede ser null");
        this.nombreCaja = textoObligatorio(nombreCaja, "nombreCaja", 120);
        if (creadoEnMillis < 0L || actualizadoEnMillis < 0L) {
            throw new IllegalArgumentException("Las fechas no pueden ser negativas");
        }

        this.activo = activo;
        this.creadoEnMillis = creadoEnMillis;
        this.actualizadoEnMillis = actualizadoEnMillis;
        this.eliminado = eliminado;
    }

    /** @return identificador interno estable */
    public String getId() {
        return id;
    }

    /** @return documento de identidad */
    public String getDni() {
        return dni;
    }

    /** @return nombre completo */
    public String getNombre() {
        return nombre;
    }

    /** @return teléfono o texto vacío si no se registró */
    public String getTelefono() {
        return telefono;
    }

    /** @return cargo actual dentro de la caja */
    public Cargo getCargo() {
        return cargo;
    }

    /** @return nombre de la caja rural */
    public String getNombreCaja() {
        return nombreCaja;
    }

    /** @return estado de habilitación del registro sin considerar si fue eliminado */
    public boolean isActivo() {
        return activo;
    }

    /** @return true si el registro permite operar y no fue eliminado */
    public boolean esActivo() {
        return activo && !eliminado;
    }

    /** @return instante de creación */
    public long getCreadoEnMillis() {
        return creadoEnMillis;
    }

    /** @return instante de la última actualización */
    public long getActualizadoEnMillis() {
        return actualizadoEnMillis;
    }

    /** @return true si el registro se eliminó lógicamente */
    public boolean estaEliminado() {
        return eliminado;
    }

    /** Los socios inactivos o eliminados nunca conservan permisos operativos. */
    public boolean puede(Permiso permiso) {
        return esActivo() && PoliticaDeAcceso.puede(cargo, permiso);
    }

    /** Normaliza campos de texto obligatorios y rechaza caracteres de control o exceso de longitud. */
    private static String textoObligatorio(String valor, String nombreCampo, int maxLongitud) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(nombreCampo + " no puede estar vacío");
        }
        String limpio = valor.trim();
        validarLongitudYCaracteres(limpio, nombreCampo, maxLongitud);
        return limpio;
    }

    private static String textoOpcional(String valor, String nombreCampo, int maxLongitud) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.trim();
        if (!limpio.isEmpty()) {
            validarLongitudYCaracteres(limpio, nombreCampo, maxLongitud);
        }
        return limpio;
    }

    private static void validarLongitudYCaracteres(String valor, String nombreCampo, int maxLongitud) {
        if (valor.length() > maxLongitud) {
            throw new IllegalArgumentException(nombreCampo + " excede la longitud máxima permitida");
        }
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                throw new IllegalArgumentException(nombreCampo + " contiene caracteres no permitidos");
            }
        }
    }
}
