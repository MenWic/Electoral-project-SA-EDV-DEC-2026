# ADR-0015 · Conexiones del Gateway

| Campo | Valor |
|---|---|
| Fecha | 27-dic-2026 |
| Estado | **Aceptado** |
| Relación | Completa el [ADR-0013](0013-resiliencia-entre-servicios.md) en la entrada del sistema |

## Contexto
Toda petición entra por el Gateway y espera ahí la respuesta del servicio. Su cliente HTTP abre, si no se le dice otra cosa, 5 conexiones por servicio, y las demás peticiones hacen fila hasta 3 minutos. Con un servicio que tarda 3 s, 20 ciudadanos a la vez reciben respuesta de cinco en cinco. Un empadronamiento lento puede durar 12 s.

## Alternativas
1. Dejar los valores de la biblioteca: un límite genérico, sin relación con la carga del sistema.
2. Sin límite: un pico pasa entero al servicio, que ya está lento.
3. Un Gateway reactivo: no ocupa hilos al esperar, pero cambia el modelo de programación de una sola pieza.
4. **Un hilo virtual por petición y un pool de conexiones con cupo por servicio.**

## Decisión
Alternativa 4.
- **Hilos virtuales** de Java, sin otra librería: esperar no ocupa un hilo del sistema.
- **50 conexiones por servicio y 200 en total.** RENAP admite unas 60 consultas por minuto; con 12 s por solicitud son unas 12 en curso, y 50 deja margen. El total es la suma de los cuatro servicios, así ninguno le quita conexiones a otro.
- **2 s para conseguir una conexión.** Después, 503: la petición nunca salió y se puede repetir.
- Los tres valores se ajustan por entorno (`electoral.connections` en `application.yaml`).

## Consecuencias positivas
- Un servicio lento llena su cupo y no afecta a los demás.
- Con 100 peticiones simultáneas a un servicio que tarda 1 s, el total baja de 20 s, con 5 conexiones, a 2.2 s, con 50.
- El límite es visible, tiene un porqué y se puede cambiar para medir.

## Consecuencias negativas
- Con el cupo lleno se rechazan peticiones que con más espera habrían pasado.
- El cupo se cuenta por cada instancia de destino y en cada Gateway. Con dos instancias de un servicio son 100 conexiones hacia él, y el total de 200 pasa a ser el límite que manda: al sumar instancias se revisan los dos valores.

## Revisión
Si las mediciones muestran 503 por conexiones con los servicios sanos.

## Cumplimiento
Pruebas: 20 peticiones simultáneas atendidas a la vez por un servicio lento; con el cupo lleno, 503 sin esperar a la petición lenta.
