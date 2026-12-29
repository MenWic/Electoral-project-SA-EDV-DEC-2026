# Evidencia de la entrega

Las capturas corresponden a la versión 2.0.0 con el perfil `demo`. La carpeta [flujos](flujos/README.md) reúne las respuestas de Postman por carpeta de la colección e indica la versión de cada una.

| Archivo | Qué demuestra | Requisito del enunciado |
| --- | --- | --- |
| [01-newman-resumen.png](01-newman-resumen.png) | La colección completa por el Gateway: 160 aserciones sin fallos. La petición fallida comprueba que `electoral-api` está detenido en la carpeta 05b. | Colección ejecutable con casos negativos. |
| [02-mailpit-bandeja.png](02-mailpit-bandeja.png) | La bandeja reúne los avisos de partidos, candidaturas y empadronamiento, con un solo correo por cada evento repetido. | Envío de notificaciones e idempotencia. |
| [03-mailpit-empadronamiento.png](03-mailpit-empadronamiento.png) | La confirmación identifica el centro y la mesa sin revelar preferencias. | Confirmación del empadronamiento y secreto del voto. |
| [04-seaweedfs-filer.png](04-seaweedfs-filer.png) | El bucket contiene los archivos de partidos y candidaturas. | Almacenamiento de logos, fotografías y documentos. |
| [05-notificaciones.png](05-notificaciones.png) | Un aviso PENDIENTE que se reintenta, uno ENVIADA al quinto intento y uno FALLIDA. | Registro de notificaciones con estados e intentos. |
| [06-resultados-pdf.png](06-resultados-pdf.png) | El informe muestra los resultados definitivos de la elección de demostración. | Exportación de resultados en PDF. |
| [07-swagger.png](07-swagger.png) | Las tres operaciones internas de `electoral-api`, con su etiqueta. | Contratos con los endpoints internos identificados. |
| [08-eureka.png](08-eureka.png) | Los cuatro servicios de negocio y el Gateway, registrados y disponibles. | Panel de Eureka. |
| [09-rabbitmq-cola-en-espera.png](09-rabbitmq-cola-en-espera.png) | Una cola por servicio y la de fallidos. Con `notifications-service` detenido, un mensaje espera en la suya. | Colas de RabbitMQ. |
| [10-rabbitmq-exchange.png](10-rabbitmq-exchange.png) | Qué evento llega a cada cola. | Exchange y enrutamiento por tipo de evento. |
| [11-circuito.png](11-circuito.png) | El circuito se abre al caer `electoral-api`, el reporte sigue respondiendo y el circuito se cierra solo. | Circuit Breaker y *fallback*. |
| [12-traza.png](12-traza.png) | Un empadronamiento seguido por su `traceId` en cinco servicios. | Trazabilidad entre servicios. |
