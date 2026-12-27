# ADR-0004 · Privacidad del voto

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [9.6 Privacidad del voto](../manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |

## Contexto
"Ninguna tabla, evento, log, reporte ni correo puede relacionar ciudadano y selecciones." Además de una FK, correlacionan la hora, un id secuencial o con tiempo, los logs con el mismo `traceId` y los eventos.

## Alternativas
1. Separar participación y papeleta en tablas distintas (mínimo literal).
2. **Separación + encapsulamiento en `voting` + eliminación de vectores secundarios.**
3. Cifrado o mezcla diferida de papeletas (mixnet, escritura por lotes).

## Decisión
Alternativa 2.
- Participación (elección, ciudadano, mesa; PK compuesta, sin IDENTITY) y papeleta (UUID v4, elección, municipio, selecciones) sin vínculo; **ninguna guarda hora**.
- **Al cerrar** (reacción idempotente después del commit, y en todo caso antes de entregar conteos), `voting` reescribe papeletas y selecciones en orden aleatorio en su propia transacción: se rompe la correlación por id de transacción (`xmin`) y orden físico (`ctid`).
- `voting` solo expone conteos agregados (`IBallotTally`).
- Votar no publica eventos ni envía correos; en `voting` no se registran ciudadano, id de papeleta ni selecciones; el filtro HTTP no registra cuerpo ni usuario.
- El departamento se deriva del código de municipio: la papeleta no necesita más datos.

## Consecuencias positivas
- Cumple el enunciado con verificación automática.
- Superficie mínima: un solo módulo ve papeletas individuales.

## Consecuencias negativas
- Sin auditoría temporal del voto.
- **Riesgo residual:** mientras la elección está ABIERTA, participación y papeleta comparten `xmin` (consultable por SQL); solo explotable con credenciales de BD. Es inherente a la atomicidad que exige el enunciado; desaparece al cerrar.

## Revisión
Si se requiriera auditoría temporal o resistencia ante un administrador de BD.

## Cumplimiento
Prueba de esquema (`information_schema`) sobre la tabla de papeletas; prueba de logs con `OutputCaptureExtension`; prueba de integración: tras cerrar, ningún `xmin` de papeleta coincide con uno de participación.
