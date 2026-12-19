# Seguridad y sesión

La política de acceso del dominio determina qué operaciones puede ejecutar cada rol. Las pantallas deben reflejar esos permisos y los casos de uso deben validar la autorización.

## PIN

`HashPin` utiliza PBKDF2-HMAC-SHA256 con sal y 100 000 iteraciones para el formato v2. La comparación utiliza `MessageDigest.isEqual`. El almacenamiento de credenciales y del estado de intentos corresponde a los adaptadores Android.

## Sesión y operaciones sensibles

La sesión se gestiona con `GestorSesion`. La actividad principal controla el cierre por inactividad tras cinco minutos. Los cobros que alcanzan L 5 000 requieren confirmar el PIN del custodio según las reglas del caso de uso.

Consulta `PoliticaDeAcceso`, `LimitadorIntentos` y los casos de uso de seguridad para conocer los permisos y límites exactos. Nunca registres PIN, hashes ni tokens en logs.
