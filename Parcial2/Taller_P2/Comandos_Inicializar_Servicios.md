# SecureShop — usuarios, productos y órdenes

Guía para preparar, iniciar y verificar los tres microservicios en Windows con PowerShell. Ejecuta los comandos desde la carpeta raíz `Taller`. El proyecto no incluye API Gateway.

## Requisitos

- Docker Desktop con Docker Compose
- Node.js y npm
- Python 3
- Java JDK 21 y Maven

## Primera configuración

Realiza esta preparación una sola vez. En cada servicio, crea `.env` desde la plantilla si todavía no existe y configura los valores locales indicados.

### 1. User Service (NestJS y PostgreSQL)

```powershell
cd ms-users-nestjs
Copy-Item .\example.env.dist .\.env
```

Edita `.env`: establece `DB_USERNAME`, `DB_PASSWORD`, `DB_DATABASE` y un `JWT_SECRET` propio de al menos 32 caracteres. Luego ejecuta:

```powershell
npm ci
docker compose up -d --wait
npm run migration:run
npm run seed
cd ..
```

El seed carga las cuentas de ejemplo. Ejecutarlo de nuevo puede restablecer sus datos y contraseñas.

### 2. Product Service (FastAPI y PostgreSQL)

```powershell
cd product-service-fast-api
Copy-Item .\example.env.dist .\.env
```

En `.env`, configura una contraseña local en `DB_PASSWORD`, conserva `DB_PORT=5433`, establece `USER_SERVICE_URL=http://127.0.0.1:3001` y deja `ENABLE_SEED=false`. Después ejecuta:

```powershell
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
docker compose -f docker-compose.product-db.yml up -d --wait
.\.venv\Scripts\python.exe -m app.db.init_db
.\.venv\Scripts\python.exe -m app.db.seed
cd ..
```

### 3. Order Service (Spring Boot y MySQL)

Desde la raíz `Taller`:

```powershell
cd order-service-spring-boot
docker compose up -d --wait
cd ..
```

No requiere seed. Flyway crea las tablas `orders` y `order_items` cuando se inicia el servicio por primera vez. La configuración local de MySQL está en `order-service-spring-boot/docker-compose.yml`.

## Inicio diario

Abre tres ventanas de PowerShell. Los comandos `docker compose ... up -d --wait` inician las bases en segundo plano; las APIs quedan ejecutándose en sus respectivas ventanas. Inicia usuarios y productos antes que órdenes.

**Ventana 1 — User Service y su base de datos**

```powershell
cd ms-users-nestjs
docker compose up -d --wait
npm run start:dev
```

**Ventana 2 — Product Service y su base de datos**

```powershell
cd product-service-fast-api
docker compose -f docker-compose.product-db.yml up -d --wait
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

**Ventana 3 — Order Service y su base de datos**

```powershell
cd order-service-spring-boot
docker compose up -d --wait
mvn spring-boot:run
```

Deja las ventanas abiertas mientras usas el sistema. Para detener una API, presiona `Ctrl+C` en su ventana. Los contenedores de bases de datos pueden detenerse con `docker compose stop` desde la carpeta correspondiente. Evita `docker compose down -v` si quieres conservar los datos.

## Enlaces para comprobar los servicios

| Servicio | Swagger / documentación | Comprobación rápida |
|---|---|---|
| User Service | [http://localhost:3001/docs](http://localhost:3001/docs) | [http://localhost:3001/api/v1/health](http://localhost:3001/api/v1/health) |
| Product Service | [http://localhost:8000/docs](http://localhost:8000/docs) | [http://localhost:8000/health](http://localhost:8000/health) |
| Order Service | [http://localhost:8001/swagger-ui/index.html](http://localhost:8001/swagger-ui/index.html) | [http://localhost:8001/health](http://localhost:8001/health) |

Los health checks deben responder con `status: ok`. En Order Service, la interfaz Swagger requiere la dependencia Springdoc indicada en su `pom.xml`.

## Prueba integrada de un pedido

1. En Swagger de usuarios, ejecuta `POST /api/v1/auth/login` con una cuenta de seed, por ejemplo:

   ```json
   {"identifier":"mgomez","password":"ClaveSegura2026!"}
   ```

2. Copia `accessToken`. Pulsa **Authorize** por separado en Swagger de usuarios, productos y órdenes; pega el token sin comillas. Cada Swagger conserva su propia autorización.
3. En usuarios, ejecuta `GET /api/v1/auth/me` y copia el ID del usuario autenticado.
4. En productos, ejecuta `GET /api/v1/products/`. Elige el ID de un producto con `estado: true` y `stock` mayor que cero.
5. En órdenes, ejecuta `POST /api/v1/orders` con esos UUID:

   ```json
   {
     "userId": "UUID_DEL_USUARIO_AUTENTICADO",
     "observations": "Pedido de prueba",
     "items": [
       {"productId": "UUID_DEL_PRODUCTO", "quantity": 1}
     ]
   }
   ```

   La respuesta exitosa es `201` y contiene el pedido, su detalle y el total calculado por el servicio.
6. Prueba `GET /api/v1/orders` para listar los pedidos del usuario y `GET /api/v1/orders/{id}` para consultar uno por su ID.

Order Service revalida el token con User Service y consulta cada producto en Product Service antes de guardar. Verifica stock, pero no lo descuenta.
