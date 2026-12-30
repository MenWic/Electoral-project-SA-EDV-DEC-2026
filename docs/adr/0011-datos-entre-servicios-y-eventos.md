# ADR-0011 · Datos entre servicios y eventos

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Reemplaza los eventos en proceso del [ADR-0002](0002-comunicacion-entre-modulos.md), del que siguen las llamadas a `moduleapi`; precisa el [ADR-0004](0004-privacidad-del-voto.md) y reemplaza entre servicios el bloqueo compartido del [ADR-0003](0003-consistencia-y-concurrencia.md) |

## Contexto
Votación necesita el padrón, el estado de la elección y la papeleta. Empadronamiento necesita la elección programada y su límite. Notificaciones necesita el correo del destinatario. Ningún servicio lee la base de otro. El enunciado no exige Outbox, pero pide documentar el riesgo de perder un evento entre la confirmación y la publicación.

## Alternativas
Para obtener datos: **copia local por eventos**, o consulta HTTP al dueño, que deja la jornada dependiendo de otro servicio y un rastro por cada voto.
Para publicar: **Outbox**, o publicar después de confirmar, que pierde el evento si RabbitMQ o el servicio caen.

## Decisión
- **Pedir algo que se decide ahora va por HTTP; avisar algo que ya pasó va por evento.** Las solicitudes nunca se encolan.
- **Copias:** votación guarda elección, papeleta y padrón (cuenta, mesa y municipio, sin CUI). Empadronamiento guarda la elección y su límite. Notificaciones guarda los contactos, con el evento adicional `CuentaRegistrada`: así el correo no viaja a votación y no hace falta otra llamada interna.
- **Outbox** en los tres servicios que publican: el evento se guarda en la transacción del cambio y una tarea lo envía hasta que RabbitMQ confirma.
- **Consumidores idempotentes:** cada uno registra el `eventId` en la transacción del efecto. Lo que falla varias veces va a una cola de fallidos.
- **Varias instancias:** los consumidores se reparten la cola. Dos tareas del Outbox pueden enviar el mismo evento, y el consumidor lo descarta. Un correo no se puede descartar después de enviado: cada aviso lo aparta una sola instancia, con `FOR UPDATE SKIP LOCKED` y un plazo tras el cual otra puede retomarlo.
- **Orden:** el estado de la elección solo avanza; la papeleta se guarda aunque llegue tarde.
- **Cierre:** votar exige `ahora < cierre` con la fila local de la elección bloqueada en modo compartido. Procesar `EleccionCerrada` la bloquea en exclusiva, reordena las papeletas y cuenta, en una sola transacción. El monolito solo puede cerrar cuando `ahora >= cierre`, así que un evento atrasado no permite votos indebidos.
- **Publicación:** votación publica los resultados; el monolito solo exige CERRADA para pasar a PUBLICADA.
- **Sin red de seguridad en las lecturas:** el Outbox y los consumidores idempotentes garantizan que cada reacción ocurra. Ninguna consulta completa copias ni escrutinios que falten.
- **Privacidad:** votar no publica ni guarda eventos. Ningún evento lleva CUI ni selecciones. Al cerrar, participación y papeletas dejan de compartir id de transacción y orden en las tablas: es una medida propia, que el enunciado no pide.

## Consecuencias positivas
- Los trámites siguen con RabbitMQ caído y se puede votar con los demás servicios caídos.
- Un empadronado no se queda sin votar ni una elección sin escrutinio por un evento perdido.

## Consecuencias negativas
- Datos duplicados y segundos de retraso: quien acaba de empadronarse puede tardar en aparecer en votación.
- Una inserción más por evento y una tabla por servicio.
- **Rastro del voto:** mientras la elección está ABIERTA, participación y papeleta comparten el id de transacción (`xmin`), porque se confirman juntas. Tras el cierre, las filas anteriores pueden seguir en el disco hasta que otros datos las sobrescriban, y en el registro de transacciones (WAL) hasta que se recicla. No se agrega un `VACUUM` porque no borra esos bytes ni el WAL. Solo lo aprovecha quien administra la base o copia sus archivos: ninguna API, log ni evento lo muestra.
- El escrutinio espera a los votos en curso; la transición en el monolito ya no.

## Revisión
Si el padrón pudiera cambiar durante la jornada.

## Cumplimiento
Pruebas: evento repetido sin segundo efecto; RabbitMQ caído y envío posterior; cuatro instancias a la vez y un solo envío por aviso; `EleccionAbierta` antes que `EleccionProgramada`; voto simultáneo al cierre.
