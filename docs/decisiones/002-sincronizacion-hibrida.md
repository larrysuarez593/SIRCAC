# ADR 002 · Sincronización híbrida con hotspot

## Estado

Histórica. Sustituida por [ADR 003](003-supabase-directo.md).

## Contexto

La conectividad limitada motivó una propuesta de intercambio mediante una laptop en una red Wi-Fi local, con replicación posterior a Supabase.

## Decisión histórica

Se planteó un servidor local en el hotspot y una ruta directa a Supabase cuando hubiera internet.

## Consecuencias

La propuesta requería mantener un servidor y un mecanismo de descubrimiento adicionales. El diseño actual conserva la operación local en cada dispositivo y utiliza Supabase como único servidor remoto.
