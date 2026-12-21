# Flujos de la demostración

## 00 Salud

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [00-01-lista-para-recibir-trafico.png](00-01-lista-para-recibir-trafico.png) | La API está lista para recibir tráfico. | 9.0 |
| [00-02-ruta-protegida-sin-token-401.png](00-02-ruta-protegida-sin-token-401.png) | Una ruta protegida exige autenticación. | 9.0 |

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
| [03-09-documento-sin-sesion-404.png](03-09-documento-sin-sesion-404.png) | La consulta anónima no revela el documento legal. | 9.3 |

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
| [05-01-programar-200.png](05-01-programar-200.png) | El administrador programa la elección al vencer el plazo de candidaturas. | 9.5 |
| [05-02-empadronarse-201.png](05-02-empadronarse-201.png) | La inscripción asigna centro y mesa al ciudadano. | 9.5 |
| [05-03-empadronarse-otra-vez-409.png](05-03-empadronarse-otra-vez-409.png) | La API impide un segundo empadronamiento. | 9.5 |
| [05-04-mi-empadronamiento-200.png](05-04-mi-empadronamiento-200.png) | El ciudadano consulta su asignación. | 9.5 |
| [05-05-ocupacion-de-mesas-admin.png](05-05-ocupacion-de-mesas-admin.png) | El administrador comprueba la ocupación de las mesas. | 9.5 |

## 06 Jornada y voto

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [06-01-participacion-publica-200.png](06-01-participacion-publica-200.png) | La consulta pública muestra la participación de la jornada. | 9.6 |
| [06-02-mi-papeleta-200.png](06-02-mi-papeleta-200.png) | La papeleta contiene las opciones disponibles para el municipio. | 9.6 |
| [06-03-papeleta-sin-alcaldia-422.png](06-03-papeleta-sin-alcaldia-422.png) | La API exige una selección para la alcaldía. | 9.6 |
| [06-04-votar-201-sin-cuerpo.png](06-04-votar-201-sin-cuerpo.png) | El voto se registra con una respuesta 201 sin cuerpo. | 9.6 |
| [06-05-votar-otra-vez-409.png](06-05-votar-otra-vez-409.png) | La API rechaza un segundo voto del mismo ciudadano. | 9.6 |

## 07 Cierre y resultados

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [07-01-cerrar-jornada-200.png](07-01-cerrar-jornada-200.png) | El administrador cierra la jornada. | 9.7 |
| [07-02-publicar-definitivos-antes-de-preliminares-409.png](07-02-publicar-definitivos-antes-de-preliminares-409.png) | La publicación definitiva requiere resultados preliminares. | 9.7 |
| [07-03-resultados-preliminares-200.png](07-03-resultados-preliminares-200.png) | La consulta pública muestra el escrutinio preliminar. | 9.7 |
| [07-04-pdf-antes-de-definitivos-409.png](07-04-pdf-antes-de-definitivos-409.png) | El PDF se habilita al publicar los resultados definitivos. | 9.7 |
| [07-05-resultados-definitivos-200.png](07-05-resultados-definitivos-200.png) | La consulta muestra el escrutinio definitivo. | 9.7 |
| [07-06-resultados-definitivos-en-pdf-200.png](07-06-resultados-definitivos-en-pdf-200.png) | La API entrega el informe definitivo en PDF. | 9.7 |

## 08 Correos en Mailpit

| Archivo | Qué demuestra | Manual |
| --- | --- | --- |
| [08-01-correos-recibidos.png](08-01-correos-recibidos.png) | Mailpit recibe las notificaciones de la elección. | 9.8 |
| [08-02-registro-de-notificaciones-admin.png](08-02-registro-de-notificaciones-admin.png) | El administrador consulta el estado de los envíos. | 9.8 |
