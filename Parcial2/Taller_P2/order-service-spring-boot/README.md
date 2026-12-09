# Order Service

Servicio independiente Spring Boot 3 / Java 21 para crear, consultar y listar pedidos. Guarda datos propios en MySQL y no replica usuarios ni productos.

## Inicio

Requisitos: Java 21, Maven 3.9+ y Docker Compose. Desde `Taller/order-service-spring-boot`:

```bash
docker compose up -d --wait
mvn spring-boot:run
```

La aplicación escucha en `http://localhost:8001`; Flyway crea el esquema al iniciar. Variables configurables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `USER_SERVICE_URL`, `PRODUCT_SERVICE_URL` y `SERVICE_TIMEOUT`.

## Flujo

1. El cliente envía su JWT, el identificador de usuario y los productos solicitados.
2. Order Service reenvía el token a `GET /api/v1/auth/me` (User Service). Solo acepta pedidos para el `userId` del token, lo que confirma que la sesión sigue válida y que el usuario está habilitado.
3. Por cada producto consulta `GET /api/v1/products/{id}` (Product Service), con el mismo JWT. Rechaza productos inexistentes, inactivos o sin stock suficiente.
4. Almacena pedido y detalles en una transacción MySQL. Nombre, SKU y precio unitario se guardan como snapshot; el total es calculado por el servidor.

No existe una clave foránea entre servicios: `user_id` y `product_id` son UUID externos. El stock se valida al crear el pedido, pero no se descuenta porque el Product Service no ofrece una operación de reserva/ajuste en este flujo. El usuario puede consultar sus pedidos; las órdenes de otros usuarios no se exponen.

## API

Todas las rutas salvo `/health` requieren `Authorization: Bearer <accessToken>` emitido por User Service.

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/v1/orders` | Crea pedido; `201` |
| `GET` | `/api/v1/orders` | Lista pedidos del usuario autenticado |
| `GET` | `/api/v1/orders/{id}` | Consulta un pedido propio |
| `GET` | `/health` | Estado del servicio |

Ejemplo de creación:

```json
{
  "userId": "UUID_DEL_USUARIO_AUTENTICADO",
  "observations": "Entregar en recepción",
  "items": [
    { "productId": "UUID_DEL_PRODUCTO", "quantity": 2 }
  ]
}
```

`userId` debe coincidir con el usuario devuelto por User Service. No se aceptan precios ni totales desde el cliente. Los estados iniciales son `PENDING`; se definen también `CONFIRMED`, `COMPLETED` y `CANCELLED` para evolución del flujo.

Errores habituales: `401` token inválido, `403` usuario distinto al autenticado, `404` usuario/producto/pedido no encontrado, `409` producto inactivo o stock insuficiente, `503` servicio remoto no disponible.
