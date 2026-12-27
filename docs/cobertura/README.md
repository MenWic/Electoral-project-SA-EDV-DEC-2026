# Cobertura de la versión 2.0.0

JaCoCo mide el dominio y los casos de uso de cada servicio de negocio, y `./mvnw verify` falla si las líneas cubiertas bajan del 50 %. Cada reporte muestra el código línea por línea; se descarga y se abre en el navegador.

| Servicio | Clases | Líneas cubiertas | Ramas cubiertas | Reporte |
|---|---|---|---|---|
| `electoral-api` | 78 | 748 de 839 (89.2 %) | 158 de 183 (86.3 %) | [electoral-api/index.html](electoral-api/index.html) |
| `enrollment-service` | 22 | 225 de 235 (95.7 %) | 36 de 40 (90.0 %) | [enrollment-service/index.html](enrollment-service/index.html) |
| `voting-service` | 31 | 226 de 227 (99.6 %) | 56 de 59 (94.9 %) | [voting-service/index.html](voting-service/index.html) |
| `notifications-service` | 6 | 28 de 29 (96.6 %) | 8 de 9 (88.9 %) | [notifications-service/index.html](notifications-service/index.html) |

Los reportes los genera `scripts/test.sh`. El del Proyecto 1 se conserva en la etiqueta `v1.0.0`.
