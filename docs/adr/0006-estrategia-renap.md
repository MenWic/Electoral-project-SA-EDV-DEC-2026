# ADR-0006 · Estrategia de integración con RENAP

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [9.1 Estrategia de integración](../manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |

## Contexto
RENAP simulado: OAuth2 client_credentials (token 15 min, sin refresh, scope obligatorio), 60 req/min con ráfaga 20, fallos y demoras aleatorias y CUI con fallos deterministas. Se usa al crear cuenta, registrar candidatura y empadronarse, y para catálogos territoriales. El enunciado pide documentar duplicados, vigencia, errores de conexión y datos personales, y que ninguna operación quede incompleta.

## Alternativas
1. **Bajo demanda + fotografía en el módulo que decide; catálogos en caché en memoria.**
2. Migración inicial del registro a tablas propias.
3. Sincronización incremental (`updatedSince`).
4. Híbrida (sincronización + bajo demanda).

## Decisión
Alternativa 1, en el módulo `civilregistry` (ACL): token compartido renovado ~60 s antes de vencer; `QUERY /v1/citizens` con el CUI en el cuerpo; timeouts configurables; 503/500/timeout/429 → 503 Problem Details; 404 → 422; sin reintentos automáticos; RENAP siempre antes de la transacción. Detalle de duplicados, vigencia, errores y datos personales en el [manual técnico, 9.1](../manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas).

## Consecuencias positivas
- Sin copia de datos personales; mínimo consumo de cuota.
- Datos siempre actuales en el momento del trámite.

## Consecuencias negativas
- Cada trámite depende de que RENAP responda en ese momento.
- Sin catálogo persistente: tras reiniciar, la primera consulta paga la carga.

## Revisión
Si el volumen creciera (sincronización incremental) o si RENAP impusiera más cuotas.

## Cumplimiento
Unitaria del cliente con doble lento (timeout); MockMvc del 503; `.http` con CUI 9999999990001 y …0003.
