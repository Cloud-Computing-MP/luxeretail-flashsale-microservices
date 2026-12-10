# Microservices-Based E-Commerce System

## 1. Project Overview

This project is a microservices-based e-commerce application developed using Spring Boot and PostgreSQL.

The system consists of three independent microservices:

1. Product Service
2. Inventory Service
3. Order Service

Each service has its own database and is responsible for a specific business function. The services communicate with each other through REST APIs.

## 2. System Architecture

### Microservices

| Service | Port | Database | Responsibility |
|---|---:|---|---|
| Product Service | 8081 | product_db | Product management and pricing |
| Inventory Service | 8082 | inventory_db | Stock management and reservations |
| Order Service | 8083 | order_db | Order creation and processing |

### Communication Flow

The main communication flow is:

Customer → Order Service → Product Service

Customer → Order Service → Inventory Service

The Order Service acts as the coordinator between Product and Inventory services.

### Order Processing Flow (MAIN FLOW)

1. Customer submits an order request.
2. Order Service receives the request.
3. Order Service communicates with Product Service to retrieve product information and the current selling price.
4. Product Service calculates the applicable price, including Flash Sale pricing when active.
5. Order Service communicates with Inventory Service to reserve the requested quantity.
6. If stock is available, the reservation is successful and the order is created with CREATED status.
7. When the order is confirmed, Order Service sends a completion request to Inventory Service.
8. Inventory Service deducts the purchased quantity from total stock.
9. Order status changes to CONFIRMED.

If stock reservation fails, the order is marked as FAILED.

## 3. Technologies Used

- Java
- Spring Boot
- Spring Data JPA
- PostgreSQL
- REST APIs
- Maven
- Postman
- Hibernate

## 4. Prerequisites

Install the following software:

- JDK (version compatible with the project)
- Maven
- PostgreSQL
- Postman
- IntelliJ IDEA or another Java IDE

## 5. Database Configuration

Create the following PostgreSQL databases:

```sql
CREATE DATABASE product_db;
CREATE DATABASE inventory_db;
CREATE DATABASE order_db;
```

Configure the database connection details in each service's `application.properties` file.

Make sure the PostgreSQL server is running before starting the microservices.

## 6. Running the Microservices

Run each service in a separate terminal.

### 6.1 Start Product Service

```bash
cd product-service
mvn spring-boot:run
```

Port: 8081

### 6.2 Start Inventory Service

```bash
cd inventory-service
mvn spring-boot:run
```

Port: 8082

### 6.3 Start Order Service

```bash
cd order-service
mvn spring-boot:run
```

Port: 8083

Wait until all three services start successfully.

## 7. Testing with Postman

### Test 1: Create Product 

Method: POST

Create a product using Postman:

1. Select `POST`.
2. Enter `http://localhost:8081/api/products`.
3. Select **Body → raw → JSON**.
4. Enter a valid product JSON body.
5. Click **Send**.
 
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

### Test 2: Retrieve Product Details

Method: GET

```http
http://localhost:8081/api/products/{productId}
```

Expected result:

- Product details should be returned.
- Product price should be available.
- Product status should be ACTIVE.


### Test 3: Create Inventory

Method: POST

```http
http://localhost:8082/api/inventory
```

Example request:

```json
{
  "productId": 1,
  "totalQuantity": 100
}
```

### Test 4: Check Inventory

Method: GET

```http
http://localhost:8082/api/inventory/{productId}
```

Expected result:

The inventory service should return the available stock and reservation information.

### Test 5: Create an Order

Method: POST

```http
http://localhost:8083/api/orders
```

Example request body:

```json
{
  "productId": 1,
  "quantity": 2
}
```

The Order Service retrieves the current price from Product Service.

Expected processing:

1. Retrieve product information.
2. Calculate the applicable selling price.
3. Request stock reservation from Inventory Service.
4. Save the order with CREATED status.


### Test 6: Verify Stock Reservation

Method: GET

```http
http://localhost:8082/api/inventory/{productId}
```

Verify that the requested quantity has been reserved.

For example, if the initial stock is 10 and the order quantity is 2, the available stock should become 8.

### Test 7: Confirm the Order

```http
http://localhost:8082/api/orders/{id}/confirm
```
 
 `POST /api/orders/{id}/confirm` is allowed only for a `CREATED` order. It asks Inventory Service to complete the reservation (deducting stock), then changes the order status to `CONFIRMED`.

Use the order confirmation endpoint implemented in the Order Service.

The expected processing is:

1. Order Service sends a completion request to Inventory Service.
2. Inventory Service deducts the purchased quantity.
3. Reserved quantity is reduced.
4. Order status changes to CONFIRMED.

Verify the updated inventory and order status.

## 8. Additional Test Scenarios

### Scenario 1: Successful Order

- Product exists.
- Stock is available.
- Order is successfully created.
- Order can be confirmed.

Expected status: CONFIRMED after completion.

### Scenario 2: Insufficient Stock

Submit an order requesting more stock than is available.

Expected result:

- Inventory reservation fails.
- Order status becomes FAILED.
- Stock must not be incorrectly deducted.

### Scenario 3: Product Not Found

Submit an order using an invalid product ID.

Expected result:

- Product Service returns an appropriate error.
- Order processing fails.

### Scenario 4: Duplicate Stock Reservation

Send the same reservation request twice using the same Order ID.

Expected result:

- Stock must not be reserved twice.
- Duplicate requests should be handled safely.

### Scenario 5: Release Reserved Stock

Simulate an order failure after stock has been reserved.

Order Service should send a release request to Inventory Service.

Expected result:

- Reserved quantity is released.
- Available stock is restored.

### Scenario 6: Flash Sale Pricing

Create or use a product with an active Flash Sale.

Expected result:

- Flash Sale price is used during the valid sale period.
- Normal product price is used when the sale is inactive or expired.

## 9. Order Status Management

The Order Service uses the following statuses:

| Status | Description |
|---|---|
| CREATED | Order created and stock reserved |
| CONFIRMED | Inventory completion successful |
| FAILED | Order processing failed |

## 10. Inventory Management

Inventory Service is responsible for maintaining the actual stock quantity.

It supports three main operations:

- Reserve: Reserve stock for an order.
- Release: Release reserved stock when an order fails.
- Complete: Deduct purchased stock and reduce reserved quantity.

The service also uses database locking and duplicate reservation protection to prevent stock inconsistencies during concurrent requests.

## 11. Database Verification

Use PostgreSQL or pgAdmin to inspect the databases.

Verify the following:

- Product records in `product_db`.
- Stock and reservation records in `inventory_db`.
- Order records and statuses in `order_db`.

After a successful order confirmation, verify that the inventory and order databases reflect the expected changes.

## 12. Conclusion

This project demonstrates a microservices-based e-commerce system using three independent Spring Boot services.

The services communicate through REST APIs while maintaining separate databases and responsibilities.

The implementation demonstrates:

- Independent microservice execution.
- Inter-service REST communication.
- Product and Flash Sale price calculation.
- Inventory reservation and stock management.
- Order lifecycle management.
- Duplicate reservation protection.
- Failure handling and stock release.
- Database consistency during order processing.
