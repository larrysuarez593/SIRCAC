package com.larrysuarez.sirca.socios.datos.locales;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.larrysuarez.sirca.acceso.seguridad.ClaveSqlCipherCifrada;
import com.larrysuarez.sirca.data.local.AppDatabase;
import com.larrysuarez.sirca.socios.datos.locales.RepositorioSociosRoom;
import com.larrysuarez.sirca.domain.socios.contratos.RepositorioSocios;
import com.larrysuarez.sirca.domain.socios.modelo.Socio;
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Prueba Room con SQLCipher usando el almacenamiento aislado de Android. */
@RunWith(AndroidJUnit4.class)
public class RepositorioSociosRoomTest {

    private Context context;
    private AppDatabase database;
    private RepositorioSocios repositorio;

    @Before
    public void prepararBaseTemporal() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AppDatabase.cerrar();
        context.deleteDatabase("sirca.db");
        database = AppDatabase.obtener(context);
        repositorio = new RepositorioSociosRoom(database.socioDao());
    }

    @After
    public void cerrarBaseTemporal() {
        AppDatabase.cerrar();
        context.deleteDatabase("sirca.db");
    }

    @Test
    public void guardaElSocioYConsultaSuCargoActivo() {
        Socio socio = socio("socio-1", "0801199900000", "Caja Central", true, false);

        repositorio.guardar(socio);

        assertEquals(socio.getId(), repositorio.obtenerPorId("socio-1").get().getId());
        assertEquals(Cargo.COMITE_CREDITO,
                repositorio.obtenerCargoActivo("socio-1").get());
    }

    @Test
    public void bloqueaDniDuplicadoEnLaMismaCajaSinDistinguirMayusculas() {
        repositorio.guardar(socio("socio-1", "0801199900000", "Caja Central", true, false));

        assertThrows(
                IllegalStateException.class,
                () -> repositorio.guardar(
                        socio("socio-2", "0801199900000", "caja central", true, false)
                )
        );
    }

    @Test
    public void noDevuelveCargosDeSociosInactivosOEliminados() {
        repositorio.guardar(socio("inactivo", "dni-1", "Caja Central", false, false));
        repositorio.guardar(socio("eliminado", "dni-2", "Caja Central", true, true));

        assertTrue(repositorio.obtenerCargoActivo("inactivo").isEmpty());
        assertTrue(repositorio.obtenerCargoActivo("eliminado").isEmpty());
        assertFalse(repositorio.obtenerPorId("eliminado").isPresent());
    }

    @Test
    public void guardaLaBaseCifradaYConservaLaClaveEnKeystore() throws IOException {
        byte[] primeraClave = ClaveSqlCipherCifrada.obtener(context);
        byte[] segundaClave = ClaveSqlCipherCifrada.obtener(context);
        repositorio.guardar(socio("socio-1", "dni-1", "Caja Central", true, false));
        AppDatabase.cerrar();

        byte[] cabecera = new byte[16];
        try (FileInputStream entrada = new FileInputStream(context.getDatabasePath("sirca.db"))) {
            assertEquals(cabecera.length, entrada.read(cabecera));
        }
        assertFalse(new String(cabecera, StandardCharsets.US_ASCII).startsWith("SQLite format 3"));
        assertArrayEquals(primeraClave, segundaClave);

        SharedPreferences preferencias = context.getSharedPreferences(
                "clave_bd_cifrada",
                Context.MODE_PRIVATE
        );
        String claveEnTexto = android.util.Base64.encodeToString(primeraClave, android.util.Base64.NO_WRAP);
        assertFalse(preferencias.getAll().containsValue(claveEnTexto));

        Arrays.fill(primeraClave, (byte) 0);
        Arrays.fill(segundaClave, (byte) 0);
        Arrays.fill(cabecera, (byte) 0);
    }

    private static Socio socio(
            String id,
            String dni,
            String caja,
            boolean activo,
            boolean eliminado
    ) {
        return new Socio(
                id,
                dni,
                "Ana Pérez",
                "",
                Cargo.COMITE_CREDITO,
                caja,
                activo,
                1_000L,
                1_000L,
                eliminado
        );
    }
}
