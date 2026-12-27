# Parte I · El problema y las decisiones

> [Índice del manual](../manual-tecnico.md) · [Parte II · El blueprint del código →](2-blueprint-del-codigo.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - El enunciado esconde **cinco exigencias de arquitectura** (C1–C5): cupo concurrente, voto secreto, autorización por recurso, servicios que fallan y evolución a servicios.
> - Cada exigencia se resolvió **comparando alternativas**: ocho decisiones (D1–D8), cada una con su dictamen y su ADR.
> - El resultado es un **monolito modular de 8 módulos** con un esquema por módulo, contratos explícitos y eventos después del commit.

## 1. El problema en una página
El sistema lleva una elección por cinco fases: CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA y PUBLICADA. El administrador mueve las fases, el revisor decide sobre partidos y candidaturas, el ciudadano se registra, se empadrona y vota, y cualquiera consulta lo público. Tres servicios externos completan el cuadro: el simulador de RENAP valida personas y territorio, un servidor SMTP envía los avisos y un almacenamiento S3 guarda logos, fotos y documentos.

![C4 · Contexto](../diagramas/arquitectura/01-contexto.svg)

Lo difícil no es la cantidad de pantallas. Son cinco frases del enunciado que obligan a decidir la estructura:
- "No debe excederse la capacidad de una mesa, incluso ante solicitudes concurrentes."
- "Ninguna tabla, evento, log, reporte ni correo puede relacionar a un ciudadano con sus selecciones."
- "Solo los propios" y "solo el administrador": la autorización depende del recurso, no solo del rol.
- RENAP "podrá presentar fallos y demoras aleatorias", y "un fallo en el envío no debe revertir trámites confirmados".
- "Monolito modular… API pública de módulos, dependencias acíclicas", y en el Proyecto 2 cada módulo pasa a ser un servicio.

---

## 2. Las características que mandan
De esas frases salen cinco características de arquitectura. Son las que cambian decisiones estructurales. Escalabilidad, rendimiento y alta disponibilidad no aparecen en el enunciado y se dejan fuera a propósito: no hay caché distribuida, broker ni reintentos automáticos que mantener.

| # | Característica | Evidencia en el enunciado | Qué decide |
|---|---|---|---|
| C1 | Integridad bajo concurrencia | Cupo de mesa y una papeleta por ciudadano "aun ante solicitudes simultáneas" | Dueño único del cupo, restricciones en la base, transacciones cortas |
| C2 | Confidencialidad del voto | Nada relaciona ciudadano y selecciones | Papeleta encerrada en `voting`, solo conteos hacia afuera |
| C3 | Autorización por rol y recurso | Roles, "solo los propios", 401 y 403 | Rol en la ruta y dueño del recurso en el caso de uso |
| C4 | Resiliencia ante servicios externos | RENAP con fallos; el correo no revierte | Un único módulo frente a RENAP, timeouts, efectos después del commit |
| C5 | Modularidad y evolución | API pública por módulo, sin ciclos; Proyecto 2 en servicios | Contratos `moduleapi`, esquema por módulo, ArchUnit |

---

## 3. Las decisiones, enfrentadas
El enunciado deja varias decisiones a nuestro criterio: el estilo y los límites, la comunicación entre módulos, la asignación de mesa, la estrategia frente a RENAP y los servicios de correo y archivos. Para cada una seguimos el mismo camino:

1. **La pregunta.** Qué hay que resolver y por qué no es obvio.
2. **Las alternativas, enfrentadas.** Una tarjeta muestra lo que gana (▲) y lo que pierde (▼) cada opción. La elegida va en verde.
3. **El dictamen.** Un recuadro con lo que elegimos, por qué y qué aceptamos a cambio, con el enlace a su ADR.
4. **Cómo se ve.** Una figura muestra la alternativa elegida funcionando en el sistema.

El mapa resume el recorrido: de cada característica a su decisión y a la prueba que la demuestra.

![De las características a las decisiones](../diagramas/13-de-caracteristicas-a-decisiones.svg)

---

### D1 · ¿Cómo partimos el sistema?
Hoy entregamos una sola aplicación, pero en el Proyecto 2 cada parte se convertirá en un servicio independiente. **La forma en que la dividimos ahora define cómo la vamos a separar después.**

![D1 · Decisión](../diagramas/14-d1-decision.svg)

> [!IMPORTANT]
> **Dictamen: un monolito modular de 8 módulos, uno por cada capacidad del negocio.**
>
> **Por qué.** Con una sola base, el cupo de la mesa y el voto único se garantizan dentro de una misma transacción (C1 y C2). Y como cada módulo ya tiene su contrato y sus tablas, mañana se separa como servicio sin rehacerlo (C5).
>
> **Qué aceptamos.** Más tablas, porque algunos módulos guardan su propia copia de datos de otro (mesas y papeleta), y un módulo pequeño, `civilregistry`, dedicado solo a hablar con RENAP.
>
> Registro de la decisión: [ADR-0001](../adr/0001-limites-de-modulos.md)

**Cómo se ve.** Ocho módulos dentro de un mismo despliegue, cada uno con su color y el contrato principal que ofrece. `civilregistry` es el único que habla con RENAP y traduce sus datos a los nuestros (lo que en arquitectura se llama capa anticorrupción). Nadie depende de `results` ni de `notifications`.

![D1 · Resultado](../diagramas/14b-d1-resultado.svg)

---

### D2 · ¿Cómo se hablan los módulos?
Algunos pasos tocan varios módulos. Al programar la elección, `padron` necesita su lista de mesas y `voting` su papeleta; al cerrarla, `voting` mezcla las papeletas y `results` las cuenta. **Hay que decidir quién escribe cada dato y en qué momento.**

![D2 · Decisión](../diagramas/15-d2-decision.svg)

> [!IMPORTANT]
> **Dictamen: para preguntar, se llama al contrato del otro módulo; para avisar, se publica un evento que los demás atienden después de guardar.**
>
> **Por qué.** Cada transacción escribe en un solo módulo y no aparecen dependencias circulares. Si un aviso se pierde, el módulo que lo necesitaba completa el dato la primera vez que lo usa.
>
> **Qué aceptamos.** Unos milisegundos en que la copia todavía no existe (los cubre esa red de seguridad) y más casos que probar: el aviso normal, el repetido y el perdido.
>
> Registro de la decisión: [ADR-0002](../adr/0002-comunicacion-entre-modulos.md)

**Cómo se ve.** Tres transacciones separadas, una por módulo, unidas por un evento. La red de seguridad cubre la reacción que no llegó.

![D2 · Resultado](../diagramas/15b-d2-resultado.svg)

---

### D3 · ¿De quién es cada dato?
Si dos módulos escriben en la misma tabla, después es imposible separarlos. **La base de datos tiene que dejar claro quién es el dueño de cada dato.**

![D3 · Decisión](../diagramas/16-d3-decision.svg)

> [!IMPORTANT]
> **Dictamen: un esquema de base de datos por módulo, relacionados entre sí solo por id y sin claves foráneas entre esquemas.**
>
> **Por qué.** En la base se ve quién es dueño de qué, y separar un módulo no rompe ninguna relación. Cuando un módulo necesita datos de otro para cuidar su regla, guarda una copia congelada al programar la elección.
>
> **Qué aceptamos.** La integridad entre módulos la cuida el código y no la base. Los ids son numéricos (`IDENTITY`), salvo la papeleta, que usa un UUID aleatorio para no delatar el orden (D5).
>
> Registro de la decisión: [ADR-0005](../adr/0005-datos-esquemas-e-identificadores.md)

**Cómo se ve.** Una base con siete esquemas y el número de tablas de cada uno. Con borde punteado, los que guardan copias congeladas.

![D3 · Resultado](../diagramas/16b-d3-resultado.svg)

---

### D4 · ¿Cómo se evita pasarse del cupo?
Si 50 personas piden a la vez los 10 lugares de una mesa, **deben quedar exactamente 10**. Lo mismo con el voto: si alguien envía su papeleta diez veces a la vez, **solo una cuenta**.

![D4 · Decisión](../diagramas/17-d4-decision.svg)

> [!IMPORTANT]
> **Dictamen: que decida la base de datos, no el código.**
>
> **Por qué.** El lugar se toma con un `UPDATE` que solo suma si todavía queda cupo, así dos solicitudes nunca toman el mismo lugar. El voto único lo garantiza la clave primaria de la participación. Y un bloqueo sobre la fila de la elección impide que un trámite se cruce con un cambio de fase.
>
> **Criterio de asignación de mesa.** El enunciado lo deja a nuestro criterio: el ciudadano va a la mesa de su municipio con más lugares libres y, si empatan, a la de menor código de centro y de mesa. La carga se reparte y el resultado es predecible.
>
> **Qué aceptamos.** Las solicitudes a una misma mesa esperan su turno en la base, algo aceptable para este volumen.
>
> Registro de la decisión: [ADR-0003](../adr/0003-consistencia-y-concurrencia.md)

**Cómo se ve.** Arriba, lo que falla al consultar y luego guardar. Abajo, cómo el `UPDATE` condicional deja pasar solo a una de las dos solicitudes.

![D4 · Resultado](../diagramas/17b-d4-resultado.svg)

---

### D5 · ¿Cómo se protege el secreto del voto?
No basta con guardar en tablas distintas quién votó y qué votó. **Una hora, un id que crece en orden, el orden de las filas en disco o una línea de log también pueden delatar a alguien.**

![D5 · Decisión](../diagramas/18-d5-decision.svg)

> [!IMPORTANT]
> **Dictamen: separar quién votó de qué votó, dejar la papeleta solo dentro de `voting` y eliminar cada pista que pueda unirlos.**
>
> **Por qué.** Ningún otro módulo ve una papeleta: hacia afuera solo salen conteos. La lista de pistas y cómo se cierra cada una está en [9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto).
>
> **Qué aceptamos.** El voto no guarda hora, así que no hay auditoría temporal, y queda un riesgo residual mientras la elección está abierta, documentado en 9.6.
>
> Registro de la decisión: [ADR-0004](../adr/0004-privacidad-del-voto.md)

**Cómo se ve.** Entre la participación y la papeleta no queda ningún camino.

![D5 · Resultado](../diagramas/18b-d5-resultado.svg)

---

### D6 · ¿Copiamos RENAP o lo consultamos?
RENAP falla y se demora a propósito, y lo que guarda son datos personales. **Podemos traer una copia de sus datos o preguntarle cada vez que hace falta.**

![D6 · Decisión](../diagramas/19-d6-decision.svg)

> [!IMPORTANT]
> **Dictamen: preguntar a RENAP en el momento del trámite, antes de empezar a guardar, y solo desde `civilregistry`.**
>
> **Por qué.** No guardamos datos personales que no usamos, los datos siempre están al día y, si RENAP falla, el trámite responde 503 sin dejar nada a medias. La estrategia completa está en [9.1](3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas).
>
> **Qué aceptamos.** Cada trámite depende de que RENAP responda en ese momento.
>
> Registro de la decisión: [ADR-0006](../adr/0006-estrategia-renap.md)

**Cómo se ve.** Primero RENAP, después la transacción. Si RENAP no responde, el trámite devuelve 503 sin haber escrito nada.

![D6 · Resultado](../diagramas/19b-d6-resultado.svg)

---

### D7 · ¿Qué servicios envían correos y guardan archivos?
El enunciado pide un servicio externo para el correo y otro para los archivos, y **deja la elección a nuestro criterio**.

![D7 · Decisión](../diagramas/20-d7-decision.svg)

> [!IMPORTANT]
> **Dictamen: Mailpit para el correo y SeaweedFS para los archivos, en contenedores y cada uno detrás de su propia interfaz (puerto).**
>
> **Por qué.** Funcionan sin cuentas ni secretos y se pueden mostrar en la demo. Como hablan los estándares SMTP y S3, pasar a un proveedor real es cambiar variables de entorno, no código.
>
> **Qué aceptamos.** Los correos no llegan a buzones reales: se ven en la bandeja de Mailpit.
>
> Registro de la decisión: [ADR-0007](../adr/0007-servicios-de-correo-y-archivos.md)

**Cómo se ve.** El caso de uso solo conoce el puerto. El proveedor de hoy y el de mañana se conectan al mismo adaptador.

![D7 · Resultado](../diagramas/20b-d7-resultado.svg)

---

### D8 · ¿Dónde se decide quién puede qué?
"Representante" no es un rol: es quien registró el partido. **El rol no alcanza para saber si alguien puede tocar un recurso.**

![D8 · Decisión](../diagramas/21-d8-decision.svg)

> [!IMPORTANT]
> **Dictamen: revisar el rol en la entrada y el dueño del recurso en el caso de uso.**
>
> **Por qué.** El rol (`ADMIN`, `REVIEWER`, `CITIZEN`) se declara en cada Endpoint con `@PreAuthorize`. Que el recurso sea de quien lo pide se comprueba en el caso de uso, con el usuario que viene en el token y nunca en el cuerpo. Lo que alguien no puede ver responde 404, para no revelar que existe (`RequestAccess`).
>
> **Qué aceptamos.** La comprobación de dueño se repite en los casos que la necesitan, apoyada en helpers como `RequestAccess`.
>
> Registro de la decisión: [ADR-0008](../adr/0008-autorizacion-por-rol-y-recurso.md)

**Cómo se ve.** Cada control puede cortar la petición con su código. Solo lo que pasa los tres llega a la regla de negocio.

![D8 · Resultado](../diagramas/21b-d8-resultado.svg)

---

## 4. La arquitectura resultante

### 4.1 Contenedores (C4 nivel 2)
Una API, una base PostgreSQL y dos servicios de apoyo en Docker Compose. RENAP es el único sistema fuera de la red local. Cómo se despliega cada contenedor, con sus puertos y volúmenes, está en la [Parte IV](4-operacion-y-evidencia.md#10-levantar-y-configurar).

![C4 · Contenedores](../diagramas/arquitectura/02-contenedores.svg)

---

### 4.2 Módulos y contratos
Cada flecha dice qué interfaz de `moduleapi` usa un módulo de otro. Entre corchetes aparece la clase que la implementa: es adonde lleva Cmd+clic desde la interfaz. El grafo no tiene ciclos y ArchUnit lo comprueba en cada `./mvnw verify`.

![Módulos y contratos](../diagramas/arquitectura/03-modulos-y-contratos.svg)

- Solo `civilregistry` habla con RENAP, así el token y la cuota se comparten entre los cuatro módulos que lo necesitan.
- `elections` es el más consultado (fase y reloj), por eso su contrato es pequeño y estable.
- `elections` necesita saber si hay candidaturas aprobadas, pero no puede depender de `partidos` sin crear un ciclo. Por eso **`elections` define la interfaz `ICandidacyFacts` y `partidos` la implementa** en `CandidacyFacts`: la dependencia queda invertida.
- Nadie depende de `results` ni de `notifications`, así que se pueden cambiar sin afectar a nadie.

---

### 4.3 Eventos entre módulos
Las reacciones ocurren después del commit de quien publica. Cada flecha lleva el evento y llega al `<Modulo>Listener` del módulo que reacciona, junto con el método que este llama.

![Eventos entre módulos](../diagramas/arquitectura/03b-eventos.svg)

---

### 4.4 Datos: modelo físico
Las migraciones `V1` a `V8` (`electoral-api/src/main/resources/db/migration`) son la única fuente del esquema; Hibernate solo valida (`ddl-auto=validate`). Quedan **19 tablas en 7 esquemas**, uno por módulo con datos (D3). Hay una figura por esquema para que se pueda leer. En cada una, las claves foráneas (línea continua) unen tablas del mismo esquema, y las referencias a otros esquemas (línea punteada) son solo ids.

![Esquema elections](../diagramas/09a-modelo-elections.svg)

![Esquema partidos](../diagramas/09b-modelo-partidos.svg)

![Esquema padron](../diagramas/09c-modelo-padron.svg)

![Esquema voting](../diagramas/09d-modelo-voting.svg)

![Esquemas identity, results y notifications](../diagramas/09e-modelo-identity-results-notifications.svg)

`padron.table_seats` y `voting.ballot_options` son las copias congeladas de D2 y D3: cada módulo protege su regla con datos propios y en su propia transacción.

**Reglas del enunciado que protege la base**

| Regla | Restricción |
|---|---|
| Una cuenta por CUI; ciudadano con CUI y correo, personal con usuario | `uk_accounts_cui`, `uk_accounts_username`, `ck_accounts_identifier` |
| Calendario ordenado: partidos < candidaturas < empadronamiento ≤ inicio < cierre | `ck_elections_calendar_order` |
| Una sola elección sin publicar a la vez | índice único parcial `uk_elections_single_live` |
| Centro en un municipio de su departamento; códigos únicos; capacidad positiva | `ck_voting_centers_territory`, `uk_voting_centers_code`, `uk_voting_tables_code`, `ck_voting_tables_capacity` |
| Nombre, siglas y representante únicos entre partidos activos, sin distinguir mayúsculas ni espacios | `uk_parties_name`, `uk_parties_acronym`, `uk_parties_representative` (`WHERE status <> 'RECHAZADO'`) |
| Una candidatura activa por ciudadano, una presidencial por partido, una alcaldía por partido y municipio | `uk_candidacies_citizen`, `uk_candidacies_presidential`, `uk_candidacies_mayor` |
| La candidatura es de un partido de la misma elección | `fk_candidacies_party (party_id, election_id)` |
| Observar o rechazar exige motivo | `ck_review_records_reason` |
| Imagen hasta 2 MB y PDF hasta 5 MB | `ck_stored_files_type_size` |
| La ocupación nunca excede la capacidad | `ck_table_seats_capacity` |
| Un empadronamiento y una papeleta por ciudadano y elección | `uk_enrollments_citizen`, `pk_participations` |
| Una selección por cargo; nulo es voto en blanco | `pk_ballot_selections`, `fk_ballot_selections_option` |
| Estado de envío PENDIENTE, ENVIADA o FALLIDA | `ck_notifications_status` |

Lo que no se guarda, a propósito: hora o vínculo entre participación y papeleta, el cuerpo de los correos y los bytes de los archivos (solo su clave en S3).

---

> [Índice del manual](../manual-tecnico.md) · [Parte II · El blueprint del código →](2-blueprint-del-codigo.md)
