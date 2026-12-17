package com.larrysuarez.sirca.data.remote.sync;

import com.larrysuarez.sirca.domain.model.CambioPendiente;
import com.larrysuarez.sirca.domain.model.EstadoCambioSync;
import com.larrysuarez.sirca.domain.repository.ClienteSincronizacionRemota;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Cliente HTTPS para Edge Functions de Supabase (sync-pair, sync-push, sync-pull) sin SDK externo.
 */
public final class ClienteSupabaseHttps implements ClienteSincronizacionRemota {

    private static final int TIMEOUT_MS = 15_000;

    private final String urlBaseFunctions;
    private final String clavePublicable;

    public ClienteSupabaseHttps(String urlProyecto, String clavePublicable) {
        String base = Objects.requireNonNull(urlProyecto, "urlProyecto es obligatoria").trim();
        this.urlBaseFunctions = base.endsWith("/")
                ? base + "functions/v1/"
                : base + "/functions/v1/";
        this.clavePublicable = Objects.requireNonNull(clavePublicable, "clavePublicable es obligatoria").trim();
    }

    @Override
    public String emparejarDispositivo(String codigoEmparejamiento, String idInstalacion) {
        try {
            JSONObject body = new JSONObject();
            body.put("codigo", codigoEmparejamiento);
            body.put("idInstalacion", idInstalacion);
            JSONObject resp = new JSONObject(ejecutarPost("sync-pair", null, body.toString()));
            return resp.getString("token");
        } catch (Exception e) {
            throw new IllegalStateException("Error al emparejar dispositivo con Supabase", e);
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

            JSONObject resp = new JSONObject(ejecutarPost("sync-push", token, body.toString()));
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
            JSONObject resp = new JSONObject(ejecutarPost("sync-pull", token, body.toString()));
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

    private String ejecutarPost(String funcion, String tokenBearer, String jsonBody) throws Exception {
        if (urlBaseFunctions.startsWith("http://") || urlBaseFunctions.equals("/functions/v1/")) {
            throw new IllegalStateException("URL de Supabase no configurada o insegura");
        }
        URL url = new URL(urlBaseFunctions + funcion);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("apikey", clavePublicable);
        if (tokenBearer != null && !tokenBearer.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + tokenBearer);
        }

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String respuesta = leerStream(is);
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("HTTP " + code + " en " + funcion + ": " + respuesta);
        }
        return respuesta;
    }

    private static String leerStream(InputStream is) throws Exception {
        if (is == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                sb.append(linea);
            }
        }
        return sb.toString();
    }
}
