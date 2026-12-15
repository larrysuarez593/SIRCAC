package com.larrysuarez.sirca.data.telemetry;

import com.larrysuarez.sirca.domain.telemetry.EventoTelemetria;
import com.larrysuarez.sirca.domain.telemetry.NivelEvento;
import com.larrysuarez.sirca.domain.telemetry.RegistradorEventos;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Implementacion local basada en archivo JSONL rotativo para telemetria y logs.
 */
public final class RegistradorEventosArchivo implements RegistradorEventos {
    private static final long TAMANO_MAXIMO_BYTES = 512L * 1024L;
    private static final String NOMBRE_ACTUAL = "sirca_eventos.jsonl";
    private static final String NOMBRE_ANTERIOR = "sirca_eventos.prev.jsonl";

    private final File archivoActual;
    private final File archivoAnterior;
    private final Object bloqueo = new Object();

    public RegistradorEventosArchivo(File directorioLogs) {
        if (!directorioLogs.exists()) {
            directorioLogs.mkdirs();
        }
        this.archivoActual = new File(directorioLogs, NOMBRE_ACTUAL);
        this.archivoAnterior = new File(directorioLogs, NOMBRE_ANTERIOR);
    }

    @Override
    public void registrar(NivelEvento nivel, String modulo, String mensaje) {
        escribirEvento(new EventoTelemetria(System.currentTimeMillis(), nivel, modulo, mensaje, null));
    }

    @Override
    public void registrarConDuracion(NivelEvento nivel, String modulo, String mensaje, long duracionMs) {
        escribirEvento(new EventoTelemetria(System.currentTimeMillis(), nivel, modulo, mensaje, duracionMs));
    }

    @Override
    public List<EventoTelemetria> obtenerRecientes(int limite) {
        if (limite <= 0) {
            return Collections.emptyList();
        }
        synchronized (bloqueo) {
            if (!archivoActual.exists()) {
                return Collections.emptyList();
            }
            List<EventoTelemetria> todos = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(archivoActual), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = reader.readLine()) != null) {
                    EventoTelemetria evento = parsearLinea(linea);
                    if (evento != null) {
                        todos.add(evento);
                    }
                }
            } catch (IOException e) {
                return Collections.emptyList();
            }
            int inicio = Math.max(0, todos.size() - limite);
            return Collections.unmodifiableList(new ArrayList<>(todos.subList(inicio, todos.size())));
        }
    }

    @Override
    public String exportarJsonl() {
        synchronized (bloqueo) {
            if (!archivoActual.exists()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(archivoActual), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = reader.readLine()) != null) {
                    sb.append(linea).append('\n');
                }
            } catch (IOException e) {
                return "";
            }
            return sb.toString();
        }
    }

    private void escribirEvento(EventoTelemetria evento) {
        synchronized (bloqueo) {
            rotarSiExcedeTamano();
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(archivoActual, true), StandardCharsets.UTF_8))) {
                writer.write(serializarLinea(evento));
                writer.newLine();
            } catch (IOException e) {
                // Evita interrumpir el flujo principal si el almacenamiento falla.
            }
        }
    }

    private void rotarSiExcedeTamano() {
        if (archivoActual.exists() && archivoActual.length() >= TAMANO_MAXIMO_BYTES) {
            if (archivoAnterior.exists()) {
                archivoAnterior.delete();
            }
            archivoActual.renameTo(archivoAnterior);
        }
    }

    private static String serializarLinea(EventoTelemetria e) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ts\":").append(e.getTimestampMs())
                .append(",\"nivel\":\"").append(e.getNivel().name()).append("\"")
                .append(",\"modulo\":\"").append(escaparJson(e.getModulo())).append("\"")
                .append(",\"mensaje\":\"").append(escaparJson(e.getMensaje())).append("\"");
        if (e.getDuracionMs() != null) {
            sb.append(",\"duracionMs\":").append(e.getDuracionMs());
        }
        sb.append('}');
        return sb.toString();
    }

    private static String escaparJson(String texto) {
        return texto.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private static EventoTelemetria parsearLinea(String linea) {
        if (linea == null || linea.trim().isEmpty()) {
            return null;
        }
        try {
            long ts = Long.parseLong(extraerValorSimple(linea, "\"ts\":", ","));
            NivelEvento nivel = NivelEvento.valueOf(extraerValorTexto(linea, "\"nivel\":\""));
            String modulo = extraerValorTexto(linea, "\"modulo\":\"");
            String mensaje = extraerValorTexto(linea, "\"mensaje\":\"");
            Long duracion = linea.contains("\"duracionMs\":")
                    ? Long.parseLong(extraerValorSimple(linea, "\"duracionMs\":", "}"))
                    : null;
            return new EventoTelemetria(ts, nivel, modulo, mensaje, duracion);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String extraerValorSimple(String json, String clave, String fin) {
        int inicio = json.indexOf(clave);
        if (inicio < 0) {
            throw new IllegalArgumentException("Clave faltante: " + clave);
        }
        int desde = inicio + clave.length();
        int hasta = json.indexOf(fin, desde);
        if (hasta < 0) {
            hasta = json.length();
        }
        return json.substring(desde, hasta).trim();
    }

    private static String extraerValorTexto(String json, String clave) {
        int inicio = json.indexOf(clave);
        if (inicio < 0) {
            return "";
        }
        int desde = inicio + clave.length();
        int hasta = json.indexOf('"', desde);
        while (hasta > 0 && json.charAt(hasta - 1) == '\\') {
            hasta = json.indexOf('"', hasta + 1);
        }
        return hasta < 0 ? "" : json.substring(desde, hasta);
    }
}
