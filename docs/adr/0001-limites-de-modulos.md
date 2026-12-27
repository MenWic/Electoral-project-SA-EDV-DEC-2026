# ADR-0001 · Monolito modular y límites de módulos

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [4.2 Módulos y contratos](../manual/1-problema-y-decisiones.md#42-módulos-y-contratos) |

## Contexto
El sistema gobierna una elección por fases. Las características que conducen la arquitectura son integridad bajo concurrencia, confidencialidad del voto, autorización por recurso, resiliencia ante servicios externos y modularidad. El enunciado pide un monolito modular con API pública por módulo, dependencias acíclicas y sin acceso a repositorios ajenos; el Proyecto 2 evolucionará hacia servicios.
Hay una dependencia natural en ambos sentidos entre la configuración de la elección (centros) y las postulaciones (candidaturas de alcaldía), y dos datos críticos: el cupo de mesa y la papeleta.

## Alternativas
1. **Monolito modular con 8 módulos por capacidad** (elections, partidos, padron, voting, results, identity, civilregistry, notifications).
2. Monolito modular con un módulo por entidad (elecciones, organización, partidos, candidaturas…), 10–11 módulos.
3. Monolito modular con 5–6 módulos (`civilregistry` como adapter en `shared`; `results` dentro de `voting`).
4. Microservicios desde el inicio (excluido por el enunciado; se lista como referencia para el Proyecto 2).

## Decisión
Alternativa 1. Un solo artefacto desplegable y una base PostgreSQL con un esquema por módulo (un *architecture quantum*). Cada módulo es una capacidad de negocio con un único dueño de sus datos y un contrato `moduleapi`.
- `elections` agrupa elección, centros y mesas, y es el único dueño del estado de la elección y de su publicación.
- `partidos` agrupa partidos y candidaturas con la revisión común.
- `padron` es dueño del padrón **y de la ocupación**, sobre su copia de las mesas tomada al programar.
- `voting` encierra participación y papeletas; hacia afuera solo expone conteos.
- El ciclo `elections` ↔ `partidos` se rompe por inversión de dependencia: `elections` define `ICandidacyFacts` y `partidos` lo implementa.

La alternativa 3 se rechaza porque `shared` no debe contener integración de negocio y cada módulo gastaría su propio token y cuota de RENAP; y porque unir `results` con `voting` mezcla dos demandas distintas (escrituras en la jornada vs. lecturas públicas) y saca del encierro el acceso a papeletas individuales.

## Consecuencias positivas
- Transacciones locales para las dos garantías concurrentes (cupo y papeleta única).
- La papeleta individual nunca sale de un módulo: menor superficie de correlación.
- Grafo acíclico con módulos hoja (`results`, `notifications`) que se cambian sin afectar a nadie.
- Cada módulo es un servicio candidato para el Proyecto 2 (capacidad → contexto → módulo → servicio).

## Consecuencias negativas
- Copias de datos congelados (mesas en `padron`, papeleta en `voting`): más tablas y una transición de programación más pesada.
- `elections` conoce el concepto "candidatura de alcaldía" a través de su SPI (acoplamiento de dominio aceptado).
- Un módulo fino (`civilregistry`), justificado por el control de cuota y token de RENAP compartido por 4 módulos. El almacenamiento de archivos no es módulo: es un adapter dentro de `partidos`, su único usuario.
- Nombres de módulo mixtos: `partidos` y `padron` en español por ser términos propios del proceso electoral guatemalteco; el resto en inglés.

## Revisión
Al iniciar el Proyecto 2, o si una regla nueva obliga a tocar más de dos módulos a la vez.

## Cumplimiento
- ArchUnit: un módulo solo importa `..<otro>.core.moduleapi..`; sin ciclos entre módulos.
- Prueba de esquema: ninguna FK entre esquemas de distintos módulos.
