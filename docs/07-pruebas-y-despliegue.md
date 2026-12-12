# Capítulos SIRCAC: 07. Pruebas Unitarias y Guía de Despliegue

---

## 7.1 Estrategia de Pruebas Unitarias en JVM

La suite de pruebas unitarias de SIRCAC se ejecuta directamente en la JVM (`./gradlew testDebugUnitTest`) sin requerir emuladores:

- **Fakes en Memoria**: `FakeSocioRepository`, `FakePrestamoRepository`, `FakeAporteRepository` y `FakeReloj` aíslan por completo las pruebas de la base de datos y de la red.
- **Caracterización Financiera**: Verifica el cálculo exacto de cuotas planas, la cancelación tras 10 pagos y la prelación de cobros (Mora $\rightarrow$ Interés $\rightarrow$ Capital).
- **Control de Roles en ViewModels**: Valida el quórum de aprobación del comité de créditos y la exigencia de PIN para cobros $\ge \text{L } 5,000.00$.

---

## 7.2 Comandos de Compilación y Despliegue

### 1. Compilación
```bash
# Compilar APK de depuración
./gradlew app:assembleDebug

# Compilar APK de producción con R8
./gradlew app:assembleRelease

# Ejecutar suite de pruebas unitarias
./gradlew testDebugUnitTest
```

### 2. Puesta en Marcha Inicial
1. Instalar la aplicación en el dispositivo del Administrador / Presidente.
2. Mantener presionado el título **"SIRCA"** en la pantalla de login durante **5 segundos** para desbloquear el registro de nueva caja rural.
3. Registrar la institución y el Administrador Fundador.
4. Crear el PIN de seguridad de 4 a 6 dígitos e iniciar operaciones.

---

[Anterior](06-recibos-y-exportaciones.md) | [Índice](README.md) | [Siguiente](08-modulo-actividades.md)
