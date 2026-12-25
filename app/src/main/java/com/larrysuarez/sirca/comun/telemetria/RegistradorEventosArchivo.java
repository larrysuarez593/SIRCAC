package com.larrysuarez.sirca.comun.telemetria;

import com.larrysuarez.sirca.domain.comun.telemetria.EventoTelemetria;
import com.larrysuarez.sirca.domain.comun.telemetria.NivelEvento;
import com.larrysuarez.sirca.domain.comun.telemetria.RegistradorEventos;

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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Registrador JSONL local: las escrituras se serializan fuera del hilo que lo invoca. */
public final class RegistradorEventosArchivo implements RegistradorEventos {
    private static final long TAMANO_MAXIMO_BYTES = 512L * 1024L;
    private static final String NOMBRE_ACTUAL = "sirca_eventos.jsonl";
    private static final String NOMBRE_ANTERIOR = "sirca_eventos.prev.jsonl";

    private final File archivoActual;
    private final File archivoAnterior;
    private final ExecutorService escritor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "sirca-telemetria");
        thread.setDaemon(true);
        return thread;
    });

    public RegistradorEventosArchivo(File directorioLogs) {
        if (!directorioLogs.exists()) {
            directorioLogs.mkdirs();
        }
        this.archivoActual = new File(directorioLogs, NOMBRE_ACTUAL);
        this.archivoAnterior = new File(directorioLogs, NOMBRE_ANTERIOR);
    }

    @Override
    public void registrar(NivelEvento nivel, String modulo, String mensaje) {
        encolar(new EventoTelemetria(System.currentTimeMillis(), nivel, modulo, mensaje, null));
    }

    @Override
    public void registrarConDuracion(NivelEvento nivel, String modulo, String mensaje, long duracionMs) {
        encolar(new EventoTelemetria(System.currentTimeMillis(), nivel, modulo, mensaje, duracionMs));
    }

    @Override
    public List<EventoTelemetria> obtenerRecientes(int limite) {
        if (limite <= 0) {
            return Collections.emptyList();
        }
        return esperar(escritor.submit(() -> {
            List<EventoTelemetria> todos = new ArrayList<>();
            todos.addAll(leerEventos(archivoAnterior));
            todos.addAll(leerEventos(archivoActual));
            int inicio = Math.max(0, todos.size() - limite);
            return Collections.unmodifiableList(new ArrayList<>(todos.subList(inicio, todos.size())));
        }), Collections.emptyList());
    }

    @Override
    public String exportarJsonl() {
        return esperar(escritor.submit(() -> leerTexto(archivoAnterior) + leerTexto(archivoActual)), "");
    }

    private void encolar(EventoTelemetria evento) {
        escritor.execute(() -> escribirEvento(evento));
    }

    private void escribirEvento(EventoTelemetria evento) {
        rotarSiExcedeTamano();
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(archivoActual, true), StandardCharsets.UTF_8))) {
            writer.write(serializarLinea(evento));
            writer.newLine();
        } catch (IOException ignored) {
            // Un fallo de telemetría no debe interrumpir una operación de negocio.
        }
    }

    private void rotarSiExcedeTamano() {
        if (!archivoActual.exists() || archivoActual.length() < TAMANO_MAXIMO_BYTES) {
            return;
        }
        if (archivoAnterior.exists() && !archivoAnterior.delete()) {
            return;
        }
        archivoActual.renameTo(archivoAnterior);
    }

    private static List<EventoTelemetria> leerEventos(File archivo) {
        if (!archivo.exists()) {
            return Collections.emptyList();
        }
        List<EventoTelemetria> eventos = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                EventoTelemetria evento = parsearLinea(linea);
                if (evento != null) {
                    eventos.add(evento);
                }
            }
        } catch (IOException ignored) {
            return Collections.emptyList();
        }
        return eventos;
    }

    private static String leerTexto(File archivo) {
        if (!archivo.exists()) {
            return "";
        }
        StringBuilder contenido = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                contenido.append(linea).append('\n');
            }
        } catch (IOException ignored) {
            return "";
        }
        return contenido.toString();
    }

    private static String serializarLinea(EventoTelemetria evento) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ts\":").append(evento.getTimestampMs())
                .append(",\"nivel\":\"").append(evento.getNivel().name()).append("\"")
                .append(",\"modulo\":\"").append(escaparJson(evento.getModulo())).append("\"")
                .append(",\"mensaje\":\"").append(escaparJson(evento.getMensaje())).append("\"");
        if (evento.getDuracionMs() != null) {
            sb.append(",\"duracionMs\":").append(evento.getDuracionMs());
        }
        return sb.append('}').toString();
    }

    private static String escaparJson(String texto) {
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            switch (caracter) {
                case '\\': resultado.append("\\\\"); break;
                case '"': resultado.append("\\\""); break;
                case '\n': resultado.append("\\n"); break;
                case '\r': resultado.append("\\r"); break;
                case '\t': resultado.append("\\t"); break;
                default:
                    if (caracter < 0x20) {
                        resultado.append(String.format("\\u%04x", (int) caracter));
                    } else {
                        resultado.append(caracter);
                    }
            }
        }
        return resultado.toString();
    }

    private static EventoTelemetria parsearLinea(String linea) {
        if (linea == null || linea.trim().isEmpty()) {
            return null;
        }
        try {
            long timestamp = Long.parseLong(extraerValorSimple(linea, "\"ts\":", ","));
            NivelEvento nivel = NivelEvento.valueOf(extraerValorTexto(linea, "\"nivel\":\""));
            String modulo = extraerValorTexto(linea, "\"modulo\":\"");
            String mensaje = extraerValorTexto(linea, "\"mensaje\":\"");
            Long duracion = linea.contains("\"duracionMs\":")
                    ? Long.parseLong(extraerValorSimple(linea, "\"duracionMs\":", "}"))
                    : null;
            return new EventoTelemetria(timestamp, nivel, modulo, mensaje, duracion);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String extraerValorSimple(String json, String clave, String fin) {
        int inicio = json.indexOf(clave);
        if (inicio < 0) {
            throw new IllegalArgumentException("Clave JSON faltante");
        }
        int desde = inicio + clave.length();
        int hasta = json.indexOf(fin, desde);
        return hasta < 0 ? json.substring(desde).trim() : json.substring(desde, hasta).trim();
    }

    private static String extraerValorTexto(String json, String clave) {
        int inicio = json.indexOf(clave);
        return inicio < 0 ? "" : leerTextoJson(json, inicio + clave.length());
    }

    private static String leerTextoJson(String json, int desde) {
        StringBuilder resultado = new StringBuilder();
        for (int i = desde; i < json.length(); i++) {
            char caracter = json.charAt(i);
            if (caracter == '"') {
                return resultado.toString();
            }
            if (caracter != '\\' || i + 1 >= json.length()) {
                resultado.append(caracter);
                continue;
            }
            char escape = json.charAt(++i);
            resultado.append(decodificarEscape(escape, json, i));
            if (escape == 'u') {
                i += 4;
            }
        }
        return "";
    }

    private static char decodificarEscape(char escape, String json, int indice) {
        switch (escape) {
            case '"': return '"';
            case '\\': return '\\';
            case '/': return '/';
            case 'b': return '\b';
            case 'f': return '\f';
            case 'n': return '\n';
            case 'r': return '\r';
            case 't': return '\t';
            case 'u':
                if (indice + 4 >= json.length()) throw new IllegalArgumentException("Escape JSON incompleto");
                return (char) Integer.parseInt(json.substring(indice + 1, indice + 5), 16);
            default: throw new IllegalArgumentException("Escape JSON inválido");
        }
    }

    private static <T> T esperar(Future<T> tarea, T valorSiFalla) {
        try {
            return tarea.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return valorSiFalla;
        } catch (ExecutionException ignored) {
            return valorSiFalla;
        }
    }
}
