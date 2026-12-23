# Distribución y actualizaciones

SIRCAC se encuentra en desarrollo (sin producción ni versión `1.0.0`). Cuando esté listo, lo usarán alrededor de **30 personas** en Android. No se distribuirá en Google Play Store: la distribución será directa mediante **GitHub Releases**, una página web con el mismo enlace y, opcionalmente, tiendas gratuitas alternativas como espejos.

---

## 1. Canales de distribución y variantes de compilación

### Canal principal y espejos

- **Canal principal**: **GitHub Releases** del repositorio oficial, publicando en cada release:
  - APK firmado (`SIRCAC-<versionName>-directo.apk`).
  - Manifiesto `version.json`.
  - Archivo de sumas `SHA-256` (`SHA256SUMS.txt` o `.sha256`).
- **Página web**: enlaza directamente al mismo APK y `version.json` de GitHub Releases (sin re-alojar ni volver a firmar el binario).
- **Tiendas gratuitas opcionales** (p. ej. F-Droid / IzzyOnDroid / otras): solo como espejos, **siempre firmadas con la MISMA keystore** para no romper actualizaciones ni verificación de firma. Si una tienda exige re-firmar con su propia clave, no se usará como espejo intercambiable con el canal directo.

### Variantes de compilación (`productFlavors`)

| Variante | Actualizador integrado | Uso previsto |
| --- | --- | --- |
| `directo` | **Sí** (consulta `version.json`, descarga, verifica e instala) | GitHub Releases y página web |
| `tienda` | **No** (deshabilitado en compilación; sin permiso `REQUEST_INSTALL_PACKAGES`) | Tiendas gratuitas que gestionan sus propias actualizaciones |

Ambas variantes comparten el mismo `applicationId` y **la misma firma de release**, de modo que los datos locales permanecen compatibles.

---

## 2. Contrato de `version.json`

URL fija del canal principal:

```text
https://github.com/larrysuarez593/SIRCAC/releases/latest/download/version.json
```

Ejemplo de estructura:

```json
{
  "versionCode": 102,
  "versionName": "1.0.2",
  "apkUrl": "https://github.com/larrysuarez593/SIRCAC/releases/download/v1.0.2/SIRCAC-1.0.2-directo.apk",
  "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
  "minVersionCode": 100,
  "notas": "Correcciones de sincronización y mejoras en respaldo cifrado."
}
```

### Reglas de campos

- `versionCode` (entero positivo): identificador monotónico usado para decidir si hay actualización.
- `versionName` (texto): versión legible para el usuario.
- `apkUrl` (texto): URL **exclusivamente `https://`** apuntando al APK de GitHub Releases.
- `sha256` (texto): digest hexadecimal en minúsculas de 64 caracteres del APK exacto publicado.
- `minVersionCode` (entero positivo): versión mínima aceptada por el servidor de sincronización.
- `notas` (texto): resumen breve y claro para el usuario final (sin detalles internos ni secretos).

---

## 3. Comportamiento del cliente Android (`directo`)

### Comprobación de nuevas versiones

- **Automática periódica**: `WorkManager` cada **12–24 horas**.
- **Al abrir la app**: comprobación ligera si no hay una revisión reciente en caché.
- **Manual**: botón "Buscar actualizaciones" en Configuración / Gestión.
- **Red**: opción **"Solo Wi-Fi" activada por defecto** (el usuario puede permitir datos móviles explícitamente). La comprobación manual también respeta o advierte sobre uso de datos.

### Descarga segura

- Solo acepta conexiones **HTTPS** (sin redirecciones a `http://`).
- Solo descarga si `version.json.versionCode > BuildConfig.VERSION_CODE`.
- Descarga a una **carpeta privada de la app** (p. ej. `noBackupFilesDir/actualizaciones/`), no al almacenamiento público compartido.
- Soporta **reanudación** (`Range` / archivo temporal `.part`) para redes inestables.
- **Borra el APK** automáticamente:
  - Después de completar la instalación (o al iniciar la nueva versión si el archivo temporal sigue presente).
  - Inmediatamente si falla la verificación de integridad o firma.
  - Al descartar una versión sustituida por una más nueva.

---

## 4. Verificación antes de ofrecer la actualización

Antes de mostrar cualquier pop-up al usuario, la app debe comprobar:

1. **Integridad (SHA-256)**: calcular el SHA-256 del APK descargado en streaming y compararlo en tiempo constante con `version.json.sha256`.
2. **Identidad (certificado de firma)**: leer el certificado del APK descargado mediante `PackageManager` (`GET_SIGNING_CERTIFICATES` en API 28+, `GET_SIGNATURES` en API 24–27) y confirmar que **coincide exactamente** con el certificado de la app instalada actualmente.

Si **cualquiera** de las dos verificaciones falla:
- Eliminar el archivo descargado de inmediato.
- **No mostrar el pop-up** de actualización.
- Registrar un evento de diagnóstico local **sin** datos sensibles ni rutas privadas completas.

---

## 5. Experiencia de usuario e instalación

- **Momento del pop-up**: mostrar el diálogo **SOLO** cuando el APK ya está descargado y verificado.
- **Bloqueo durante operaciones críticas**: no mostrar el pop-up durante un **desembolso**, un **arqueo** o una **sincronización** activa; posponer hasta terminar la operación.
- **Texto del pop-up**:
  - Mostrar versión nueva (`versionName`) y `notas`.
  - Avisar claramente que **Android mostrará su propia pantalla de confirmación** para completar la instalación.
- **Permiso de fuentes desconocidas**: la primera vez, si `canRequestPackageInstalls()` es `false`, guiar al usuario al ajuste del sistema ("Instalar apps desconocidas") antes de iniciar la instalación.
- **Instalador**: usar `PackageInstaller` (`Session`) desde el APK ya verificado; evitar `ACTION_VIEW` directo sobre rutas `file://`.
- **Respaldo previo obligatorio**: antes de lanzar la sesión de instalación, generar un **respaldo local cifrado automático** de la base de datos. Si el respaldo falla, informar y permitir reintentar antes de actualizar.

---

## 6. Compatibilidad mínima (`minVersionCode`) y sin degradaciones

### Enforcement en el servidor

- El cliente envía su `versionCode` en las solicitudes a `sync-pair`, `sync-push`, `sync-pull` y futuras funciones de sync (por ejemplo, cabecera `X-Sircac-Version-Code` o campo documentado en el contrato).
- El servidor mantiene el `minVersionCode` vigente y **rechaza** versiones inferiores con un código de error claro y estable (por ejemplo, HTTP `426 Upgrade Required` con `{ "codigo": "VERSION_OBSOLETA", "minVersionCode": <n> }`).
- Al recibir ese error, la app detiene la sincronización sin borrar datos locales ni cambios pendientes e invita al usuario a actualizar.

### Política de no degradación (sin downgrade)

- No se permite instalar un `versionCode` inferior al instalado.
- Si una versión publicada contiene un fallo grave:
  1. Retirar/marcar el release defectuoso en GitHub Releases si aún no debe descargarse.
  2. Publicar una **versión correctiva con `versionCode` mayor** (aunque revierta cambios de código).
  3. Subir `minVersionCode` en el servidor solo cuando la versión corregida ya esté disponible y verificada.

---

## 7. Custodia de claves, proceso de release e incidentes

### Custodia de la keystore

- La keystore de release **nunca** se sube al repositorio Git ni se comparte por chat o correo.
- Mantener **al menos dos copias cifradas** en ubicaciones separadas y fuera de línea (por ejemplo, disco cifrado local + resguardo cifrado secundario), con contraseñas fuertes en un gestor de contraseñas.
- Habilitar **verificación en dos pasos (2FA)** en la cuenta de GitHub y guardar los códigos de recuperación fuera de línea.
- **Quién publica**: únicamente el desarrollador/Administrador del sistema.

### Proceso de release firmado

1. Verificar en CI que pasan `testDebugUnitTest`, `lint`, pruebas Deno y pruebas SQL/pgTAP.
2. Incrementar `versionCode` (siempre mayor al anterior) y `versionName`.
3. Compilar la variante `directo` (y `tienda` si aplica) con R8 activado y sin logs de depuración.
4. Firmar con la keystore de release y verificar con `apksigner verify --print-certs <apk>`.
5. Calcular el SHA-256 (`sha256sum <apk>`).
6. Probar instalación y actualización desde `N-1` a `N` con datos de prueba.
7. Generar `version.json` con el hash exacto, URL HTTPS y notas.
8. Crear el tag y publicar el Release en GitHub con APK, `version.json` y archivo SHA-256.
9. Confirmar que `https://github.com/larrysuarez593/SIRCAC/releases/latest/download/version.json` responde correctamente y la app detecta la versión.

### Rotación y respuesta a incidentes

- **Rotación planificada**: Android solo permite actualizar con la misma firma salvo rotación mediante *APK Signature Scheme v3* (`lineage`). Planificarlo únicamente si es necesario y probarlo en todos los niveles de API soportados (`minSdk = 24` requiere compatibilidad cuidadosa).
- **Compromiso de la keystore**:
  1. Revocar el acceso de distribución y advertir de inmediato a las ~30 personas usuarias que **no instalen** nuevos APK hasta nuevo aviso.
  2. Generar una nueva keystore y coordinar una migración controlada con respaldo cifrado previo y reinstalación verificada (asistida por el Administrador).
  3. Revisar historial de releases y logs del servidor.
- **Compromiso de la cuenta de GitHub**:
  1. Recuperar la cuenta, cambiar contraseña, rotar tokens/SSH keys y revisar sesiones y colaboradores.
  2. Auditar releases, tags y workflows creados durante la ventana comprometida.
  3. Verificar que los hashes SHA-256 de los APK publicados coincidan con los binarios compilados localmente con la keystore legítima (un atacante sin la keystore no puede firmar un APK válido aceptado por el actualizador).
  4. Reemitir `version.json` y notificar a los usuarios si algún release fue alterado.

---

## 8. Matriz de pruebas del actualizador

Antes de habilitar el actualizador para la versión `1.0.0`, validar y registrar resultados de:

| Escenario | Resultado esperado |
| --- | --- |
| Actualización de `N-1` a `N` con datos reales de prueba | Respaldo cifrado creado antes de instalar; datos, saldos y cola pendientes intactos tras actualizar; APK temporal eliminado. |
| APK corrupto o truncado | Falla verificación SHA-256, se borra el archivo, no se muestra pop-up. |
| `sha256` incorrecto en `version.json` | Falla verificación, se borra el archivo, no se muestra pop-up. |
| APK firmado con otra clave | Falla verificación de certificado, se borra el archivo, no se muestra pop-up. |
| Sin espacio en disco | Descarga abortada de forma segura sin afectar la app ni la base de datos local; mensaje claro al reintentar. |
| Sin red a mitad de descarga | Reanuda con `Range` al recuperar conectividad (respetando "solo Wi-Fi") y solo ofrece el pop-up al terminar y verificar. |
| Versión obsoleta (`< minVersionCode`) | El servidor rechaza con `VERSION_OBSOLETA` y la app conserva datos locales y pide actualizar. |
| Desembolso, arqueo o sync en curso | El pop-up no interrumpe la operación; aparece solo al finalizar. |
| Primera instalación (sin permiso) | Guía al ajuste "Instalar apps desconocidas" y continúa el flujo al regresar. |
| Variante `tienda` | No incluye lógica de autodescarga ni solicita permiso `REQUEST_INSTALL_PACKAGES`. |
