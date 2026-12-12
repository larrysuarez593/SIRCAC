# ADR 001: Núcleo de Dominio y Core en Java Puro (Multiplataforma JVM)

- **Estatus**: Aceptado
- **Fecha**: 2025-02-27
- **Autores**: Equipo de Arquitectura SIRCAC
- **Categoría**: Arquitectura / Portabilidad

---

## 1. Contexto y Problema

SIRCAC (*Sistema de Información y Registro para Cajas Rurales*) administra transacciones financieras sensibles (aportes, créditos, préstamos, tabla de amortización, devengo de mora, reglas de quórum y políticas de acceso RBAC).

Aunque la aplicación cliente primaria se ejecuta en Android, los requerimientos del proyecto exigen que el motor de negocio sea portable en el futuro hacia:
1. **Cliente de Escritorio**: Aplicación nativa JavaFX para estaciones fijas en la oficina central de la Caja Rural.
2. **Servidor Backend / Web**: API REST desarrollada con Spring Boot para reportería institucional y consolidación remota.

Si la capa de negocio (`domain/`) o utilidades de core (`core/util/`) contuvieran referencias a Android (`android.content.Context`, `androidx.room`, `Jetpack Compose` o sintaxis exclusiva de Kotlin coupled con bibliotecas de Android), la reutilización del código en entornos JVM no-Android resultaría imposible sin duplicar la lógica.

---

## 2. Decisión Arquitectónica

Se establece la siguiente restricción estricta de diseño:

1. **`core/util/` y `domain/` se mantienen 100% en Java Puro (Java Standard Edition)**.
   - Prohibido importar `android.*`, `androidx.*`, `com.google.android.*`, `Room`, `SQLCipher` o `Compose`.
   - Prohibido crear archivos `.kt` en `domain/` y `core/util/`. Todos los modelos, interfaces de repositorio, casos de uso, reglas financieras y seguridad en `domain/` deben escribirse en `.java`.
2. **Tipos Estándar y Precisión Financiera**:
   - Para cálculos monetarios se utiliza exclusivamente `java.math.BigDecimal` con redondeo defensivo `RoundingMode.HALF_UP` a 2 decimales, encapsulado en `Dinero.java`.
   - Se emplean colecciones nativas de Java (`java.util.List`, `java.util.Map`, `java.util.Optional`, `java.util.Set`).
3. **Desacoplamiento de la Persistencia y la UI**:
   - Las interfaces de repositorios (`RepositorioSocios`, `RepositorioPrestamos`, `RepositorioMovimientosCaja`, etc.) se definen en `domain/model/` en Java puro.
   - Las implementaciones concretas para Android (`RepositorioSociosRoom`, `AppDatabase`, `SocioDao`, `SocioEntity`) residen en `data/local/`.
   - La capa de presentación Compose y los ViewModels residen en `ui/` en Kotlin.

---

## 3. Consecuencias y Evaluación

| Aspecto | Beneficio / Impacto |
| :--- | :--- |
| **Portabilidad Total** | Los paquetes `domain/` y `core/util/` se pueden compilar como una librería JAR pura e importar sin modificaciones en JavaFX o Spring Boot. |
| **Pruebas Unitarias Ultra Rápidas** | Las pruebas de matemática financiera (`FinanzasCaracterizacionTest`), reglas de quórum y políticas de acceso se ejecutan directamente en la JVM en milisegundos sin necesidad de Robolectric ni emuladores Android. |
| **Aislamiento de Cambios** | Los cambios en las librerías de UI de Android (e.g. migración Compose/Material) no impactan en absoluto las reglas contables o el ciclo de vida del préstamo. |
| **Compromiso / Restricción** | No se pueden aprovechar las características sintácticas de Kotlin (`data class`, `coroutines` directas dentro del dominio Java). La asincronía en la UI se gestiona envolviendo las llamadas de casos de uso dentro de `viewModelScope` en la capa `ui/`. |

---

## 4. Referencias y Código Real

- Modelo de dominio: [`Socio.java`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/domain/model/Socio.java)
- Modelo de préstamo y transiciones: [`Prestamo.java`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/domain/model/Prestamo.java), [`TransicionesPrestamo.java`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/domain/model/TransicionesPrestamo.java)
- Utilidad monetaria: [`Dinero.java`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/core/util/Dinero.java)
- Inyección manual de dependencias: [`AppContainer.kt`](file:///home/larry/Escritorio/sircac/SIRCAC/app/src/main/java/com/larrysuarez/sirca/core/di/AppContainer.kt)

---
[Regresar al Índice de Documentación](../README.md)
