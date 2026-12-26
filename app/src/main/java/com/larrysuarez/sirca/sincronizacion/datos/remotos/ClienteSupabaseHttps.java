package com.larrysuarez.sirca.sincronizacion.datos.remotos;

import com.larrysuarez.sirca.domain.sincronizacion.modelo.CambioPendiente;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoCambioSync;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.EstadoDispositivo;
import com.larrysuarez.sirca.domain.sincronizacion.modelo.ResultadoEmparejamiento;
import com.larrysuarez.sirca.domain.sincronizacion.contratos.ClienteSincronizacionRemota;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Cliente HTTPS para Edge Functions de Supabase (sync-pair, sync-push, sync-pull) sin SDK externo.
 */
public final class ClienteSupabaseHttps implements ClienteSincronizacionRemota {

    static final String HEADER_DEVICE_TOKEN = "X-Device-Token";

    private static final int TIMEOUT_MS = 15_000;
    private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_ERROR_BODY_CHARS = 200;

    private final String urlBaseFunctions;
    private final String clavePublicable;

    public ClienteSupabaseHttps(String urlProyecto, String clavePublicable) {
        String base = Objects.requireNonNull(urlProyecto, "urlProyecto es obligatoria").trim();
        String key = Objects.requireNonNull(clavePublicable, "clavePublicable es obligatoria").trim();
        if (esClaveSecretaProhibida(key)) {
            throw new IllegalArgumentException("No se permite usar una clave secreta de Supabase en el cliente");
        }
        this.urlBaseFunctions = base.endsWith("/")
                ? base + "functions/v1/"
                : base + "/functions/v1/";
        this.clavePublicable = key;
    }

    static boolean esClaveSecretaProhibida(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.startsWith("sb_secret_")
                || lower.startsWith("sbp_")
                || lower.contains("service_role");
    }

    static boolean esUrlHttpsSegura(String urlCompleta) {
        try {
            URI uri = URI.create(urlCompleta);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && !uri.getHost().trim().isEmpty()
                    && uri.getUserInfo() == null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static Map<String, String> construirEncabezadosCanje(String clavePublicable) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "application/json; charset=UTF-8");
        headers.put("Accept", "application/json");
        headers.put("apikey", clavePublicable);
        return headers;
    }

    static Map<String, String> construirEncabezadosSesion(
            String clavePublicable,
            String jwtSesion,
            String tokenDispositivoAutorizante
    ) {
        Map<String, String> headers = construirEncabezadosCanje(clavePublicable);
        headers.put("Authorization", "Bearer " + jwtSesion);
        headers.put(HEADER_DEVICE_TOKEN, tokenDispositivoAutorizante);
        return headers;
    }

    static String construirBodyCanje(String codigoEmparejamiento, String idInstalacion) {
        return "{\"codigo\":\"" + escaparJson(codigoEmparejamiento)
                + "\",\"idInstalacion\":\"" + escaparJson(idInstalacion) + "\"}";
    }

    static String construirBodySesion(String cajaId, String idInstalacion) {
        return "{\"modo\":\"sesion\",\"idInstalacion\":\"" + escaparJson(idInstalacion)
                + "\",\"cajaId\":\"" + escaparJson(cajaId) + "\"}";
    }

    static ResultadoEmparejamiento construirResultadoEmparejamiento(
            String token,
            String estadoTexto,
            String dispositivoId
    ) {
        EstadoDispositivo estado = EstadoDispositivo.desdeTexto(estadoTexto);
        return new ResultadoEmparejamiento(token, estado, dispositivoId);
    }

    static ResultadoEmparejamiento parsearRespuestaEmparejamiento(String jsonRespuesta) {
        try {
            JSONObject resp = new JSONObject(jsonRespuesta);
            String token = resp.getString("token");
            String estadoTexto = resp.getString("estado");
            String dispositivoId = resp.isNull("dispositivoId")
                    ? null
                    : resp.optString("dispositivoId", null);
            return construirResultadoEmparejamiento(token, estadoTexto, dispositivoId);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Respuesta de emparejamiento inválida", e);
        }
    }

    @Override
    public ResultadoEmparejamiento canjearCodigoEmparejamiento(String codigoEmparejamiento, String idInstalacion) {
        try {
            String body = construirBodyCanje(codigoEmparejamiento, idInstalacion);
            Map<String, String> headers = construirEncabezadosCanje(clavePublicable);
            String respuesta = ejecutarPost("sync-pair", headers, body);
            return parsearRespuestaEmparejamiento(respuesta);
        } catch (Exception e) {
            throw new IllegalStateException("Error al emparejar dispositivo con Supabase", e);
        }
    }

    @Override
    public ResultadoEmparejamiento solicitarVinculacionPorSesion(
            String jwtSesion,
            String tokenDispositivoAutorizante,
            String cajaId,
            String idInstalacion
    ) {
        try {
            String body = construirBodySesion(cajaId, idInstalacion);
            Map<String, String> headers = construirEncabezadosSesion(
                    clavePublicable,
                    jwtSesion,
                    tokenDispositivoAutorizante
            );
            String respuesta = ejecutarPost("sync-pair", headers, body);
            return parsearRespuestaEmparejamiento(respuesta);
        } catch (Exception e) {
            throw new IllegalStateException("Error al solicitar vinculación por sesión con Supabase", e);
        }
    }

    @Override
    public List<AcuseCambio> enviarCambios(String token, List<CambioPendiente> cambios) {
        try {
            JSONArray lista = new JSONArray();
            for (CambioPendiente c : cambios) {
                JSONObject item = new JSONObject();
                item.put("cambioId", c.getCambioId());
                item.put("entidad", c.getEntidad());
                item.put("entidadId", c.getEntidadId());
                item.put("versionLocal", c.getVersionLocal());
                item.put("registradoEn", c.getRegistradoEn());
                item.put("eliminado", c.isEliminado());
                item.put("datos", new JSONObject(c.getDatosJson()));
                lista.put(item);
            }
            JSONObject body = new JSONObject();
            body.put("cambios", lista);

            JSONObject resp = new JSONObject(ejecutarPostConBearer("sync-push", token, body.toString()));
            JSONArray acusesJson = resp.optJSONArray("acuses");
            List<AcuseCambio> acuses = new ArrayList<>();
            if (acusesJson != null) {
                for (int i = 0; i < acusesJson.length(); i++) {
                    JSONObject a = acusesJson.getJSONObject(i);
                    acuses.add(new AcuseCambio(
                            a.getString("cambioId"),
                            a.getBoolean("aceptado"),
                            a.isNull("codigoConflicto") ? null : a.optString("codigoConflicto", null)
                    ));
                }
            }
            return acuses;
        } catch (Exception e) {
            throw new IllegalStateException("Error al enviar cambios (sync-push)", e);
        }
    }

    @Override
    public ResultadoPull obtenerCambios(String token, String cursorActual) {
        try {
            JSONObject body = new JSONObject();
            if (cursorActual != null && !cursorActual.isEmpty()) {
                body.put("cursor", cursorActual);
            }
            JSONObject resp = new JSONObject(ejecutarPostConBearer("sync-pull", token, body.toString()));
            String nuevoCursor = resp.optString("nuevoCursor", cursorActual);
            JSONArray cambiosJson = resp.optJSONArray("cambios");
            List<CambioPendiente> cambios = new ArrayList<>();
            if (cambiosJson != null) {
                for (int i = 0; i < cambiosJson.length(); i++) {
                    JSONObject c = cambiosJson.getJSONObject(i);
                    cambios.add(new CambioPendiente(
                            c.getString("cambioId"),
                            c.getString("entidad"),
                            c.getString("entidadId"),
                            c.optLong("versionLocal", 1L),
                            c.optLong("registradoEn", 0L),
                            c.optBoolean("eliminado", false),
                            c.optJSONObject("datos") != null ? c.getJSONObject("datos").toString() : "{}",
                            EstadoCambioSync.SINCRONIZADO,
                            null
                    ));
                }
            }
            return new ResultadoPull(nuevoCursor, cambios);
        } catch (Exception e) {
            throw new IllegalStateException("Error al obtener cambios (sync-pull)", e);
        }
    }

    static void validarAntesDeConectar(String clavePublicable, String urlTexto) {
        if (clavePublicable == null || clavePublicable.trim().isEmpty()) {
            throw new IllegalStateException("Clave publicable de Supabase no configurada");
        }
        if (esClaveSecretaProhibida(clavePublicable)) {
            throw new IllegalArgumentException("No se permite usar una clave secreta de Supabase en el cliente");
        }
        if (!esUrlHttpsSegura(urlTexto)) {
            throw new IllegalStateException("URL de Supabase no configurada o insegura (se requiere HTTPS)");
        }
    }

    private String ejecutarPostConBearer(String funcion, String tokenBearer, String jsonBody) throws Exception {
        Map<String, String> headers = construirEncabezadosCanje(clavePublicable);
        if (tokenBearer != null && !tokenBearer.isEmpty()) {
            headers.put("Authorization", "Bearer " + tokenBearer);
        }
        return ejecutarPost(funcion, headers, jsonBody);
    }

    private String ejecutarPost(String funcion, Map<String, String> headers, String jsonBody) throws Exception {
        String urlTexto = urlBaseFunctions + funcion;
        validarAntesDeConectar(clavePublicable, urlTexto);
        URL url = new URL(urlTexto);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setDoOutput(true);
        conn.setUseCaches(false);
        Map<String, String> encabezados = headers != null ? headers : Collections.emptyMap();
        for (Map.Entry<String, String> entry : encabezados.entrySet()) {
            conn.setRequestProperty(entry.getKey(), entry.getValue());
        }

        try {
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String respuesta = leerStream(is);
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code + " en " + funcion + ": " + resumirError(respuesta));
            }
            return respuesta;
        } finally {
            conn.disconnect();
        }
    }

    private static String escaparJson(String valor) {
        if (valor == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(valor.length());
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    private static String resumirError(String respuesta) {
        if (respuesta == null || respuesta.trim().isEmpty()) {
            return "Error remoto";
        }
        try {
            JSONObject obj = new JSONObject(respuesta);
            String msg = obj.optString("error", "").trim();
            if (!msg.isEmpty()) {
                return msg.length() > MAX_ERROR_BODY_CHARS
                        ? msg.substring(0, MAX_ERROR_BODY_CHARS)
                        : msg;
            }
        } catch (Exception ignored) {
            // La respuesta de error no es JSON estructurado.
        }
        return "Error en la solicitud remota";
    }

    private static String leerStream(InputStream is) throws Exception {
        if (is == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            char[] buffer = new char[4096];
            int leidos;
            int total = 0;
            while ((leidos = br.read(buffer)) != -1) {
                total += leidos;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new IllegalStateException("La respuesta remota excede el tamaño permitido");
                }
                sb.append(buffer, 0, leidos);
            }
        }
        return sb.toString();
    }
}
