package com.larrysuarez.sirca.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class EstadoServidorHandler implements HttpHandler {
    private final VerificadorBaseDatos verificador;

    EstadoServidorHandler(VerificadorBaseDatos verificador) {
        this.verificador = verificador;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }
        boolean disponible = verificador.estaDisponible();
        byte[] respuesta = (disponible
                ? "{\"estado\":\"disponible\",\"base_datos\":\"conectada\"}"
                : "{\"estado\":\"disponible\",\"base_datos\":\"sin_conexion\"}")
                .getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(disponible ? 200 : 503, respuesta.length);
        exchange.getResponseBody().write(respuesta);
        exchange.close();
    }
}
