# Índice Maestro de Documentación — SIRCAC

Bienvenido al centro de documentación técnica y de arquitectura del **Sistema de Información y Registro para Cajas Rurales (SIRCAC)**.

---

## 📑 Tabla de Contenidos

### Capítulos de Especificación y Arquitectura
1. [01. Arquitectura General y Stack Tecnológico](01-arquitectura-y-stack.md)
2. [02. Reglas Financieras, Amortización y Ciclo de Préstamos](02-reglas-financieras-y-prestamos.md)
3. [03. Permisos RBAC, Hashing de PIN y Sesión](03-permisos-pin-y-sesion.md)
4. [04. Almacenamiento Local, Room y Migraciones](04-almacenamiento-local-y-room.md)
5. [05. Sincronización Híbrida y Respaldos](05-sincronizacion-hibrida.md)
6. [06. Recibos, Documentos y Exportaciones](06-recibos-y-exportaciones.md)
7. [07. Pruebas Unitarias y Guía de Despliegue](07-pruebas-y-despliegue.md)
8. [08. Módulo de Actividades y Recaudación](08-modulo-actividades.md)
9. [09. Telemetría y Logs Locales (Propuesta)](09-telemetria-y-logs-locales.md)
10. [10. Contrato de Sincronización con Supabase (Propuesta)](10-contrato-sincronizacion-supabase.md)
11. [11. Propuestas de Ampliación Funcional](11-propuestas-funcionales.md)

### Registros de Decisión Arquitectónica (ADR)
- [ADR 001: Núcleo de Dominio y Core en Java Puro (Multiplataforma JVM)](adr/001-nucleo-java-puro.md)
- [ADR 002: Arquitectura de Sincronización Híbrida (Hotspot Local + Supabase Fallback)](adr/002-sincronizacion-hibrida-hotspot.md)

---

## 🏛️ Diagrama de Arquitectura Global

```mermaid
graph TD
    subgraph UI_Layer [Capa UI - Kotlin + Jetpack Compose]
        COMP[Composables: Screens & Dialogs]
        VM[ViewModels + StateFlow]
    end

    subgraph DI_Layer [Inyección de Dependencias]
        APP_CONT[AppContainer: Composition Root Manual]
    end

    subgraph Domain_Layer [Capa Dominio & Core - 100% Java Puro]
        MODEL[Modelos: Socio, Prestamo, Aporte, Arqueo]
        FINANZA[Matemática Financiera: CalculadoraCuota, ImputadorPago, DevengoMora]
        USECASE[Casos de Uso: RegistrarAporte, RealizarArqueo, RegistrarPago]
        REPO_INT[Interfaces de Repositorio]
        SECURITY[Seguridad: PoliticaDeAcceso, HashPin, LimitadorIntentos]
    end

    subgraph Data_Layer [Capa Datos - Room + SQLCipher]
        ROOM[AppDatabase + DAOs + Mappers + Room Entities]
        SEC_MGR[AlmacenPreferenciasCifradas + ClaveSqlCipher]
    end

    COMP --> VM
    VM --> USECASE
    USECASE --> REPO_INT
    USECASE --> FINANZA
    USECASE --> SECURITY
    APP_CONT --> ROOM
    APP_CONT --> USECASE
    ROOM ..|> REPO_INT
```

---

## 🚀 Guía Rápida de Inicio

### 1. Requisitos del Entorno
- Android Studio (última versión estable con soporte AGP 8.x).
- JDK 17 o JDK 21 configurado en el proyecto.

### 2. Comandos Útiles de Gradle
```bash
# Compilar APK de depuración (Debug)
./gradlew app:assembleDebug

# Compilar APK de producción optimizado (Release)
./gradlew app:assembleRelease

# Ejecutar la suite completa de pruebas unitarias en JVM
./gradlew testDebugUnitTest
```

### 3. Puesta en Marcha en Dispositivo
1. Instala la aplicación en tu emulador o dispositivo físico.
2. En la pantalla de login, **mantén presionado el título "SIRCA" durante 5 segundos** para desbloquear el formulario secreto de registro institucional.
3. Registra la Caja Rural y tu cuenta de Administrador Fundador.
4. Establece tu PIN de seguridad de 4 a 6 dígitos.
