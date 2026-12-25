package com.larrysuarez.sirca.acceso.seguridad;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.larrysuarez.sirca.domain.acceso.contratos.RepositorioCredencialesPin;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;

/** Pruebas en dispositivo del cifrado de hashes con Android Keystore. */
@RunWith(AndroidJUnit4.class)
public class RepositorioCredencialesPinCifradoTest {

    @Test
    public void guardaYLeeElHashSinCambiarlo() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        RepositorioCredencialesPin repositorio = new RepositorioCredencialesPinCifrado(context);
        String socioId = "prueba-" + UUID.randomUUID();
        String hash = registroDePrueba();

        assertNull(repositorio.obtenerHash(socioId));
        assertEquals(true, repositorio.guardarHashSiNoExiste(socioId, hash));

        assertEquals(hash, repositorio.obtenerHash(socioId));
    }

    @Test
    public void rechazaGuardarElPinEnTextoClaro() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        RepositorioCredencialesPin repositorio = new RepositorioCredencialesPinCifrado(context);

        assertThrows(
                IllegalArgumentException.class,
                () -> repositorio.guardarHashSiNoExiste("socio-prueba", "4829")
        );
    }

    @Test
    public void noGuardaElHashNiElIdentificadorEnTextoClaro() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        RepositorioCredencialesPin repositorio = new RepositorioCredencialesPinCifrado(context);
        String socioId = "privacidad-" + UUID.randomUUID();
        String hash = registroDePrueba();
        repositorio.guardarHashSiNoExiste(socioId, hash);

        SharedPreferences preferencias = context.getSharedPreferences(
                "credenciales_pin_cifradas",
                Context.MODE_PRIVATE
        );

        assertFalse(preferencias.contains(socioId));
        assertFalse(preferencias.getAll().containsValue(hash));
    }

    /** Construye un registro con formato válido para probar el almacenamiento, no el hash. */
    private static String registroDePrueba() {
        return "pbkdf2-sha256$v1$100000$"
                + "00112233445566778899aabbccddeeff$"
                + "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";
    }
}
