# Capítulos SIRCAC: 03. Permisos RBAC, Hashing de PIN y Sesión

---

## 3.1 Matriz de Control de Acceso (RBAC)

La autorización en SIRCAC está gobernada por la clase `PoliticaDeAcceso.java` y el enum de permisos `Permiso.kt`.

### 1. Catálogo de Permisos
- `GESTIONAR_SOCIOS`: Registrar, editar o desactivar socios y asignar cargos.
- `REGISTRAR_AHORROS`: Recibir depósitos y aportaciones.
- `GESTIONAR_PRESTAMOS`: Crear solicitudes de crédito.
- `APROBAR_CREDITO`: Emitir votos de aprobación en el Comité.
- `RESPALDAR_DATOS`: Exportar o restaurar backups locales.
- `CONFIGURAR_CAJA`: Editar datos institucionales (nombre, RTN, dirección).
- `VALIDAR_EXPEDIENTE`: Pasar préstamos a `EN_PAPELEO` o anularlos.
- `DESEMBOLSAR`: Entregar efectivo de créditos aprobados.
- `CUSTODIAR_EFECTIVO`: Registrar pagos y transferir efectivo entre directivos.
- `VER_REPORTES`: Consultar arqueos, reportes PDF/CSV y libros contables.

### 2. Asignación de Roles Institucionales
- **Presidente / Vicepresidente**: Permisos operativos completos + validación de expedientes.
- **Tesorero**: Permisos operativos completos + desembolsos y custodia de efectivo.
- **Comité de Crédito**: Permiso exclusivo `APROBAR_CREDITO`.
- **Comité de Fiscalización**: Permiso exclusivo `VER_REPORTES`.
- **Secretario / Socio Común**: Consulta exclusiva de su perfil, saldo e historial personal.

---

## 3.2 Esquema Criptográfico de PIN (`HashPin.java`)

Los PINs de seguridad se almacenan utilizando **PBKDF2-HMAC-SHA256** con una sal aleatoria única de 16 bytes y **100,000 iteraciones**:

$$\text{Hash} = \text{"v2\$100000\$"} + \text{PBKDF2-HMAC-SHA256}(\text{PIN}, \text{Sal}, 100000)$$

- **Comparación en Tiempo Constante**: Se utiliza `MessageDigest.isEqual` para prevenir ataques de canal lateral (timing attacks).
- **Complejidad**: Se exigen de 4 a 6 dígitos numéricos, rechazando patrones triviales (`0000`, `1234`, etc.).

---

## 3.3 Protección contra Fuerza Bruta y Biometría

- **Limitador de Intentos**: Almacenado en `AlmacenIntentosPinCifrado`. Bloquea temporalmente tras 3 intentos fallidos de PIN (30s) o 5 intentos de inicio de sesión (60s), empleando `minOf` para inmunidad ante manipulación del reloj del sistema.
- **Autenticación Biométrica**: Integrada con `androidx.biometric.BiometricPrompt` exigiendo biometría fuerte (`BIOMETRIC_STRONG`).

---

## 3.4 Registro Oculto de Nueva Caja Rural (Gesto de 5 Segundos)

Para prevenir la creación pública de cajas, el formulario de registro está oculto en la pantalla de login. El usuario debe mantener presionado el título `"SIRCA"` durante **5 segundos ininterrumpidos** (`pointerInput` con timeout de 5000ms) para desbloquear el modo de registro institucional.

---

[Anterior](02-reglas-financieras-y-prestamos.md) | [Índice](README.md) | [Siguiente](04-almacenamiento-local-y-room.md)
