# ADR 003 · Supabase como servidor remoto

## Estado

Vigente.

## Contexto

La aplicación debe operar sin internet y reducir la infraestructura necesaria en campo.

## Decisión

Persistir primero en Room cifrado. Cuando exista conectividad y el dispositivo esté emparejado, enviar cambios mediante HTTPS a Edge Functions de Supabase. Mantener las claves administrativas en el servidor.

## Consecuencias

Cada dispositivo puede seguir trabajando sin conexión. Los dispositivos no comparten cambios entre sí durante ese período. La sincronización requiere cobertura explícita de las escrituras, acuses y manejo de conflictos. Consulta [la referencia](../referencia/sincronizacion.md) para el alcance actual.
