# Diagnóstico local

`RegistradorEventosArchivo` escribe eventos JSONL en almacenamiento privado mediante un ejecutor de un solo hilo. Rota el archivo al alcanzar 512 KiB y conserva el archivo anterior.

La interfaz de gestión ofrece exportación de diagnóstico. Revisa el contenido antes de compartirlo fuera de la caja.

Registra el módulo, nivel y mensaje útil para investigar el fallo. Evita datos personales, importes sensibles, PIN, hashes y tokens. La telemetría es local y no debe interrumpir una operación financiera.
