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

- Provisionar PASSWORD_BLOCKLIST_JSON con un catálogo real y versionado de al menos 10.000 contraseñas completas. Formato {"version":"nfc-v1","entradas":[...]}. Distribuir el mismo catálogo a Android. El alta falla cerrada si falta o es inválido. Evaluar el tamaño admitido por la configuración de secretos del proyecto antes de desplegar.
- Fusionar config-propuesta.toml con config.toml. Sustituir únicamente la función autenticarDispositivo del _shared/security.ts existente por su versión propuesta, o revisar el diff antes de copiar el archivo completo. Así sync-pull y sync-push también exigen aprobación. sync-pair deja los dispositivos pendientes.
- Los endpoints y SQL son propuestas sin desplegar. Integrar credencial-descargar, que autentica el token y llama obtener_credenciales_dispositivo con el UUID verificado. Nunca aceptar ese UUID directamente del cliente como autorización.
- El rehash remoto se eliminó. Un rehash local no debe publicarse. Un futuro rehash remoto exigirá comprobar en el backend la contraseña actual.
- La versión v3 define NFC y UTF-8. Si ya se desplegó v3 sin NFC, usar una versión nueva del formato. Probar paridad con Android antes del despliegue.
- El límite sin conexión propuesto es 14 días desde la última sincronización autenticada. Requiere implementación Android, reloj resistente a retrocesos y política de recuperación antes de aplicarlo.
- Medir PBKDF2 en el entorno Edge real. Supabase limita el tiempo de CPU por worker. Si no cabe, mover la derivación a un backend adecuado manteniendo TLS, límites y política.
- No se ha configurado un secreto de arranque ni se ha desplegado una ruta provisional. El acceso SQL inicial debe quedar bajo control administrativo y auditado por el operador.
