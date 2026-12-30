# Cobertura de la versión 2.0.0

JaCoCo mide el dominio y los casos de uso de cada servicio de negocio, y `./mvnw verify` falla si las líneas cubiertas bajan del 50 %. Cada reporte muestra el código línea por línea; se descarga y se abre en el navegador.

| Servicio | Clases | Líneas cubiertas | Ramas cubiertas | Reporte |
|---|---|---|---|---|
| `electoral-api` | 79 | 761 de 853 (89.2 %) | 162 de 189 (85.7 %) | [electoral-api/index.html](electoral-api/index.html) |
| `enrollment-service` | 22 | 230 de 237 (97.0 %) | 38 de 42 (90.5 %) | [enrollment-service/index.html](enrollment-service/index.html) |
| `voting-service` | 31 | 228 de 229 (99.6 %) | 60 de 63 (95.2 %) | [voting-service/index.html](voting-service/index.html) |
| `notifications-service` | 6 | 28 de 29 (96.6 %) | 8 de 9 (88.9 %) | [notifications-service/index.html](notifications-service/index.html) |

Los reportes los genera `scripts/test.sh`. El de la versión 1.0.0 se conserva en la etiqueta `v1.0.0`.
