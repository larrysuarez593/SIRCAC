# ADR 001 · Dominio Java independiente

## Estado

Aceptada.

## Contexto

Las reglas financieras deben poder probarse y reutilizarse sin Android.

## Decisión

Mantener los modelos, contratos y casos de uso en Java dentro del módulo `domain`. Los adaptadores Android viven en `app`. La compatibilidad de compilación del dominio se configura en `domain/build.gradle.kts`.

## Consecuencias

El dominio puede compilarse como biblioteca JVM. Los adaptadores deben convertir sus entidades a modelos de dominio y el cableado de dependencias permanece en la aplicación.
