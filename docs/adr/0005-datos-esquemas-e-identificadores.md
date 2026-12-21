# ADR-0005 · Propiedad de datos, esquemas e identificadores

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [D3](../manual/1-problema-y-decisiones.md#d3--de-quién-es-cada-dato) y [4.4 Modelo físico](../manual/1-problema-y-decisiones.md#44-datos-modelo-físico) |

## Contexto
El enunciado pide una base con propiedad por módulo y sin acceso a repositorios ajenos; la papeleta debe tener un identificador aleatorio. Algunos datos deben "fotografiarse" (municipio y habilitación del empadronado; papeleta y mesas al programar).

## Alternativas
1. Un solo esquema con prefijos por módulo.
2. **Un esquema por módulo, sin FK entre esquemas, un usuario de BD.**
3. Una base (o usuario) por módulo.

IDs: IDENTITY en todo / UUID en todo / **IDENTITY por defecto y UUID v4 solo en la papeleta**.

## Decisión
Esquema por módulo sin FK, JOIN ni `@ManyToOne` entre esquemas; referencias por id; copias locales de datos congelados. IDENTITY por defecto; UUID v4 generado en la app para la papeleta. Restricciones nombradas `pk_/uk_/ck_/ix_`. Flyway único con todos los esquemas; datos demo solo en el perfil `demo`.

## Consecuencias positivas
- Propiedad visible en la BD; extraer un módulo a servicio no rompe FK.
- IDs compactos y rápidos donde no hay riesgo; aleatorios donde sí.

## Consecuencias negativas
- La integridad entre módulos depende del código y del congelamiento.
- Un usuario de BD para todos (en el Proyecto 2: credencial por servicio).

## Revisión
Proyecto 2 (base o credencial por servicio).

## Cumplimiento
Prueba de FK entre esquemas = 0; Flyway aplica todas las migraciones en Testcontainers.
