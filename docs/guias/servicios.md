# Servicios: qué contiene cada uno y cómo extraerlo

El porqué del reparto está en el [ADR-0009](../adr/0009-extraccion-de-servicios.md). Aquí, cómo se construye.

## 1. Estructura del repositorio
```text
/
├── electoral-api/            monolito: identity, elections, partidos, civilregistry
├── enrollment-service/       padron
├── voting-service/           voting
├── notifications-service/    notifications
├── gateway/                  única entrada de los clientes
├── discovery-server/         Eureka
├── compose.yaml, .env.example, scripts/, postman/, docs/     comunes a todos
```
- Cada carpeta se construye sola: `pom.xml`, Maven Wrapper, Dockerfile y `src/` propios. Sin POM padre ni librería compartida.
- El nombre de la carpeta es el `spring.application.name`, el nombre en Eureka y el de la imagen.
- Dentro de un servicio de negocio nada cambia: mismo paquete raíz y mismo mapa de módulo ([slice-y-capas.md](slice-y-capas.md)).
- `shared` se copia y cada servicio conserva solo lo que usa. Una corrección en `shared` se repite en todas las copias, en el mismo PR.

## 2. Dónde vive algo nuevo
1. ¿Qué servicio es dueño del dato que cambia? Ahí va el caso de uso.
2. ¿Necesita un dato de otro servicio para leer seguido o para seguir si el otro cae? Copia local por evento.
3. ¿Necesita que el dueño decida algo ahora? Llamada HTTP, y ADR si la relación es nueva.
4. ¿Ninguna de las anteriores? Probablemente el caso de uso está en el servicio equivocado.

Una copia local se nombra como copia (`ElectionCopy`), solo la escribe su consumidor y guarda únicamente los campos que se usan.

## 3. Extraer un módulo, en orden
El sistema funciona al terminar cada paso. Cada extracción es un bloque con su PR.
1. **Preparar dentro del monolito.** Lo que el módulo toma de otros pasa a depender de datos que podrá tener fuera: una copia local o un puerto. Lo que se queda (por ejemplo, la ocupación) se separa primero.
2. **Crear el servicio** con su base, su usuario, su Flyway desde V1, `shared`, seguridad, salud y `ArchitectureTest`.
3. **Mudar el módulo** sin reescribirlo: dominio, casos de uso y pruebas conservan paquete y nombre. Cambia solo lo que hablaba con otro módulo.
4. **Conectar:** eventos que publica y consume, y llamadas HTTP con sus tiempos.
5. **Redirigir** la ruta en el Gateway. La ruta pública y su JSON no cambian.
6. **Borrar del monolito** el módulo, su configuración y su esquema (con una migración nueva). Sin este paso la extracción no está terminada.
7. **Comprobar** con la colección de Postman a través del Gateway y con [checklist-de-bloque.md](checklist-de-bloque.md).

### Señales de alarma
- Un adaptador HTTP detrás de `IElectionGuard.lockAndCheck`: compila, pero el bloqueo ya no existe. Se valida con la copia local.
- Los dos servicios escriben el mismo dato, aunque sea "por ahora".
- Para desplegar uno hay que desplegar el otro.

## 4. Configuración y salud
- Un servicio debe funcionar igual con dos instancias: nada que otra necesite se guarda en memoria, y lo que no puede repetirse lo decide la base (bloqueo, restricción o fila apartada).
- El límite de memoria del contenedor incluye más que los objetos de Java: `MaxRAMPercentage` va en 50.
- La conexión a la base lleva `logServerErrorDetail=false`: el error de PostgreSQL trae los valores de la fila (un CUI, qué cuenta votó) y acabaría en el log.
- Todo lo que cambia por ambiente llega por variables de entorno. Un servicio declara solo los secretos que usa: la clave de servicio la tienen `electoral-api` y `enrollment-service`, y nadie más.
- Las rutas del Gateway y las llamadas internas usan el nombre lógico (`lb://voting-service`), nunca host y puerto. La dirección de Eureka, la de la base y la de RabbitMQ no son de otro servicio de negocio y van en variables.
- `/actuator/health` incluye la base y RabbitMQ donde aplique, y Compose lo usa. Nunca incluye a otro servicio: una caída se propagaría a todos. Con RabbitMQ caído la instancia sigue en Eureka, porque los trámites continúan.
- El Gateway valida el token en las rutas protegidas y publica solo `/api/**`. `/internal/**` y Actuator no tienen ruta.
