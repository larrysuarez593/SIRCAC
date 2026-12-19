# Credenciales sincronizadas para acceso sin conexión

Se propone un verificador local PBKDF2-HMAC-SHA256 con sal aleatoria y formato v3. La entrada usa NFC y UTF-8. La versión de credencial aumenta al cambiar la contraseña. Los dispositivos aprobados reciben solo verificadores de socios asignados.

El alta y el restablecimiento requieren un código de un solo uso emitido por un administrador con AAL2. El backend recibe transitoriamente la contraseña por TLS para imponer la política y derivar el verificador. No se guardan ni registran contraseñas o códigos. El catálogo de contraseñas bloqueadas debe coincidir con el de Android.

Se retira el rehash remoto sin prueba de conocimiento. Una versión sin conexión no conoce revocaciones recientes. La vigencia offline propuesta es de 14 días y necesita implementación y pruebas en Android. El arranque inicial utiliza acceso administrativo controlado a Supabase.

El catálogo público de contraseñas bloqueadas se distribuye como SHA-256 de entradas NFC. La instancia Edge construye un conjunto en memoria al primer uso. Android deberá usar el mismo recurso. La revisión de origen y la licencia se conservan en catalogo/ORIGEN.md.

Cada emparejamiento deja el dispositivo pendiente y elimina las asignaciones anteriores. Una nueva aprobación y asignación son necesarias para descargar credenciales.

La derivación usa WebCrypto. El coste de CPU y la compatibilidad del entorno Edge se medirán en Supabase antes del despliegue.
