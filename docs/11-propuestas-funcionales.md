# 11. Propuestas de ampliación funcional

> **Estado:** propuestas para evaluación. Este capítulo describe posibles ampliaciones; no implica que estén implementadas ni modifica las reglas financieras vigentes.

## 11.1 Alcance actual

La documentación y los módulos actuales de SIRCAC cubren el registro de socios, aportes, solicitudes y pagos de préstamos, caja y custodia de efectivo, arqueos, actividades de recaudación, recibos, exportaciones y respaldos. La aplicación está diseñada para operar offline-first.

Las propuestas siguientes buscan facilitar el seguimiento individual, la evaluación de créditos y la rendición de cuentas de la caja. Los registros financieros nuevos deben conservar trazabilidad, permisos por cargo, respaldo y operación local sin conexión.

## 11.2 Propuestas

### A. Estado de cuenta y libreta digital del socio

Mostrar en una ficha los aportes, préstamos, cuotas, pagos, saldos y recibos del socio, ordenados por fecha. Permitir generar una libreta imprimible o PDF y exportar un estado de cuenta para entregar al socio.

- Cada movimiento debe enlazar al registro que lo originó y conservar fecha, usuario responsable y comprobante cuando exista.
- El saldo mostrado debe derivarse del historial registrado, no de una edición manual del total.
- La libreta digital complementaría los libros físicos si la caja decide mantenerlos.

### B. Evaluación documentada de solicitudes de crédito

Ampliar el expediente de préstamo con destino, ingresos o fuente de pago, capacidad de pago, referencias, garantías y observaciones del Comité de Crédito. Permitir que el comité registre el análisis y consulte la cartera antes de votar.

- Mantener el quórum y las reglas de aprobación ya definidos para SIRCAC.
- Registrar quién agregó o modificó cada dato y cuándo.
- Hacer configurables los campos y criterios conforme al reglamento de cada caja.

### C. Seguimiento de cuotas y mora

Crear una agenda de cuotas próximas y vencidas, con filtros por fecha y socio, días de atraso y saldo pendiente. Permitir registrar gestiones de cobro y compartir un recordatorio por WhatsApp u otro canal elegido.

- Los avisos son recordatorios; no registran pagos ni alteran el cálculo de mora.
- La información y los mensajes deben poder consultarse en el dispositivo sin conexión.
- Los textos compartidos deben mostrar solo los datos necesarios y ser revisados antes de enviarse.

### D. Asambleas, actas y acuerdos

Registrar asambleas y reuniones de directiva o comités: fecha, agenda, asistencia, acuerdos, responsables, plazos y estado de seguimiento. Añadir votaciones cuando el reglamento interno lo permita, conservando participantes y resultado.

Esta función apoyaría la estructura de asamblea, junta directiva y junta de vigilancia descrita en materiales hondureños sobre cajas rurales. ([Manual de Desarrollo Comunitario y Asociativismo](https://reditc.org.hn/wp-content/uploads/2025/10/MANUAL-DE-DESARROLLO-COMUNITARIO-Y-ASOCIATIVISMO.-2.pdf); [procedimiento de DICTA para cajas rurales, 2025](https://dicta.gob.hn/files/02.-PR-Cajas-Rurales-2025_0001.pdf))

### E. Cierre contable y rendición de cuentas

Preparar informes por período con ingresos, egresos, saldos, cartera de préstamos, aportes y conciliación de efectivo. Permitir generar un paquete de cierre en PDF/CSV para revisión de directiva, junta de vigilancia o asamblea.

- Definir claramente qué operaciones entran en cada informe y evitar mezclar actividades con préstamos y aportes, según la separación contable ya descrita en el módulo de actividades.
- Incluir saldos iniciales y finales, fecha de corte y detalle de movimientos.
- Una etapa futura podría evaluar un libro contable general y estados financieros, con reglas aprobadas por la caja.

Los sistemas para cooperativas suelen contemplar libro mayor, reportes financieros, gestión de liquidez y trazabilidad de operaciones. ([Guía para sistemas de ahorro y crédito cooperativo](https://www.ushirika.go.tz/uploads/ACQUIRING_OR_DEVELOPING_A_CORE_BANKING_SYSTEM_FOR_SACCOS_GUIDELINES.pdf))

### F. Productos y reglas de ahorro configurables

Si la caja ofrece distintas modalidades, permitir definirlas por separado: aportación, ahorro programado u otro producto aprobado. Configurar condiciones como frecuencia, retiro, saldo mínimo y tasa, cuando aplique.

- No asumir que toda caja paga intereses ni aplicar tasas predeterminadas.
- Cada producto debe contar con su reglamento y tratamiento contable aprobado.
- Los cambios de reglas deben tener fecha efectiva y rastro de auditoría; no deben recalcular movimientos históricos silenciosamente.

### G. Perfil productivo y calendario estacional

Agregar al expediente del socio información opcional sobre actividad económica, temporadas de ingreso y destino productivo del crédito. Usarla como contexto para evaluar fechas y capacidad de pago, especialmente en actividades agrícolas.

- Mantener estos datos separados de las decisiones automáticas: el comité conserva la responsabilidad de evaluar y aprobar.
- La caja define qué información recopila y quién puede consultarla.

La FAO describe la relación de las cajas rurales hondureñas con el ahorro local, el financiamiento productivo y las economías comunitarias. ([FAO Honduras: buenas prácticas para la seguridad alimentaria y nutricional](https://www.fao.org/fileadmin/user_upload/faoweb/honduras/docs/buenas_practicas_para_la_SAN.pdf))

## 11.3 Priorización sugerida

1. **Estado de cuenta del socio:** reutiliza los movimientos existentes y aporta transparencia inmediata.
2. **Agenda de cuotas y mora:** ayuda a organizar el seguimiento sin cambiar las reglas de cálculo de préstamos.
3. **Actas y acuerdos:** documenta decisiones y responsabilidades de los órganos de la caja.
4. **Cierre contable:** requiere acordar formatos y criterios de conciliación antes de implementarse.
5. **Evaluación de crédito, ahorro configurable y perfil productivo:** definir primero políticas y campos con las cajas usuarias.

## 11.4 Criterios para evaluar e implementar

- Confirmar el problema y las reglas con directiva, socios y órganos de fiscalización de las cajas usuarias.
- Mantener operación offline-first; las funciones no deben requerir conectividad para registrar operaciones locales.
- Proteger datos personales y limitar su acceso según permisos. Para compartir información, permitir vista previa y consentimiento del usuario.
- Conservar auditoría: quién registró, aprobó, corrigió o anuló un dato, y cuándo.
- Para cualquier nuevo registro financiero, definir antes su impacto en saldos, reportes, respaldos y sincronización; usar correcciones trazables en lugar de borrar operaciones.
- Validar las reglas de ahorro, crédito y reportes contra el reglamento interno y las obligaciones aplicables a cada caja antes de fijarlas como comportamiento del sistema.

## Referencias

- [DICTA, Procedimiento de Cajas Rurales / Organización Rural (2025)](https://dicta.gob.hn/files/02.-PR-Cajas-Rurales-2025_0001.pdf)
- [CARE, VSLA 101: preguntas sobre grupos de ahorro y registros](https://www.care.org/our-work/economic-growth/savings-groups/vsla-101/)
- [Guía para adquirir o desarrollar un sistema para cooperativas de ahorro y crédito](https://www.ushirika.go.tz/uploads/ACQUIRING_OR_DEVELOPING_A_CORE_BANKING_SYSTEM_FOR_SACCOS_GUIDELINES.pdf)
- [FAO Honduras, buenas prácticas para la seguridad alimentaria y nutricional](https://www.fao.org/fileadmin/user_upload/faoweb/honduras/docs/buenas_practicas_para_la_SAN.pdf)

---

[Índice de documentación](README.md) | [Capítulo anterior: sincronización](10-contrato-sincronizacion-supabase.md)
