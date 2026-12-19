# Activación de credenciales

## Arranque

El repositorio no dispone de un escritorio administrativo autenticado. Un operador autorizado crea al primer usuario en Supabase Auth, configura su segundo factor y registra su UUID verificado en administradores_caja mediante una conexión SQL administrativa. Carga la caja y los socios con IDs estables. Inventaría las cajas de dispositivos existentes antes de validar fk_dispositivo_caja. Este procedimiento no introduce un endpoint público de arranque ni distribuye service_role.

El registro público se desactiva mediante enable_signup=false. El administrador deberá autenticarse con AAL2 antes de aprobar, revocar, asignar, desasignar, dar de baja o emitir códigos. La función credencial-admin verifica el JWT con Auth y comprueba el nivel de garantía. Las funciones SQL verifican la pertenencia del administrador a la caja.

## Emisión y activación

1. El administrador aprueba el dispositivo y asigna al socio. credencial-admin acepta APROBAR, REVOCAR, ASIGNAR, DESASIGNAR, BAJA_SOCIO y EMITIR.
2. EMITIR genera 32 bytes aleatorios y devuelve una representación base64url de 43 caracteres. Se guarda únicamente SHA-256 del código. Cada emisión anula los códigos pendientes anteriores del socio. La auditoría registra la emisión.
3. El administrador entrega el código al titular por un canal verificado, por ejemplo un QR. Caduca a los 15 minutos. No registrar códigos ni contraseñas.
4. El dispositivo envía código, socio y contraseña por HTTPS a credencial-activar usando su token opaco. El backend verifica la aprobación, aplica límites por IP, dispositivo y socio, y comprueba el código antes de ejecutar PBKDF2.
5. El backend normaliza a NFC, comprueba la longitud y el catálogo de bloqueadas, y deriva PBKDF2-HMAC-SHA256 con sal aleatoria de 16 bytes y 600.000 iteraciones. La contraseña existe transitoriamente en memoria. No registrar cuerpos, secretos ni excepciones SQL.
6. cambiar_credencial vuelve a verificar bajo bloqueo la asignación, el código, el administrador y la versión. Consume el código y guarda la auditoría en la misma transacción. El dispositivo recupera el verificador por la ruta autorizada.
7. Una versión de credencial superior invalida las sesiones locales anteriores. Una baja o desasignación elimina el verificador local al sincronizar. La revocación impide nuevas descargas.

## Requisitos de integración

- El catálogo NFC v1 está incluido en el módulo Edge bloqueadas_nfc_v1.ts y en android/res/raw/password_blocklist_nfc_v1_sha256.txt. El origen y la licencia están en catalogo/ORIGEN.md. Copiar el recurso a Android e implementar su lectura. La lista se construye una vez por instancia Edge. No requiere PASSWORD_BLOCKLIST_JSON.
- Fusionar config-propuesta.toml con config.toml. Incorporar autenticarDispositivo y leerJsonAcotado del _shared/security.ts propuesto al existente, o revisar el diff antes de copiar el archivo completo. La lectura limita el cuerpo mientras llega, incluso sin Content-Length. Así sync-pull y sync-push también exigen aprobación. sync-pair deja los dispositivos pendientes.
- La migración reemplaza consumir_codigo_emparejamiento. Al volver a vincular, invalida el token anterior, elimina la aprobación y las asignaciones, y anula los códigos pendientes del dispositivo. El administrador debe aprobar y asignar de nuevo. La caja debe existir antes de vincular.
- Los endpoints y SQL son propuestas sin desplegar. Integrar credencial-descargar, que autentica el token y llama obtener_credenciales_dispositivo con el UUID verificado. Nunca aceptar ese UUID directamente del cliente como autorización.
- El rehash remoto se eliminó. Un rehash local no debe publicarse. Un futuro rehash remoto exigirá comprobar en el backend la contraseña actual.
- La versión v3 define NFC y UTF-8. Si ya se desplegó v3 sin NFC, usar una versión nueva del formato. Probar paridad con Android antes del despliegue.
- El límite sin conexión propuesto es 14 días desde la última sincronización autenticada. Requiere implementación Android, reloj resistente a retrocesos y política de recuperación antes de aplicarlo.
- Si la respuesta de activación se pierde después de confirmar la escritura, consultar la instantánea autorizada y comprobar la versión. Una respuesta 409 o un error de transporte por sí solos no confirman si una petición anterior se completó.
- Medir PBKDF2 en el entorno Edge real. Supabase limita el tiempo de CPU por worker. Si no cabe, mover la derivación a un backend adecuado manteniendo TLS, límites y política.
- No se ha configurado un secreto de arranque ni se ha desplegado una ruta provisional. El acceso SQL inicial debe quedar bajo control administrativo y auditado por el operador.

## Comprobaciones en el entorno de destino

Se requiere un proyecto Supabase de pruebas para medir CPU por worker, observar respuestas 546, comprobar AAL1 y AAL2, ejecutar activaciones simultáneas y verificar permisos con los roles reales. Medir también las peticiones con código inválido. La duración HTTP incluye espera de red y no sustituye la medición de CPU del proveedor.

La autenticación por dispositivo autoriza la sincronización de la caja según los permisos de los endpoints existentes. Las asignaciones de credenciales limitan su descarga. Las operaciones de negocio siguen requiriendo su propia autorización.

## Paridad del catálogo

Android debe leer el recurso UTF-8 una vez, normalizar la contraseña completa a NFC y calcular SHA-256 sobre sus bytes UTF-8 para consultar el conjunto hexadecimal en minúsculas. La longitud se cuenta por puntos de código después de NFC. El recurso se encuentra en android/res/raw dentro de esta propuesta. La regla de espacios del servidor usa la expresión Unicode de JavaScript `/^\s*$/u`; la implementación Android debe reproducirla explícitamente.

El catálogo se fija a la revisión indicada en catalogo/ORIGEN.md. Una actualización requiere una nueva versión del recurso y del módulo Edge. El SHA-256 de contraseñas bloqueadas es un índice público y no sustituye PBKDF2 para almacenar credenciales.
