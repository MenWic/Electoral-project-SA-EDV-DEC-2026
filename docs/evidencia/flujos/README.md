# Flujos de la demostración

Capturas de Postman, ordenadas como las carpetas de la colección. Cada una acompaña a su sección en la [Parte III](../../manual/3-sistema-en-funcionamiento.md) del manual.

- **Carpetas 01 a 04, versión 1.0.0.** Son trámites que siguen en `electoral-api` y responden igual. La 03-09 es de la versión 2.0.0, porque ahora ese 401 lo da el Gateway.
- **Carpetas 05 a 09, versión 2.0.0.** Son respuestas de una corrida completa por el Gateway y contra RENAP, guardadas en Postman como ejemplos; el nombre de cada ejemplo dice cuánto tardó. De los CUI se dejaron solo los últimos cuatro dígitos, y de las papeletas aceptadas o repetidas se omitieron las selecciones enviadas.

## 01 Cuentas

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [01-01-registrar-representante-201-o-409.png](01-01-registrar-representante-201-o-409.png) | El representante obtiene su cuenta de ciudadano. | 9.1 |
| [01-02-login-representante.png](01-02-login-representante.png) | El inicio de sesión emite un token con vigencia limitada. | 9.1 |
| [01-03-cui-inhabilitado-en-renap-422.png](01-03-cui-inhabilitado-en-renap-422.png) | RENAP impide registrar un CUI inhabilitado. | 9.1 |
| [01-04-renap-responde-503-503.png](01-04-renap-responde-503-503.png) | La API comunica la indisponibilidad de RENAP. | 9.1 |
| [01-05-renap-lento-corta-por-timeout-503.png](01-05-renap-lento-corta-por-timeout-503.png) | La consulta se interrumpe al alcanzar el tiempo máximo de espera. | 9.1 |

## 02 Elección y centros

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [02-01-crear-eleccion-201.png](02-01-crear-eleccion-201.png) | El administrador crea la elección con sus plazos. | 9.2 |
| [02-02-segunda-eleccion-sin-publicar-409.png](02-02-segunda-eleccion-sin-publicar-409.png) | Solo puede existir una elección pendiente de publicación. | 9.2 |
| [02-03-crear-eleccion-como-ciudadano-403.png](02-03-crear-eleccion-como-ciudadano-403.png) | Un ciudadano carece de permisos para crear elecciones. | 9.2 |
| [02-04-municipio-fuera-del-departamento-422.png](02-04-municipio-fuera-del-departamento-422.png) | El municipio debe pertenecer al departamento indicado. | 9.2 |
| [02-05-centros-y-mesas.png](02-05-centros-y-mesas.png) | La consulta agrupa las mesas por centro. | 9.2 |
| [02-06-abrir-en-configuracion-409.png](02-06-abrir-en-configuracion-409.png) | Una elección en configuración aún no admite apertura. | 9.2 |

## 03 Partidos

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [03-01-pdf-presentado-como-logo-422.png](03-01-pdf-presentado-como-logo-422.png) | El contenido del archivo debe corresponder al formato del logo. | 9.3 |
| [03-02-logo-de-3-mb-413.png](03-02-logo-de-3-mb-413.png) | La API rechaza un logo de 3 MB. | 9.3 |
| [03-03-inscribir-partido-201.png](03-03-inscribir-partido-201.png) | El representante inscribe el partido con su documentación. | 9.3 |
| [03-04-pendiente-no-es-publico-404.png](03-04-pendiente-no-es-publico-404.png) | La consulta pública excluye las solicitudes pendientes. | 9.3 |
| [03-05-observar-200.png](03-05-observar-200.png) | El revisor solicita una corrección motivada. | 9.3 |
| [03-06-corregir-y-reenviar-200.png](03-06-corregir-y-reenviar-200.png) | El representante corrige y reenvía la solicitud. | 9.3 |
| [03-07-aprobar-200.png](03-07-aprobar-200.png) | El revisor aprueba la versión corregida. | 9.3 |
| [03-08-estado-e-historial-200.png](03-08-estado-e-historial-200.png) | El historial conserva las decisiones sobre el partido. | 9.3 |
| [03-09-documento-sin-sesion-401.png](03-09-documento-sin-sesion-401.png) | Sin token, el Gateway no entrega el documento legal. | 9.3 |

## 04 Candidaturas

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [04-01-candidato-menor-de-edad-422.png](04-01-candidato-menor-de-edad-422.png) | La candidatura requiere mayoría de edad. | 9.4 |
| [04-02-el-representante-como-candidato-422.png](04-02-el-representante-como-candidato-422.png) | El representante no puede postularse por su partido. | 9.4 |
| [04-03-presidencia-201.png](04-03-presidencia-201.png) | Se registra la fórmula presidencial. | 9.4 |
| [04-04-otra-presidencia-del-mismo-partido-409.png](04-04-otra-presidencia-del-mismo-partido-409.png) | El partido solo admite una candidatura presidencial. | 9.4 |
| [04-05-eliminar-el-ultimo-centro-del-municipio-409.png](04-05-eliminar-el-ultimo-centro-del-municipio-409.png) | La candidatura municipal requiere conservar al menos un centro. | 9.4 |
| [04-06-alcaldias-del-municipio-publico.png](04-06-alcaldias-del-municipio-publico.png) | La consulta pública muestra la candidatura municipal aprobada. | 9.4 |

## 05 Programación y padrón

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [05-02-falla-despues-de-reservar-503.png](05-02-falla-despues-de-reservar-503.png) | El registro en el padrón falla después de reservar: 503, y el aviso de que el lugar se liberó. | 9.5 |
| [05-03-solicitud-compensada-200.png](05-03-solicitud-compensada-200.png) | La solicitud quedó COMPENSADA, con su motivo y la hora de cada paso. | 9.5 |
| [05-04-empadronarse-201.png](05-04-empadronarse-201.png) | El empadronamiento completo responde con el centro y la mesa asignados. | 9.5 |
| [05-06-empadronarse-otra-vez-409.png](05-06-empadronarse-otra-vez-409.png) | Un ciudadano solo se empadrona una vez por elección. | 9.5 |
| [05-07-reporte-del-padron.png](05-07-reporte-del-padron.png) | El reporte del administrador reúne empadronados y lugares libres. | 9.5 |

## 05b Circuito abierto

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [05b-01-sin-electoral-api-503.png](05b-01-sin-electoral-api-503.png) | Con electoral-api detenido, la primera solicitud agota sus tres intentos: 503 en 818 ms. | 9.5b |
| [05b-02-circuito-abierto-503.png](05b-02-circuito-abierto-503.png) | Con el circuito abierto, el mismo 503 llega sin llamar, en 189 ms. | 9.5b |
| [05b-04-reporte-sin-ocupacion-200.png](05b-04-reporte-sin-ocupacion-200.png) | Sin electoral-api, el reporte entrega los empadronados y declara que no conoce la ocupación. | 9.5b |
| [05b-06-circuito-cerrado-422.png](05b-06-circuito-cerrado-422.png) | El circuito se cerró: electoral-api vuelve a contestar que no hay lugares. | 9.5b |

## 06 Jornada y voto

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [06-01-participacion-publica-200.png](06-01-participacion-publica-200.png) | La participación es pública y solo muestra conteos. | 9.6 |
| [06-02-mi-papeleta-200.png](06-02-mi-papeleta-200.png) | Cada ciudadano recibe las opciones de su municipio. | 9.6 |
| [06-03-papeleta-sin-alcaldia-422.png](06-03-papeleta-sin-alcaldia-422.png) | La papeleta exige una opción por cargo. | 9.6 |
| [06-04-votar-201-sin-cuerpo.png](06-04-votar-201-sin-cuerpo.png) | Votar responde 201 sin cuerpo: no hay nada que ligue al votante con su papeleta. | 9.6 |
| [06-05-votar-otra-vez-409.png](06-05-votar-otra-vez-409.png) | La segunda papeleta del mismo ciudadano se rechaza. | 9.6 |

## 07 Cierre y resultados

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [07-02-definitivos-antes-de-preliminares-409.png](07-02-definitivos-antes-de-preliminares-409.png) | Los definitivos no se publican antes que los preliminares. | 9.7 |
| [07-03-resultados-preliminares-200.png](07-03-resultados-preliminares-200.png) | Los resultados preliminares, con votos y porcentajes. | 9.7 |
| [07-04-pdf-antes-de-definitivos-409.png](07-04-pdf-antes-de-definitivos-409.png) | La misma ruta con `Accept: application/pdf` se rechaza mientras los resultados son preliminares. | 9.7 |
| [07-05-resultados-definitivos-200.png](07-05-resultados-definitivos-200.png) | Los mismos conteos, ya definitivos. | 9.7 |

## 08 Notificaciones y eventos

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [08-02-registro-de-notificaciones.png](08-02-registro-de-notificaciones.png) | El administrador consulta cada aviso con su estado, sus intentos y sus fechas. | 9.8 |
| [08-04-un-solo-registro-200.png](08-04-un-solo-registro-200.png) | El evento publicado dos veces dejó un solo aviso, el primero de la lista. | 9.8 |

## 09 Seguridad de cada servicio

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [09-01-directo-sin-token-401.png](09-01-directo-sin-token-401.png) | electoral-api, llamado directo y sin token, responde 401. | 9.9 |
| [09-02-empadronamiento-directo-403.png](09-02-empadronamiento-directo-403.png) | enrollment-service, llamado directo con otro rol, responde 403. | 9.9 |
| [09-05-ruta-interna-como-administrador-403.png](09-05-ruta-interna-como-administrador-403.png) | Una ruta interna rechaza incluso al administrador. | 9.9 |
| [09-06-gateway-no-publica-internas-404.png](09-06-gateway-no-publica-internas-404.png) | El Gateway no publica las rutas internas. | 9.9 |
