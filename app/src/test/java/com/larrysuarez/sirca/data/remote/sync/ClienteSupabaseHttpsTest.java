package com.larrysuarez.sirca.data.remote.sync;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Comprueba las protecciones HTTPS y bloqueo de claves secretas en ClienteSupabaseHttps. */
public class ClienteSupabaseHttpsTest {

    @Test
    public void rechazaClavesSecretasEnElCliente() {
        assertThrows(IllegalArgumentException.class,
                () -> new ClienteSupabaseHttps("https://ejemplo.supabase.co", "sb_secret_123456"));
        assertThrows(IllegalArgumentException.class,
                () -> new ClienteSupabaseHttps("https://ejemplo.supabase.co", "sbp_123456"));
        assertThrows(IllegalArgumentException.class,
                () -> new ClienteSupabaseHttps("https://ejemplo.supabase.co", "service_role_token"));
        assertFalse(ClienteSupabaseHttps.esClaveSecretaProhibida("sb_publishable_demo_key"));
    }

    @Test
    public void exigeUrlHttpsSeguraSinUserInfo() {
        assertTrue(ClienteSupabaseHttps.esUrlHttpsSegura("https://ejemplo.supabase.co/functions/v1/sync-pull"));
        assertFalse(ClienteSupabaseHttps.esUrlHttpsSegura("http://ejemplo.supabase.co/functions/v1/sync-pull"));
        assertFalse(ClienteSupabaseHttps.esUrlHttpsSegura("ftp://ejemplo.supabase.co/functions/v1/sync-pull"));
        assertFalse(ClienteSupabaseHttps.esUrlHttpsSegura("https://usuario:clave@ejemplo.supabase.co/functions/v1/sync-pull"));
        assertFalse(ClienteSupabaseHttps.esUrlHttpsSegura("/functions/v1/sync-pull"));
    }

    @Test
    public void rechazaUrlHttpInseguraYClaveVaciaAntesDeConectar() {
        IllegalStateException exHttp = assertThrows(
                IllegalStateException.class,
                () -> ClienteSupabaseHttps.validarAntesDeConectar(
                        "sb_publishable_demo_key",
                        "http://ejemplo.supabase.co/functions/v1/sync-pair"
                )
        );
        assertTrue(exHttp.getMessage().contains("HTTPS"));

        IllegalStateException exVacia = assertThrows(
                IllegalStateException.class,
                () -> ClienteSupabaseHttps.validarAntesDeConectar(
                        "",
                        "https://ejemplo.supabase.co/functions/v1/sync-pull"
                )
        );
        assertTrue(exVacia.getMessage().contains("Clave publicable"));
    }
}
