# Inventory Service

Inventory Service manages product stock quantities and stock reservations. It keeps track of total stock, reserved stock, and stock available for new orders.

## 1. Technology stack

- Java 21
- Spring Boot 3.5.6
- Spring Web / REST API
- Spring Data JPA
- PostgreSQL
- Maven

## 2. Service information

| Setting | Value |
|---|---|
| Service | Inventory Service |
| Default port | `8082` |
| Database | `inventory_db` |
| API base path | `/api/inventory` |

Inventory Service has its own database, separate from Product Service's `product_db`.

## 3. Prerequisites

Install:

- JDK 21
- PostgreSQL
- Maven (or use the Maven Wrapper)
- Git, if cloning the repository

Verify the installations:

```bash
java -version
mvn -version
psql --version
```

## 4. Create the PostgreSQL database
 
Create the database:

```sql
CREATE DATABASE inventory_db;
```
The database must exist before starting the service.

The Inventory Service data model discussed for this project contains two main entities/tables:

### Inventory

| Field | Purpose |
|---|---|
| `id` | Inventory record identifier |
| `productId` | Product identifier associated with this stock |
| `totalQuantity` | Total physical stock quantity recorded |
| `reservedQuantity` | Quantity currently reserved for orders |
| `createdAt` | Record creation timestamp |
| `updatedAt` | Last update timestamp |
| `version` | Version field used for optimistic version checking |



### StockReservation

Tracks stock reserved for an order. The discussed fields include:

- `orderId`
- `productId`
- `quantity`
- `status`
- Reservation record identifier and timestamps

Reservation status values:

RESERVED – Order එක වෙනුවෙන් stock එක වෙන්කර තිබෙනවා.
RELEASED – Order එක fail/cancel වීම නිසා stock එක නිදහස් කර තිබෙනවා.
COMPLETED – Order එක සාර්ථක වීමෙන් පසු stock එක deduct කර තිබෙනවා.

- `RESERVED` — stock has been reserved.
- `RELEASED` — a previous reservation has been released.
- `COMPLETED` — the reservation has been completed and stock deducted.

> Exact SQL column names, ID generation strategy, timestamp mapping, and Hibernate schema-generation settings must match the entity classes/configuration in the repository. Creating the database alone does not create these tables unless JPA schema generation or migrations are configured.



## 5. Configure database connection

The application reads its PostgreSQL connection details from:

 ```
set DB_URL=jdbc:postgresql://localhost:5432/inventory_db
set DB_USERNAME=postgres
set DB_PASSWORD=your_postgres_password
```
Ensure that the Spring Boot datasource configuration uses these variables. Do not commit actual passwords to source control.



## 6. Run the service

Run from the Inventory Service project directory.

With Maven:

```bash
mvn spring-boot:run
```

With Maven Wrapper on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

With Maven Wrapper on Linux/macOS:

```bash
./mvnw spring-boot:run
```

Build:

```bash
mvn clean package -DskipTests
```

The service should be available at:

```text
http://localhost:8082
```

## 7. Main features and stock calculation

Inventory Service provides:

- Create an inventory record for a product.
- Retrieve inventory records.
- Look up stock for a particular product.
- Update a product's total stock quantity.
- Reserve stock for an order.
- Release a previous reservation.
- Complete a reservation and deduct stock.
- Track reservation status.
- Prevent reserving more stock than is available.
- Protect stock updates against concurrent requests using transactional operations and a pessimistic write lock. The entity also uses a `@Version` field for version checking.


### Available stock

The available quantity is calculated as:

```text
availableQuantity = totalQuantity - reservedQuantity
```

Example:

```text
totalQuantity    = 100
reservedQuantity = 20
availableQuantity = 80
```

### Reservation lifecycle

 
1. **Reserve:** increase `reservedQuantity` by the requested quantity and create a reservation with status `RESERVED`.
2. **Release:** decrease `reservedQuantity` by the reservation quantity and change the reservation status to `RELEASED`.
3. **Complete:** decrease both `totalQuantity` and `reservedQuantity` by the reservation quantity and change the status to `COMPLETED`.

මේ logic එකේ වැදගත් කරුණු:
- Reserve කරනකොට reservedQuantity වැඩි වෙනවා.
- Release කරනකොට reservedQuantity අඩු වෙනවා.
- Complete කරනකොට totalQuantity සහ reservedQuantity දෙකම අඩු වෙනවා.
- Available stock එක ගණනය කරන්නේ totalQuantity - reservedQuantity විදිහට.
- Reserve/Release/Complete operations එක database transaction එකක් ඇතුළේ සිදු වෙනවා.

A reservation should only be transitioned from its valid current state. A reservation that has already been released or completed must not be processed as if it were still reserved.

## 8. REST API endpoints

Base URL:

```text
http://localhost:8082
```

Base API path:

```text
/api/inventory
```

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/inventory` | Create an inventory record |
| `GET` | `/api/inventory` | Get inventory records |
| `GET` | `/api/inventory/{productId}` | Get stock details for a product |
| `PUT` | `/api/inventory/{productId}` | Update stock details for a product |
| `POST` | `/api/inventory/reserve` | Reserve stock for an order |
| `POST` | `/api/inventory/release` | Release a stock reservation |
| `POST` | `/api/inventory/complete` | Complete a reservation and deduct stock |

### 8.1 Create an inventory record

```http
POST /api/inventory
Content-Type: application/json
```

Example request:

```json
{
  "productId": 1,
  "totalQuantity": 100
}
```

The service creates an inventory record for the product. `reservedQuantity` starts at zero for a new stock record, according to the described stock model.

### 8.2 Get all inventory records

```http
GET /api/inventory
```

Returns inventory records with stock quantities.

### 8.3 Get inventory by product ID

```http
GET /api/inventory/{productId}
```

Example:

```http
GET /api/inventory/1
```

The response includes fields such as:

```json
{
  "id": 1,
  "productId": 1,
  "totalQuantity": 100,
  "reservedQuantity": 20,
  "availableQuantity": 80,
  "createdAt": "2026-12-08T10:00:00",
  "updatedAt": "2026-12-08T10:30:00"
}
```

The timestamp values above are illustrative.

### 8.4 Update inventory

```http
PUT /api/inventory/{productId}
Content-Type: application/json
```

Example:

```http
PUT /api/inventory/1
```

Use the update request fields accepted by the project's update DTO. The exact DTO contract should be checked against the controller implementation.

### 8.5 Reserve stock

```http
POST /api/inventory/reserve
Content-Type: application/json
```

Request body:

```json
{
  "orderId": 1001,
  "productId": 1,
  "quantity": 2
}
```

Behavior:

- Checks that the inventory record exists.
- Checks that sufficient available stock exists.
- Increases `reservedQuantity`.
- Creates a reservation with status `RESERVED`.

### 8.6 Release reserved stock

```http
POST /api/inventory/release
Content-Type: application/json
```

Request body:

```json
{
  "orderId": 1001,
  "productId": 1
}
```

Behavior:

- Finds the reservation for the order and product.
- Releases the reserved quantity.
- Decreases `reservedQuantity`.
- Changes reservation status to `RELEASED`.

### 8.7 Complete a reservation

```http
POST /api/inventory/complete
Content-Type: application/json
```

Request body:

```json
{
  "orderId": 1001,
  "productId": 1
}
```

Behavior:

- Finds the reservation for the order and product.
- Deducts the reserved quantity from `totalQuantity`.
- Decreases `reservedQuantity` by the same quantity.
- Changes reservation status to `COMPLETED`.

## 9. Validation and error handling

The discussed service behavior includes:

| Situation | Expected HTTP status |
|---|---:|
| Insufficient available stock | `400 Bad Request` |
| Inventory record does not exist | `404 Not Found` |
| Duplicate/conflicting reservation | `409 Conflict` |

The service should reject invalid quantities and invalid reservation state transitions. The precise validation annotations and error response JSON depend on the implementation's DTOs and exception handler.

## 10. Test the API

You can use Postman or curl.

Get all inventory records:

```bash
curl http://localhost:8082/api/inventory
```

Get stock for product ID 1:

```bash
curl http://localhost:8082/api/inventory/1
```

For POST requests in Postman:

1. Select the required HTTP method.
2. Enter the endpoint URL.
3. Select **Body → raw → JSON**.
4. Enter the request body shown in the relevant endpoint section.
5. Click **Send**.

Recommended test sequence:

1. Create an inventory record.
2. Retrieve its stock details.
3. Reserve a quantity that is within available stock.
4. Retrieve the stock again and verify that available stock has decreased.
5. Release the reservation and verify that available stock is restored.
6. Reserve stock again and complete the reservation.
7. Verify that both total stock and reserved stock have decreased as expected.
8. Try reserving more than the available quantity and verify that the request is rejected.

## 11. Service responsibility

Inventory Service is responsible for stock quantities and reservation lifecycle management. Product catalogue information such as product name, description, category, regular price, and flash-sale configuration belongs to Product Service.
