# ADR-0012 · Comunicación y seguridad entre servicios

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Complementa el [ADR-0008](0008-autorizacion-por-rol-y-recurso.md) |

## Contexto
Existe una sola relación HTTP interna: empadronamiento llama al monolito para reservar, liberar y consultar ocupación. Una red privada no es una credencial: cada servicio debe validar por sí mismo, y la credencial interna debe identificar a quien llama y llevar un rol propio, distinto de los de usuario. Los tokens de usuario se validan con un secreto compartido. El criterio es elegir primero lo más seguro y después lo más práctico.

## Alternativas
1. Propagar solo el token del usuario: no identifica al servicio ni sirve sin usuario, como en una compensación.
2. **Quien llama firma su propio token**, con una clave exclusiva.
3. El monolito emite los tokens: también exige una credencial por servicio, agrega una llamada y nadie obtiene tokens si cae.
4. Par de llaves RS256: útil cuando varios servicios validan al mismo emisor.

## Decisión
Alternativa 2.
- Token de un minuto: `iss` y `sub` identifican a empadronamiento, `aud` al monolito, rol `SERVICE`.
- La clave es distinta de `JWT_SECRET` y solo la tienen los dos servicios que la usan.
- `/internal/**` acepta solo rol `SERVICE` y ese `sub`; las rutas de usuario exigen roles de usuario. El monolito elige la clave por `iss` y después exige el rol: una credencial válida sin permiso recibe 403 y una inválida, 401.
- `/internal/**` no tiene ruta en el Gateway. La llamada es directa y se resuelve por Eureka.
- El código de seguridad se copia en cada servicio. Un paquete Maven compartido evitaría repetirlo, pero hay que publicarlo y versionarlo, y durante un cambio conviven versiones distintas. Son pocas clases, cada servicio usa solo una parte y sus pruebas de 401 y 403 detectan una copia mal hecha.
- El Gateway crea el `traceId` y descarta el del cliente, para que nadie pueda unir trámites distintos con el mismo valor.

## Consecuencias positivas
- Una clave filtrada solo abre tres endpoints.
- Ningún servicio depende de otro para validar.

## Consecuencias negativas
- El token de usuario no lleva `aud`: sirve en todos los servicios hasta que vence, y ahí lo limitan el rol y el dueño del recurso.
- Un token emitido no se puede revocar antes de sus 60 minutos: comprobarlo pediría una consulta en cada petición, y votar dependería de otro servicio.
- Una corrección de seguridad se repite en cada servicio.
- Con el secreto compartido, un servicio comprometido podría fabricar un token de usuario.
- Los servicios comparten la credencial de RabbitMQ, accesible solo en la red interna.

## Revisión
Un segundo servicio que reciba llamadas internas: RS256. Más servicios o cambios frecuentes en la validación: paquete Maven compartido, solo con código técnico. Más aplicaciones o cierre de sesión inmediato: un proveedor de identidad (IAM) que emita tokens con la audiencia de cada servicio, renovables y revocables.

## Cumplimiento
Pruebas de 401 y 403 en cada servicio, y de ambos tipos de token en `/internal/**` y en rutas de usuario.
