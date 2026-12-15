package com.larrysuarez.sirca.server;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public final class SircaServerApplication {
    private static final int PUERTO = 8080;

    private SircaServerApplication() {
    }

    public static void main(String[] args) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("0.0.0.0", PUERTO), 0);
        VerificadorBaseDatos verificador = new VerificadorBaseDatos();
        servidor.createContext("/api/health", new EstadoServidorHandler(verificador));
        servidor.setExecutor(Executors.newFixedThreadPool(4));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> servidor.stop(1)));
        servidor.start();
    }
}
