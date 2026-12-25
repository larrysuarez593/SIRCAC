package com.larrysuarez.sirca.domain.acceso.seguridad;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import java.security.SecureRandom;
import java.util.Arrays;

import org.junit.Test;

/** Pruebas de generación, formato y verificación segura del hash de PIN. */
public class HashPinTest {

    private static final int ITERACIONES_DE_PRUEBA = 100_000;

    @Test
    public void verificaUnPinCorrecto() {
        HashPin hasher = nuevoHasher(false);
        String registro = hasher.hash("4829".toCharArray());

        assertTrue(hasher.verificar("4829".toCharArray(), registro));
    }

    @Test
    public void rechazaUnPinIncorrecto() {
        HashPin hasher = nuevoHasher(false);
        String registro = hasher.hash("4829".toCharArray());

        assertFalse(hasher.verificar("1111".toCharArray(), registro));
    }

    @Test
    public void creaUnaSalDistintaParaCadaHash() {
        HashPin hasher = nuevoHasher(false);

        String primerRegistro = hasher.hash("4829".toCharArray());
        String segundoRegistro = hasher.hash("4829".toCharArray());

        assertNotEquals(primerRegistro, segundoRegistro);
        assertTrue(hasher.verificar("4829".toCharArray(), primerRegistro));
        assertTrue(hasher.verificar("4829".toCharArray(), segundoRegistro));
    }

    @Test
    public void admitePinesDeCuatroASeisDigitos() {
        HashPin hasher = nuevoHasher(false);

        assertTrue(hasher.verificar("1234".toCharArray(), hasher.hash("1234".toCharArray())));
        assertTrue(hasher.verificar("123456".toCharArray(), hasher.hash("123456".toCharArray())));
    }

    @Test
    public void rechazaPinesConLongitudInvalidaOCaracteresNoNumericos() {
        HashPin hasher = nuevoHasher(false);

        assertThrows(IllegalArgumentException.class, () -> hasher.hash("123".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash("1234567".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash("12a4".toCharArray()));
        assertFalse(hasher.verificar("12a4".toCharArray(), "registro-invalido"));
    }

    @Test
    public void rechazaRegistrosMalformadosYCostesManipulados() {
        HashPin hasher = nuevoHasher(false);

        assertFalse(hasher.verificar("4829".toCharArray(), null));
        assertFalse(hasher.verificar("4829".toCharArray(), "texto"));
        assertFalse(hasher.verificar(
                "4829".toCharArray(),
                "pbkdf2-sha256$v1$1$00000000000000000000000000000000$0000000000000000000000000000000000000000000000000000000000000000"
        ));
    }

    @Test
    public void proveedorEstandarYCompatibilidadHmacProducenElMismoHash() {
        HashPin proveedor = new HashPin(
                ITERACIONES_DE_PRUEBA,
                salFija(),
                false
        );
        HashPin hmacManual = new HashPin(
                ITERACIONES_DE_PRUEBA,
                salFija(),
                true
        );

        String hashProveedor = proveedor.hash("4829".toCharArray());
        String hashManual = hmacManual.hash("4829".toCharArray());

        assertTrue(proveedor.verificar("4829".toCharArray(), hashManual));
        assertTrue(hmacManual.verificar("4829".toCharArray(), hashProveedor));
    }

    @Test
    public void registroIndicaElAlgoritmoLaVersionYElCoste() {
        String registro = nuevoHasher(false).hash("4829".toCharArray());

        assertTrue(registro.startsWith("pbkdf2-sha256$v1$100000$"));
        assertTrue(HashPin.tieneFormatoValido(registro));
        assertFalse(HashPin.tieneFormatoValido("4829"));
    }

    /** Crea un hasher ligero para pruebas sin reducir el coste de producción. */
    private static HashPin nuevoHasher(boolean forzarHmacManual) {
        return new HashPin(ITERACIONES_DE_PRUEBA, new SecureRandom(), forzarHmacManual);
    }

    /** Devuelve una sal constante para comparar ambas rutas criptográficas. */
    private static SecureRandom salFija() {
        return new SecureRandom() {
            @Override
            public void nextBytes(byte[] bytes) {
                Arrays.fill(bytes, (byte) 7);
            }
        };
    }
}
