package com.larrysuarez.sirca.domain.socios.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;
import com.larrysuarez.sirca.domain.acceso.seguridad.Permiso;

import org.junit.Test;

/** Comprueba las validaciones y los permisos efectivos del perfil de socio. */
public class SocioTest {

    @Test
    public void normalizaCamposObligatoriosYPermiteTelefonoVacio() {
        Socio socio = socio(" socio-1 ", " 0801199900000 ", " Ana Pérez ", " ");

        assertEquals("socio-1", socio.getId());
        assertEquals("0801199900000", socio.getDni());
        assertEquals("Ana Pérez", socio.getNombre());
        assertEquals("", socio.getTelefono());
        assertEquals("Caja Central", socio.getNombreCaja());
    }

    @Test
    public void rechazaCamposObligatoriosVacios() {
        assertThrows(IllegalArgumentException.class,
                () -> new Socio(" ", "dni", "Nombre", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", " ", "Nombre", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "dni", " ", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "dni", "Nombre", "", Cargo.SOCIO_COMUN,
                        " ", true, 1L, 1L, false));
    }

    @Test
    public void rechazaFechasNegativas() {
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "dni", "Nombre", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, -1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "dni", "Nombre", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, -1L, false));
    }

    @Test
    public void rechazaCaracteresDeControlYLongitudesExcesivas() {
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "0801\n1999", "Nombre", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "0801199900000", "A".repeat(151), "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Socio("socio-1", "1".repeat(33), "Ana", "", Cargo.SOCIO_COMUN,
                        "Caja Central", true, 1L, 1L, false));
    }

    @Test
    public void soloUnMiembroActivoYNoEliminadoPuedeUsarPermisosDelCargo() {
        Socio presidenteActivo = socioConCargo(Cargo.PRESIDENTE, true, false);
        Socio presidenteInactivo = socioConCargo(Cargo.PRESIDENTE, false, false);
        Socio presidenteEliminado = socioConCargo(Cargo.PRESIDENTE, true, true);

        assertTrue(presidenteActivo.puede(Permiso.GESTIONAR_SOCIOS));
        assertFalse(presidenteInactivo.puede(Permiso.GESTIONAR_SOCIOS));
        assertFalse(presidenteEliminado.puede(Permiso.GESTIONAR_SOCIOS));
        assertFalse(presidenteEliminado.esActivo());
    }

    @Test
    public void conservaEstadoActivoIndependienteDeEliminado() {
        Socio socioEliminado = socioConCargo(Cargo.SOCIO_COMUN, true, true);

        assertTrue(socioEliminado.isActivo());
        assertTrue(socioEliminado.estaEliminado());
        assertFalse(socioEliminado.esActivo());
    }

    private static Socio socio(String id, String dni, String nombre, String telefono) {
        return new Socio(
                id,
                dni,
                nombre,
                telefono,
                Cargo.SOCIO_COMUN,
                "Caja Central",
                true,
                1_000L,
                1_000L,
                false
        );
    }

    private static Socio socioConCargo(Cargo cargo, boolean activo, boolean eliminado) {
        return new Socio(
                "socio-1",
                "0801199900000",
                "Ana Pérez",
                "",
                cargo,
                "Caja Central",
                activo,
                1_000L,
                1_000L,
                eliminado
        );
    }
}
