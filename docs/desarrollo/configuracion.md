# Configuración y pruebas

## Requisitos

- JDK compatible con el Android Gradle Plugin del proyecto. Consulta `gradle/libs.versions.toml` y la configuración de Android Studio.
- Android SDK con plataforma 37 y las herramientas de compilación que solicite Gradle.
- Un dispositivo o emulador con Android 7.0 o posterior para ejecutar la app.

## Preparar el proyecto

1. Abre la raíz del repositorio en Android Studio o utiliza el wrapper de Gradle.
2. Configura `sdk.dir` en `local.properties` si el SDK no se detecta automáticamente.
3. Para probar la integración remota, añade a ese archivo `SUPABASE_URL` con una URL HTTPS y `SUPABASE_PUBLISHABLE_KEY` con la clave publicable del proyecto.

No publiques `local.properties`. Nunca incluyas claves secretas ni `service_role` en el cliente. Sin configuración remota se puede compilar la app para uso local.

## Comandos

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

El APK de depuración se genera bajo `app/build/outputs/apk/debug/`. Las pruebas instrumentadas requieren un dispositivo conectado y se ejecutan con `./gradlew connectedDebugAndroidTest`.

## Supabase

El código del servidor está en `supabase/`. Revisa las migraciones SQL en orden y las funciones antes de desplegar cambios. La configuración de funciones está en `supabase/config.toml`. Valida emparejamiento, envío, autorización y reintentos en un proyecto de prueba antes de usar datos reales.

## Cambios en persistencia

Actualiza la versión y las migraciones de Room cuando cambie el esquema. Conserva los archivos exportados en `app/schemas/` y prueba la actualización con datos existentes. Consulta [persistencia](../referencia/persistencia.md).
