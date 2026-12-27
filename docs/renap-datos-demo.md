# Datos de demostración de RENAP

Consulta del 19 de diciembre de 2026 al [servicio simulado del curso](https://citizen-registry-api.leohasa.com/renap/api/docs/renap-openapi.yaml).
El catálogo devolvió 22 departamentos y 340 municipios. Se revisaron las dos páginas de 100 ciudadanos.
Las edades corresponden a la consulta. Para una elección se calcula la edad al inicio de la jornada.

## Adultos habilitados

Se muestran todos los municipios con dos o más adultos habilitados y el municipio de la colección.
Solo 0901 llega a tres. Los CUI se usan como texto para conservar los ceros iniciales.

| Municipio | Nombre | Total | CUI habilitados (edad) |
|---|---|---:|---|
| 0901 | Quetzaltenango | 3 | 2500251980901 (45), 0010014620901 (45), 2456789010901 (28) |
| 0102 | Santa Catarina Pinula | 2 | 2923435510102 (58), 3577446420102 (45) |
| 0105 | Palencia | 2 | 3038849200105 (71), 3692860110105 (58) |
| 0109 | San Pedro Sacatepéquez | 2 | 3192734120109 (71), 3846745030109 (58) |
| 0110 | San Juan Sacatepéquez | 2 | 3231205350110 (58), 3885216260110 (45) |
| 0112 | Chuarrancho | 2 | 3308147810112 (32), 3962158720112 (71) |
| 0115 | Villa Nueva | 2 | 3423561500115 (45), 4077572410115 (31) |
| 0116 | Villa Canales | 2 | 3462032730116 (32), 4116043640116 (71) |
| 0117 | San Miguel Petapa | 2 | 3500503960117 (71), 4154514870117 (58) |
| 0902 | Salcajá | 2 | 2538723210902 (32), 0010021930902 (32) |
| 0904 | San Carlos Sija | 2 | 2615665670904 (58), 0010036550904 (58) |
| 0905 | Sibilia | 2 | 0010043860905 (45), 2654136900905 (45) |
| 0907 | Cajolá | 2 | 0100155920907 (71), 2731079360907 (71) |
| 0909 | San Juan Ostuncalco | 2 | 2808021820909 (45), 0100194900909 (45) |
| 1805 | Los Amates | 2 | 8078580331805 (32), 8270936481805 (71) |
| 0101 | Guatemala | 1 | 2884964280101 (71) |

La colección usa el centro C-0901-01 en Quetzaltenango (09, 0901). El representante
`2456789010901` y el segundo ciudadano `2500251980901` residen allí. Las candidaturas usan
`2884964280101` para presidencia y `0010014620901` para alcaldía. La residencia del candidato
no restringe el municipio de su candidatura.

## Casos especiales

| CUI | Municipio | Edad | Habilitado | Caso |
|---|---|---:|---|---|
| 3538975190101 | 0101 | 16 | Sí | Menor de edad |
| 4192986100101 | 0101 | 45 | No | Inhabilitado |
| 9999999990001 | — | — | — | 503 inmediato |
| 9999999990002 | — | — | — | 500 inmediato |
| 9999999990003 | — | — | — | 503 tras 30 segundos |

## Semilla del perfil demo

Cada servicio siembra su base en `src/main/resources/db/demo` y juntas forman la elección `GT-2026-DEMO`, ya PUBLICADA, con
los datos ficticios mínimos del enunciado. Solo se aplican una vez: si la elección ya existe, no hacen nada.

| Servicio | Semilla | Qué carga |
|---|---|---|
| `electoral-api` | `R__demo_eleccion_publicada.sql` | Elección, centros, mesas con sus reservas, partidos, candidaturas y cuentas |
| `enrollment-service` | `R__demo_padron.sql` | Padrón y ejecuciones de la SAGA |
| `voting-service` | `R__demo_votacion.sql` | Copias de la elección y del padrón, participación, papeletas y escrutinio |
| `notifications-service` | `R__demo_notificaciones.sql` | Avisos ya terminados, con sus intentos |

Los ids de elección, cuentas, mesas y candidaturas son los mismos en las cuatro. Por eso `electoral-api` exige una base nueva.

| Dato | Cantidad | Detalle |
|---|---:|---|
| Partidos | 6 | SOL, LUNA y RIO aprobados (RIO tras una observación); MONTE pendiente, AURORA observado y BRISA rechazado |
| Candidaturas | 12 | 9 aprobadas (3 presidenciales y 6 alcaldías); una pendiente, una observada y una rechazada |
| Departamentos y municipios | 2 y 3 | 01 (0101 Guatemala, 0102 Santa Catarina Pinula) y 09 (0901 Quetzaltenango) |
| Centros y mesas | 6 y 12 | 2 centros por municipio, 2 mesas de 10 lugares por centro |
| Cuentas de ciudadanos | 56 | 50 empadronados y 6 representantes |
| Empadronados | 50 | 20 en 0101, 15 en 0102 y 15 en 0901 |
| Solicitudes de empadronamiento | 52 | 50 COMPLETADA, una COMPENSADA y una FALLIDA de ciudadanos que lo lograron en su segundo intento |
| Notificaciones | 67 | 66 ENVIADA (una en el segundo intento) y una FALLIDA tras cinco |
| Papeletas aceptadas | 30 | 12, 9 y 9; incluye votos en blanco |

- Representantes y candidatos usan CUI de las tablas anteriores, distintos de los de la colección de Postman.
- Los 50 empadronados usan CUI ficticios `88` + número de 7 dígitos + municipio (por ejemplo `8800000010101`),
  porque RENAP no tiene tantos adultos por municipio. No existen en RENAP: sirven para iniciar sesión y consultar,
  no para registrarse de nuevo.
- Todas las cuentas de ciudadanos entran con la contraseña de demostración `Demo-2026`. El historial de revisión
  lo firma la cuenta `revisor-semilla`, cuya clave es aleatoria.
- Logos, fotos y documentos solo tienen claves de ejemplo: no hay objetos en SeaweedFS para esta elección.
