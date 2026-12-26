package com.larrysuarez.sirca.sincronizacion.datos.remotos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoDispositivo;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import java.util.Map;
import org.junit.Test;

/** Comprueba las protecciones HTTPS, encabezados y cuerpos de emparejamiento en ClienteSupabaseHttps. */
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

    @Test
    public void encabezadosYBodyDeCanjeNoIncluyenTokenDeDispositivoNiAutorizacion() {
        Map<String, String> headers = ClienteSupabaseHttps.construirEncabezadosCanje("sb_publishable_demo");
        assertEquals("sb_publishable_demo", headers.get("apikey"));
        assertNull(headers.get("Authorization"));
        assertNull(headers.get(ClienteSupabaseHttps.HEADER_DEVICE_TOKEN));

        String body = ClienteSupabaseHttps.construirBodyCanje("ABCD2345", "inst-12345678");
        assertEquals("{\"codigo\":\"ABCD2345\",\"idInstalacion\":\"inst-12345678\"}", body);
        assertFalse(body.contains("modo"));
    }

    @Test
    public void encabezadosDeSesionEnvianJwtYXDeviceTokenSinPonerTokenEnBody() {
        String jwt = "header.payload.signature";
        String tokenDispositivo = "f".repeat(64);
        Map<String, String> headers = ClienteSupabaseHttps.construirEncabezadosSesion(
                "sb_publishable_demo",
                jwt,
                tokenDispositivo
        );
        assertEquals("sb_publishable_demo", headers.get("apikey"));
        assertEquals("Bearer " + jwt, headers.get("Authorization"));
        assertEquals(tokenDispositivo, headers.get(ClienteSupabaseHttps.HEADER_DEVICE_TOKEN));

        String body = ClienteSupabaseHttps.construirBodySesion("caja-1", "inst-12345678");
        assertEquals("{\"modo\":\"sesion\",\"idInstalacion\":\"inst-12345678\",\"cajaId\":\"caja-1\"}", body);
        assertFalse(body.contains(tokenDispositivo));
        assertFalse(body.contains("tokenDispositivoAutorizante"));
        assertFalse(body.contains("uid"));
    }

    @Test
    public void construirResultadoEmparejamientoValidaEstadoYLongitudDeToken() {
        String token = "a".repeat(64);
        ResultadoEmparejamiento res = ClienteSupabaseHttps.construirResultadoEmparejamiento(
                token,
                "PENDIENTE",
                "disp-10"
        );
        assertEquals(token, res.getToken());
        assertEquals(EstadoDispositivo.PENDIENTE, res.getEstado());
        assertEquals("disp-10", res.getDispositivoId());

        assertThrows(IllegalArgumentException.class,
                () -> ClienteSupabaseHttps.construirResultadoEmparejamiento(token, "REQUIERE_REENROLAR", null));
        assertThrows(IllegalArgumentException.class,
                () -> ClienteSupabaseHttps.construirResultadoEmparejamiento("corto", "PENDIENTE", null));
    }
}
