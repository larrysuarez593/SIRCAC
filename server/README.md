# Servidor local SIRCAC

Este módulo inicia una API local en la laptop Linux usando el servidor HTTP incluido en Java y comparte el módulo `domain`. El endpoint de estado comprueba la conexión con PostgreSQL mediante JDBC; todavía no recibe ni almacena datos financieros.

## Requisitos

- JDK 21 (el servidor se compila para Java 17 o superior).
- Gradle Wrapper del repositorio.

## Ejecutar en desarrollo

Desde la raíz del repositorio:

```bash
./gradlew :server:run
```

Comprueba la respuesta desde la laptop:

```bash
curl http://127.0.0.1:8080/api/health
```

Antes de iniciar, configura en esa misma terminal `SIRCAC_DB_USER=sircac_app` y `SIRCAC_DB_PASSWORD` con la contraseña de PostgreSQL. También puede configurarse `SIRCAC_DB_URL`; por defecto apunta a `jdbc:postgresql://127.0.0.1:5432/sircac`.

La respuesta `{"estado":"disponible","base_datos":"conectada"}` confirma que API y PostgreSQL se comunican. El servidor escucha en todas las interfaces de red para permitir pruebas por hotspot o router; antes de usarlo con celulares habrá que limitar el acceso con el firewall de Linux Mint y definir autenticación para las rutas de sincronización.

Para generar una distribución ejecutable con sus dependencias:

```bash
./gradlew :server:installDist
```
