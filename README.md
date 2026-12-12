# SIRCAC — Sistema de Información y Registro para Cajas Rurales

Plataforma móvil Offline-First desarrollada para la administración financiera integral de **Cajas Rurales de Ahorro y Crédito** en comunidades urbanas y rurales.

---

## 📚 Documentación Técnica Oficial

Toda la especificación técnica, manuales de arquitectura y registros de decisión están centralizados en la carpeta [`docs/`](docs/README.md):

- 📖 **[Índice Maestro de Documentación](docs/README.md)**
- 🏛️ **[Capítulo 01: Arquitectura General y Stack](docs/01-arquitectura-y-stack.md)**
- 💰 **[Capítulo 02: Reglas Financieras y Préstamos](docs/02-reglas-financieras-y-prestamos.md)**
- 🔐 **[Capítulo 03: Permisos RBAC, PIN y Sesión](docs/03-permisos-pin-y-sesion.md)**
- 🗄️ **[Capítulo 04: Almacenamiento Local y Room](docs/04-almacenamiento-local-y-room.md)**
- 🛜 **[Capítulo 05: Sincronización Híbrida](docs/05-sincronizacion-hibrida.md)**
- 📄 **[Capítulo 06: Recibos y Exportaciones](docs/06-recibos-y-exportaciones.md)**
- 🧪 **[Capítulo 07: Pruebas y Despliegue](docs/07-pruebas-y-despliegue.md)**
- 🎟️ **[Capítulo 08: Módulo de Actividades](docs/08-modulo-actividades.md)**
- ⚖️ **[ADR 001: Núcleo de Dominio en Java Puro](docs/adr/001-nucleo-java-puro.md)**
- ⚖️ **[ADR 002: Sincronización Híbrida Hotspot](docs/adr/002-sincronizacion-hibrida-hotspot.md)**

---

## 🏗️ Arquitectura y Seguridad
- **Dominio y Core (100% Java Puro)**: Lógica de negocio y matemática financiera portable a Escritorio (JavaFX) y Web (Spring Boot).
- **Inyección de Dependencias**: Inyección manual centralizada en `AppContainer.kt`.
- **Persistencia Segura**: Room Database cifrada con SQLCipher (AES-256) y protección de claves mediante Android Keystore.
- **Presentación (Kotlin + Jetpack Compose)**: Interfaces reactivas bajo Material Design 3.
- **Autenticación**: Hasheo de PIN con PBKDF2-HMAC-SHA256 (`v2$100000$`) y protección contra fuerza bruta.
