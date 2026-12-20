# Evidencia de la entrega

Las capturas corresponden a la imagen `menwic/electoral-api:1.0.0` con el perfil `demo`. El PDF corresponde a la elección publicada `GT-2026-DEMO`. La colección crea otra elección para recorrer el proceso completo con RENAP.

| Archivo | Qué demuestra | Requisito del enunciado |
| --- | --- | --- |
| [01-newman-resumen.png](01-newman-resumen.png) | La tabla final resume las peticiones, las aserciones y los fallos de las nueve carpetas. | Pruebas reproducibles de la API con Postman. |
| [02-mailpit-bandeja.png](02-mailpit-bandeja.png) | La bandeja reúne los avisos de partidos, candidaturas y empadronamiento. | Envío de notificaciones por correo electrónico. |
| [03-mailpit-empadronamiento.png](03-mailpit-empadronamiento.png) | La confirmación identifica el centro y la mesa asignados sin revelar preferencias. | Confirmación del empadronamiento y secreto del voto. |
| [04-seaweedfs-filer.png](04-seaweedfs-filer.png) | El bucket electoral contiene los archivos de las solicitudes de partidos y candidaturas. | Almacenamiento de logos, fotografías y documentos legales. |
| [05-notificaciones.png](05-notificaciones.png) | La consulta administrativa devuelve el estado de los envíos. | Registro y seguimiento de las notificaciones. |
| [06-resultados-pdf.png](06-resultados-pdf.png) | El informe muestra los resultados definitivos de la elección de demostración. | Exportación pública de resultados definitivos en PDF. |
| [07-swagger.png](07-swagger.png) | Swagger agrupa las operaciones disponibles de la API. | Documentación interactiva del contrato OpenAPI. |
| [08-imagen-multiplataforma.png](08-imagen-multiplataforma.png) | Una misma etiqueta de Docker Hub distribuye las variantes AMD64 y ARM64. | Distribución de la aplicación mediante una imagen Docker. |
