# Criterios de arquitectura (cómo pensar antes de decidir)

Destilado del material del curso y de los libros de apoyo (Fundamentals of Software Architecture, Clean
Architecture, DDD de Evans y Vernon, Building Microservices). No es un reglamento: es la forma de razonar que
produce las reglas de `AGENTS.md`. Cuando una regla no alcanza para un caso, se decide con estos criterios.

## 1. El punto de partida: el requisito, no el patrón
- Primero la frase del enunciado y el atributo de calidad que toca (integridad, secreto del voto, autorización,
  resiliencia, modularidad). Un patrón se usa porque resuelve eso, nunca por "profesionalismo".
- Todo es un *trade-off*: decir qué se gana y qué se paga. Si no se puede decir qué se gana, sobra.
- Una decisión que cambia la estructura (módulos, transacciones, datos, integraciones) se escribe como ADR.

## 2. Cuatro preguntas para cualquier decisión
1. ¿Qué estructura resuelve el requisito con menos piezas?
2. ¿Dónde queda cada responsabilidad (qué módulo, qué capa)?
3. ¿Qué restricción impone a lo demás (dependencias, transacciones, pruebas)?
4. ¿Cómo se verifica (prueba, ArchUnit, restricción en BD) y cómo se documenta?

## 3. Proteger el core, sin ceremonia
- **Las dependencias apuntan hacia adentro.** El dominio no sabe de HTTP, JPA, RENAP ni SMTP.
- **Entrada directa:** el Endpoint usa la clase del UseCase (afuera → adentro es válido); no hace falta interfaz de entrada.
- **Salida por contrato:** si el core necesita algo externo (BD, RENAP, correo, archivos), define un puerto y lo implementa infraestructura.
- **Un puerto solo donde aporta:** la tecnología puede cambiar o hay que simularla en pruebas. Nada de "una interfaz por clase por si acaso" (YAGNI).
- **SOLID en esencia:** S = una razón de cambio por clase (el slice); O = se agrega un caso nuevo con un paquete nuevo, sin tocar los demás; L = un adaptador cumple lo que promete el puerto (no dice "guardado" si no guardó); I = puertos pequeños por necesidad (correo separado de archivos); D = el core depende del puerto, no del proveedor.

## 4. Modularidad
- Lo que cambia junto vive junto (slice). Un módulo es capacidad de negocio + implementación encapsulada + contrato explícito.
- **Las carpetas no son frontera:** la frontera la hacen cumplir ArchUnit y la propiedad de datos (esquema propio, sin FK ni JOIN entre módulos).
- Ciclos: se rompen reasignando la responsabilidad, invirtiendo la dependencia (SPI) o con un evento. Nunca con un módulo "común" que sabe de todos.
- Dentro de un módulo, transacción ACID; entre módulos, llamada al contrato para decidir y evento después del commit para reaccionar.
- Pensar cada módulo como futuro servicio: ¿depende el resto solo de su contrato?, ¿controla sus datos?, ¿es una capacidad cohesiva?

## 5. DDD selectivo
- Modelo rico donde hay reglas e invariantes (elección, revisión, papeleta); dominio delgado donde es registro y consulta. El modelo anémico con reglas repetidas en los UseCase es el antipatrón a evitar.
- La invariante vive en la raíz del agregado y, si importa, también en la BD (doble defensa: método + `CHECK`/`UNIQUE`).
- Unicidad global y cupos no son de un agregado: los garantiza la BD y el UseCase traduce la violación.
- Value objects solo donde validan algo; no convertir cada primitivo en clase.
- Un repositorio por agregado; las lecturas no reconstruyen agregados (`JdbcClient` → readmodel).

## 6. Errores, consistencia y servicios externos
- Orden para elegir el código: forma 400 → no existe 404 → choca con el estado 409 → otra regla 422; 401 sin credenciales, 403 sin permiso; 5xx es nuestro.
- Validación en tres niveles que no se repiten: Request (forma) → UseCase/dominio (reglas) → BD (última defensa ante carreras). Consultar antes de escribir no elimina las carreras.
- Transacciones cortas. Lo externo (RENAP, archivos) antes de abrirla; los efectos (correo) después del commit. Un timeout no prueba que la operación no ocurrió.

## 7. Dónde somos flexibles y dónde no
| Flexible (se adapta si gana claridad o tiempo) | No negociable |
|---|---|
| Profundidad de capas: sin interfaz de entrada, `@Service` en el UseCase | Dependencias hacia adentro y entre módulos solo por `moduleapi` (ArchUnit) |
| Cuánto modelo rico por módulo | Secreto del voto (regla 13) |
| Readmodels o JdbcClient en lecturas en lugar de pasar por el agregado | Concurrencia según ADR-0003 (regla 12) |
| Nombres de paquetes internos cuando un caso no encaja en la plantilla | Problem Details, 401/403, sin secretos ni datos sensibles en logs |
| Recortes de alcance según el plan (filtros finos, PDF, historial) | Las pruebas de integración exigidas y `./mvnw verify` en verde |

Una flexibilización que se aparta de `AGENTS.md` se declara en el PR como desviación, con su porqué.

## 8. Antipatrones que se revisan en cada PR
Fat endpoint (HTTP + reglas + SQL), servicio que solo delega, un "Manager" por tabla, entidad JPA en la API,
`@ManyToOne` entre módulos, un módulo por entidad, interfaz por clase, código "por si acaso", comentario que
repite el código.
