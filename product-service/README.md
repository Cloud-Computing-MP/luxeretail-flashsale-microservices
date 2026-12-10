# 1. LuxeRetail Product Service

The Product Service is a Spring Boot REST API for managing the LuxeRetail product catalogue. It stores product details in PostgreSQL and includes product lifecycle status and scheduled flash-sale support.

## 2. Features

- Create, retrieve, update, and delete products.
- List all products or retrieve one product by its ID.
- List currently active flash-sale products.
- Product Status management (ACTIVE, OUT_OF_STOCK, DISCONTINUED).
- Validate required product fields, string lengths, and prices.
- Flash Sale flag management.
- Flash Sale Price management.
- Flash Sale Start and End Time management.
- Currently Active Flash Sale Products filtering.
- Flash Sale Price validation.
- Product Not Found සහ Invalid Request error handling.
- Expose Spring Boot Actuator health and info endpoints.

## 3. Requirements

- Java 17 or later
- Maven
- PostgreSQL (or Docker to run PostgreSQL)

## 4. Database setup

The service connects to a PostgreSQL database named `product_db` on port `5432`. The database must exist before starting the service; Hibernate creates or updates the `product` table at application startup because `spring.jpa.hibernate.ddl-auto` is set to `update`.

### Option A: Create a local PostgreSQL database

If PostgreSQL is installed and PgAdmin is available, create the database with a PostgreSQL role that the service can use:


### 5. Database contents

Hibernate manages the `product` table. Product records include:

| Field | Description |
| --- | --- |
| `id` | Generated product identifier |
| `name` | Required product name, up to 150 characters |
| `description` | Optional product description |
| `price` | Required regular price, stored with two decimal places |
| `category` | Required category, up to 100 characters |
| `imageUrl` | Optional image URL, up to 500 characters |
| `status` | `ACTIVE`, `OUT_OF_STOCK`, or `DISCONTINUED` |
| `isFlashSale` | Whether flash-sale details are enabled |
| `flashSalePrice` | Optional discounted price |
| `saleStartTime`, `saleEndTime` | Optional flash-sale interval |
| `createdAt`, `updatedAt` | Automatically maintained timestamps |

Prices use decimal numeric storage rather than floating-point storage. Status is stored as its enum name. The service has no product-to-other-table relationships. Do not create the table manually; Hibernate will create or update it when the application starts. `ddl-auto=update` is convenient for development, but production deployments should use a controlled schema migration process.



## 6. Configuration

The defaults are defined in `src/main/resources/application.yaml`. Override them with environment variables:

| Variable | Default | Description |
| --- | --- | --- |
| `DB_HOST` | `localhost` | PostgreSQL server host |
| `DB_USER` | `postgres` | PostgreSQL username |
| `DB_PASS` | `1234` | PostgreSQL (PgAdmin) password |

The JDBC URL is `jdbc:postgresql://${DB_HOST}:5432/product_db?sslmode=disable`. The service listens on port `8081`.



## 7. Run the service

From the `product-service` directory, with PostgreSQL running and `product_db` created:

```powershell
mvn spring-boot:run
```
The API base URL is `http://localhost:8081`.



### 8. Build and test

```powershell
mvn test
mvn clean package -DskipTests
```



### 9. Run with Docker

Build the image from the `product-service` directory:

```powershell
docker build -t luxeretail-product-service .
```
Run it against PostgreSQL running on the host machine:

```powershell
docker run --name product-service `
  -p 8081:8081 `
  -e DB_HOST=host.docker.internal `
  -e DB_USER=postgres `
  -e DB_PASS=1234 `
  luxeretail-product-service
```

For production, provide secrets through your deployment platform instead of putting passwords in commands or source control. If PostgreSQL runs in another container, put both containers on the same Docker network and set `DB_HOST` to the PostgreSQL container or service name.



## 10. REST API

All product endpoints use the `/api/products` base path and JSON request/response bodies.

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/api/products` | Create a product | `201 Created` |
| `GET` | `/api/products` | List all products | `200 OK` |
| `GET` | `/api/products/flash-sales` | List active flash-sale products | `200 OK` |
| `GET` | `/api/products/{id}` | Get a product by ID | `200 OK` |
| `PUT` | `/api/products/{id}` | Replace a product's editable fields | `200 OK` |
| `DELETE` | `/api/products/{id}` | Delete a product | `204 No Content` |

`GET /api/products/flash-sales` returns products only when the flash sale is enabled, the product status is `ACTIVE`, and the current service time is between the inclusive sale start and end times. The endpoint returns an empty list when no products qualify.


## 11. Test the API

You can test the endpoints using Postman.

Example:

```bash
  http://localhost:8081/api/products
```

Create a product using Postman:

1. Select `POST`.
2. Enter `http://localhost:8081/api/products`.
3. Select **Body → raw → JSON**.
4. Enter a valid product JSON body.
5. Click **Send**.



### 12. Create or update request

`POST /api/products` and `PUT /api/products/{id}` use the same request shape. `description`, `imageUrl`, and flash-sale values are optional when `isFlashSale` is `false`.

```json
{
  "name": "Luxe Leather Handbag",
  "description": "A structured everyday handbag.",
  "price": 249.99,
  "category": "Accessories",
  "imageUrl": "https://example.com/handbag.jpg",
  "status": "ACTIVE",
  "isFlashSale": true,
  "flashSalePrice": 199.99,
  "saleStartTime": "2026-12-01T09:00:00",
  "saleEndTime": "2026-12-10T23:59:00"
}
```

Request validation rules:

- `name` and `category` are required and cannot be blank.
- `price` is required, greater than zero, and supports up to two fractional digits.
- `status` is required and must be one of the documented product statuses.
- `imageUrl` is limited to 500 characters; `name` to 150 and `category` to 100.
- When `isFlashSale` is `true`, `flashSalePrice`, `saleStartTime`, and `saleEndTime` are required. The sale price must be less than the regular price, and the end time must be after the start time.
- When `isFlashSale` is `false`, flash-sale values are cleared when the product is created or updated.

The example timestamps use the `LocalDateTime` format `yyyy-MM-dd'T'HH:mm:ss`; no timezone or UTC offset is included.


### 13. Product response for create and update

Product reads and successful creates/updates return the product fields, including its generated `id` and timestamps:

```json
{
  "id": 1,
  "name": "Luxe Leather Handbag",
  "description": "A structured everyday handbag.",
  "price": 249.99,
  "category": "Accessories",
  "imageUrl": "https://example.com/handbag.jpg",
  "status": "ACTIVE",
  "isFlashSale": true,
  "flashSalePrice": 199.99,
  "saleStartTime": "2026-12-01T09:00:00",
  "saleEndTime": "2026-12-10T23:59:00",
  "createdAt": "2026-11-30T12:30:00",
  "updatedAt": "2026-11-30T12:30:00"
}
```

### 14. Errors

- `404 Not Found` when a requested product ID does not exist. The response contains a `message`.
- `400 Bad Request` for bean validation failures or invalid flash-sale details. Validation responses map field names to validation messages; flash-sale errors contain a `message`.




### 15. Actuator endpoints

The service also exposes:

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/actuator/health` | Application health |
| `GET` | `/actuator/info` | Application info |

These are the only actuator web endpoints enabled in the current configuration.