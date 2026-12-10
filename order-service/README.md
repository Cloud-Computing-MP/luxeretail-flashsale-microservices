# LuxeRetail Order Service

Order Service is a Spring Boot REST API for creating and managing customer orders. It reads product and pricing details from Product Service, reserves stock through Inventory Service, and stores order records in PostgreSQL.

## 1. Features

- Create orders for active products.
- Select the current flash-sale price when the product's sale is active; otherwise use its regular price.
- Calculate and store the order total.
- Reserve inventory when an order is created.
- Confirm an order and complete its inventory reservation.
- Fail an order and release its inventory reservation.
- Retrieve all orders, an order by ID, or orders for a customer.
- Validate required IDs and positive quantities.
- Expose Spring Boot Actuator health and info endpoints.

## 2. Technology stack

- Java 17
- Spring Boot
- Spring Web / REST API
- Spring Data JPA
- PostgreSQL
- Maven

## 3. Service information

| Setting | Value |
|---|---|
| Service | Order Service |
| Default port | `8083` |
| Database | `order_db` |
| API base path | `/api/orders` |
| Product Service | `http://localhost:8081` |
| Inventory Service | `http://localhost:8082` |

Order Service uses its own database, separate from Product Service and Inventory Service.

## 4. Requirements

Install:

- JDK 17 or later
- Maven
- PostgreSQL, or Docker to run PostgreSQL
- Product Service and Inventory Service for order creation and status transitions

Verify the installations:

```powershell
java -version
mvn -version
psql --version
```

## 5. Database setup

Create the PostgreSQL database before starting the service:

```sql
CREATE DATABASE order_db;
```

Hibernate creates or updates the `orders` table at startup because `spring.jpa.hibernate.ddl-auto` is set to `update`. The table stores:

| Field | Description |
|---|---|
| `id` | Generated order identifier |
| `customerId` | Customer identifier |
| `productId` | Product identifier |
| `quantity` | Number of units ordered |
| `unitPrice` | Price per unit selected when the order was created |
| `totalAmount` | Unit price multiplied by quantity |
| `status` | `CREATED`, `CONFIRMED`, or `FAILED` |
| `flashSale` | Whether the order used an active flash-sale price |
| `createdAt`, `updatedAt` | Order creation and last-update timestamps |

`ddl-auto=update` is convenient for development. Use a controlled schema migration process for production deployments.

## 6. Configuration

Defaults are defined in `src/main/resources/application.yaml`. Override them with environment variables:

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL server host |
| `DB_USER` | `postgres` | PostgreSQL username |
| `DB_PASS` | `1234` | PostgreSQL password |
| `PRODUCT_SERVICE_URL` | `http://localhost:8081` | Product Service base URL |
| `INVENTORY_SERVICE_URL` | `http://localhost:8082` | Inventory Service base URL |

The database URL is `jdbc:postgresql://${DB_HOST}:5432/order_db?sslmode=disable`. The service listens on port `8083`. Do not commit real database passwords to source control.

## 7. Run the service

Start PostgreSQL, Product Service, and Inventory Service first. Create `order_db`, then run from the `order-service` directory:

```powershell
mvn spring-boot:run
```

The API base URL is:

```text
http://localhost:8083
```

Build and test:

```powershell
mvn test
mvn clean package -DskipTests
```

## 8. Run with Docker

Build the image from the `order-service` directory:

```powershell
docker build -t luxeretail-order-service .
```

Run it with PostgreSQL and the other services reachable from the container:

```powershell
docker run --name order-service `
  -p 8083:8083 `
  -e DB_HOST=host.docker.internal `
  -e DB_USER=postgres `
  -e DB_PASS=your_postgres_password `
  -e PRODUCT_SERVICE_URL=http://host.docker.internal:8081 `
  -e INVENTORY_SERVICE_URL=http://host.docker.internal:8082 `
  luxeretail-order-service
```

If the dependencies run in containers, put the containers on the same Docker network and set `DB_HOST`, `PRODUCT_SERVICE_URL`, and `INVENTORY_SERVICE_URL` to their corresponding container or service names. For production, provide passwords through your deployment platform rather than putting them in commands or source control.

## 9. Order lifecycle and service integrations

### Create an order

When `POST /api/orders` is called, Order Service:

1. Retrieves the product from Product Service and checks that its status is `ACTIVE`.
2. Uses the flash-sale price if the sale is enabled, has a price and start/end times, and the current service time is within the sale interval (including its start and end); otherwise it uses the regular price.
3. Calculates `totalAmount` as `unitPrice × quantity` and saves the order with status `CREATED`.
4. Requests an inventory reservation for that order.

If the inventory reservation fails or Inventory Service is unavailable, the order is marked `FAILED` and the API returns an error.

### Confirm an order

`POST /api/orders/{id}/confirm` is allowed only for a `CREATED` order. It asks Inventory Service to complete the reservation (deducting stock), then changes the order status to `CONFIRMED`.

### Fail an order

`POST /api/orders/{id}/fail` is allowed only for a `CREATED` order. It asks Inventory Service to release the reservation, then changes the order status to `FAILED`.

Valid status values are:

- `CREATED` — the order was saved and its stock reservation succeeded.
- `CONFIRMED` — the reservation was completed.
- `FAILED` — the order failed during creation or was explicitly failed.

## 10. REST API

All order endpoints use JSON request/response bodies where applicable.

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/api/orders` | Create an order and reserve stock | `201 Created` |
| `GET` | `/api/orders` | List all orders | `200 OK` |
| `GET` | `/api/orders/{id}` | Get an order by ID | `200 OK` |
| `GET` | `/api/orders/customer/{customerId}` | List orders for a customer | `200 OK` |
| `POST` | `/api/orders/{id}/confirm` | Complete the reservation and confirm the order | `200 OK` |
| `POST` | `/api/orders/{id}/fail` | Release the reservation and fail the order | `200 OK` |

### 10.1 Create an order

```http
POST /api/orders
Content-Type: application/json
```

Request body:

```json
{
  "customerId": 10,
  "productId": 1,
  "quantity": 2
}
```

`customerId`, `productId`, and `quantity` are required. IDs must be positive, and quantity must be at least `1`. The client does not supply the price, total, flash-sale flag, status, or timestamps; Order Service determines those values.

Example response:

```json
{
  "id": 1001,
  "customerId": 10,
  "productId": 1,
  "quantity": 2,
  "unitPrice": 199.99,
  "totalAmount": 399.98,
  "flashSale": true,
  "status": "CREATED",
  "createdAt": "2026-12-09T10:30:00",
  "updatedAt": "2026-12-09T10:30:00"
}
```

The response values and timestamps above are illustrative. Timestamps use the `LocalDateTime` format without a timezone or UTC offset.

### 10.2 Read orders

```http
GET /api/orders
GET /api/orders/1001
GET /api/orders/customer/10
```

The list endpoints return arrays of order responses. A customer with no orders receives an empty array.

### 10.3 Confirm an order

```http
POST /api/orders/1001/confirm
```

Returns the updated order with status `CONFIRMED` after Inventory Service completes the stock reservation.

### 10.4 Fail an order

```http
POST /api/orders/1001/fail
```

Returns the updated order with status `FAILED` after Inventory Service releases its reservation.

## 11. Errors

| Situation | HTTP status | Response |
|---|---:|---|
| Order or product does not exist | `404 Not Found` | `{"message":"..."}` |
| Invalid request fields, unavailable product, failed reservation, or invalid status transition | `400 Bad Request` | Validation field messages or `{"message":"..."}` |
| Product or Inventory Service is unavailable, or returns an unusable response | `503 Service Unavailable` | `{"message":"..."}` |

An order can be confirmed or explicitly failed only while its status is `CREATED`.

## 12. Test the API

You can use Postman or `curl`. For example, list orders:

```bash
curl http://localhost:8083/api/orders
```

Create an order:

```bash
curl -X POST http://localhost:8083/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":10,"productId":1,"quantity":2}'
```

In Postman:

1. Select the required HTTP method.
2. Enter the endpoint URL, such as `http://localhost:8083/api/orders`.
3. For order creation, select **Body → raw → JSON** and enter the request body shown above.
4. Click **Send**.

Recommended test sequence:

1. Ensure the product exists, is `ACTIVE`, and has sufficient inventory.
2. Create an order and verify the returned price, total, and `CREATED` status.
3. Confirm the order and verify its status is `CONFIRMED` and the inventory reservation is completed.
4. Create another order and fail it; verify its status is `FAILED` and reserved stock is released.
5. Try invalid IDs, a quantity below `1`, and confirming or failing an order that is no longer `CREATED`.

## 13. Actuator endpoints

The service also exposes:

| Method | Path | Description |
|---|---|---|
| `GET` | `/actuator/health` | Application health |
| `GET` | `/actuator/info` | Application info |

These are the actuator web endpoints enabled in the current configuration.
