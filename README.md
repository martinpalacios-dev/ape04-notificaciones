# Servicio de notificaciones (APE 04)

Servicio Spring Boot que registra los avisos del sistema de vehiculos y los eventos de venta. Recibe avisos por HTTP desde la API Java de vehiculos, consume eventos de venta desde RabbitMQ y expone una consulta para el cliente de escritorio (JavaFX).

## Requisitos
- Java 17 o superior y Maven.
- MySQL o MariaDB (XAMPP). La base `notificaciones_db` y su tabla se crean solas al iniciar.
- RabbitMQ en el puerto 5672.
- API Java de vehiculos accesible a traves de NGINX (puerto 8090), para validar el token de las consultas.

## Configuracion
Copia `src/main/resources/application-local.properties.example` como `application-local.properties` y reemplaza los valores `COLOCA_...`. Ese archivo no se sube a Git.

- `app.notificacion-key` debe coincidir con `servicios.notificaciones.key` de la API Java.
- `application.properties` no contiene secretos: define puerto, base de datos, cola y URL de la API Java.

## Compilacion y ejecucion

    mvn clean package -DskipTests
    mvn spring-boot:run "-Dspring-boot.run.profiles=local"

El servicio escucha en el puerto 8095.

## Endpoints
| Endpoint | Acceso | Uso |
|---|---|---|
| `POST /api/notificaciones` | Solo servicios, cabecera `X-Notificacion-Key` | Avisos de registro, actualizacion y eliminacion de vehiculos enviados por la API Java |
| `GET /api/notificaciones` | Token JWT valido (CONSULTA, OPERADOR o ADMIN) | Ultimos avisos, mas reciente primero |

Parametros del GET: `limit` (50 por defecto, maximo 200) y `desdeId`. Con `desdeId=N` devuelve solo los avisos con id mayor a N, en orden ascendente, para consultas periodicas desde JavaFX.

La identidad del GET se valida llamando a `GET /api/identidad` de la API Java a traves de NGINX.

## Eventos de venta por RabbitMQ
- Cola durable `notificaciones.ventas`, publicada por la API de ventas cuando una venta queda completada.
- El mensaje lleva `eventoId`, `tipo` (`VENTA_COMPLETADA`), `ventaId`, `vehiculoId` y `fechaUTC`.
- Confirmacion manual: el mensaje se confirma solo despues de guardarlo en la base.
- No hay duplicados: `eventoId` tiene un indice unico y un evento repetido se ignora.
- Un mensaje mal formado se descarta sin reencolar. Un fallo temporal lo reencola.
- Si este servicio esta caido, los eventos esperan en la cola y se consumen al volver. Los avisos HTTP de la API Java no son durables: si el servicio esta caido, la API Java solo lo registra en su log.
