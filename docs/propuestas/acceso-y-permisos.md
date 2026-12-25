# Acceso y permisos

> **Propuesta, sin implementar**

## Contexto

Se espera que unas 30 personas usen SIRCAC desde sus teléfonos. Muchas no están familiarizadas con la tecnología. El acceso debe ser fácil de aprender y de repetir, sin pedir correo a los socios.

## Cómo se propone usar

### Primera vez en un teléfono

El socio recibe un código QR o un código de 8 caracteres. El código identifica al socio y su caja. El Administrador aprueba el teléfono antes de que pueda usar la app.

### Uso diario

El socio entra con su huella o con un PIN de 6 números. El PIN funciona sin internet. Los socios no necesitan una cuenta de correo.

### Cambio de teléfono o PIN olvidado

El Administrador entrega un código nuevo. Se usa el nuevo código para vincular el teléfono o recuperar el acceso.

## Qué puede hacer cada persona

- **Socio común:** consulta solo su propia información y puede pedir préstamos para sí mismo. No aprueba préstamos ni registra pagos o aportes.
- **Directiva:** consulta, registra y aprueba las operaciones que correspondan a su cargo. La aprobación de préstamos conserva los dos votos requeridos.
- **Servidor:** aplica los permisos en cada solicitud. El teléfono de un socio no descarga información de otros socios.

## Estado de una solicitud sin señal

Cuando una persona pide un préstamo sin internet, la app muestra uno de estos estados:

1. **Guardada sin enviar** — quedó en el teléfono y espera conexión.
2. **Enviada** — llegó al servidor y espera revisión.
3. **Aprobada** — la directiva completó la aprobación requerida.
4. **Rechazada** — la directiva rechazó la solicitud.

El teléfono muestra el estado que conoce. Si no hay señal, no puede mostrar una decisión nueva del servidor hasta volver a conectarse.

## Diferencias con el plan actual

Esta propuesta describe un cambio de dirección. No afirma que el plan actual ya esté implementado.

| Tema | Plan documentado actualmente | Esta propuesta | Diferencia |
| --- | --- | --- | --- |
| Acceso diario | Contraseña de al menos 15 caracteres, con acceso en línea mediante correo de Supabase y verificador local para uso sin conexión. | Huella o PIN de 6 números, disponible sin internet; el socio no usa correo. | Cambian la credencial y el paso en línea por un acceso diario más sencillo. |
| Primera vinculación | Código de emparejamiento de un solo uso asociado a una caja; el Administrador aprueba el dispositivo. | QR o código de 8 caracteres que identifica tanto al socio como a su caja; el Administrador aprueba el teléfono. | El código también identifica directamente al socio. |
| Alcance de sincronización | La sincronización y el emparejamiento se organizan por caja. El plan pide permisos por socio y cargo para las descargas. | El servidor autoriza por socio y cargo, y el teléfono de cada socio recibe solo sus propios datos. | El límite de datos descargados pasa de la caja al socio; los permisos se aplican en el servidor. |
| Permisos de operación | El plan prevé validar membresía y cargo, con permisos exactos todavía por definir. | El socio común solo consulta lo suyo y solicita préstamos propios; la directiva opera según su cargo. Se mantienen dos votos para préstamos. | Se define el alcance esperado para socio común y directiva, pendiente de precisar por cargo. |

## Pendientes antes de implementarlo

- Definir cómo proteger el PIN si el teléfono se roba o se pierde, incluidos los límites de intentos y la revocación.
- Definir cómo entra una persona cuyo teléfono no tiene lector de huella o cuya huella no funciona.
- Especificar los permisos exactos de cada cargo de la directiva.
- Diseñar cómo se aprueban, revocan y reemplazan teléfonos, y cómo se recupera el acceso sin correo.
- Acordar cómo se actualizan los estados cuando varias personas revisan una solicitud o el teléfono permanece sin conexión.

Esta página solo documenta una propuesta. No modifica el comportamiento actual, las tablas, las políticas ni la configuración de SIRCAC.
