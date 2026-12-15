package com.larrysuarez.sirca.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

final class VerificadorBaseDatos {
    private static final String URL_PREDETERMINADA = "jdbc:postgresql://127.0.0.1:5432/sircac";

    boolean estaDisponible() {
        String url = System.getenv().getOrDefault("SIRCAC_DB_URL", URL_PREDETERMINADA);
        String usuario = System.getenv("SIRCAC_DB_USER");
        String contrasena = System.getenv("SIRCAC_DB_PASSWORD");
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isBlank()) {
            return false;
        }
        return ejecutarConsulta(url, usuario, contrasena);
    }

    private boolean ejecutarConsulta(String url, String usuario, String contrasena) {
        Properties propiedades = new Properties();
        propiedades.setProperty("user", usuario);
        propiedades.setProperty("password", contrasena);
        propiedades.setProperty("connectTimeout", "3");
        propiedades.setProperty("socketTimeout", "3");
        try (Connection conexion = DriverManager.getConnection(url, propiedades);
             Statement sentencia = conexion.createStatement();
             ResultSet resultado = sentencia.executeQuery("SELECT 1")) {
            return resultado.next() && resultado.getInt(1) == 1;
        } catch (SQLException exception) {
            return false;
        }
    }
}
