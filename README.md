# E-commerce Order Management Platform

## Project Overview

A backend application for managing an e-commerce ordering workflow, built using Java and Spring Boot.

The application provides REST APIs for customer registration, product management, shopping cart operations, order placement, order retrieval, and order cancellation.

The system also manages product inventory by tracking available and reserved stock quantities. When an order is placed, the required stock is reserved, and when an eligible order is canceled, the reserved stock is restored.

The project focuses on backend engineering practices such as layered architecture, RESTful API design, transaction management, data persistence, input validation, exception handling, and automated unit testing.

## Technology Stack

- **Language:** Java 17
- **Framework:** Spring Boot
- **Build Tool:** Maven
- **Database:** PostgreSQL
- **ORM:** Spring Data JPA / Hibernate
- **Database Migration:** Flyway
- **Validation:** Jakarta Bean Validation
- **Security:** Spring Security
- **Testing:** JUnit 5, Mockito
- **API Testing:** Postman
- **Version Control:** Git and GitHub

## Architecture

The application follows a layered architecture with feature-based package organization.

Each feature separates responsibilities into different layers:

- **Controller:** Handles HTTP requests and responses.
- **Service:** Contains business logic and transaction management.
- **Repository:** Handles database operations using Spring Data JPA.
- **Entity:** Represents database entities and relationships.
- **DTO:** Defines request and response objects.
- **Mapper:** Converts entities into response DTOs and vice versa.

### Package Structure

```text
com.ec.ecommerceordermanagement
├── user
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
├── product
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
├── cart
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
├── order
│   ├── controller
│   ├── service
│   ├── repository
│   ├── entity
│   ├── dto
│   └── mapper
└── common
    └── exception

```

## Core Features

### User Management
- Customer registration with password encryption using BCrypt.
- Automatic shopping cart creation upon successful registration.
- Retrieve customer information.
- Duplicate email validation.

### Product Management
- Create and retrieve products.
- List active products.
- Update product information.
- Soft-deactivate products instead of physically deleting them.

### Inventory Management
- Track available and reserved stock quantities.
- Initialize inventory automatically when a product is created.
- Update available stock.
- Validate stock availability before order placement.
- Move stock from available to reserved when an order is placed.
- Restore reserved stock when an eligible order is canceled.

### Shopping Cart
- Retrieve a customer's shopping cart.
- Add products to the cart.
- Increase quantity when an existing product is added again.
- Update item quantities.
- Validate product availability and stock.
- Remove individual items.
- Clear the entire cart.

### Order Management
- Place orders using shopping cart items.
- Validate inventory before placing an order.
- Store product name and price snapshots in order items.
- Calculate order totals.
- Retrieve individual orders and customer order history.
- Cancel eligible orders.
- Restore reserved inventory when an order is canceled.
- Prevent cancellation of confirmed or already-canceled orders.

### Exception Handling and Validation
- Centralized exception handling.
- Standardized API error responses.
- Request validation using Jakarta Bean Validation.
- Appropriate HTTP status codes for success and failure scenarios.

## Key Business Workflows

### Order Placement

1. Customer adds products to the shopping cart.
2. Customer requests order placement.
3. The application validates that the cart is not empty.
4. Available inventory is checked for every cart item.
5. An order is created with a `PLACED` status.
6. Order items are created with product name and price snapshots.
7. Available stock is moved to reserved stock.
8. The shopping cart is cleared.
9. The order response is returned to the customer.

All order placement operations are executed within a transaction to maintain data consistency.

### Order Cancellation

1. Customer requests cancellation of an existing order.
2. The application verifies order ownership.
3. The order status is checked for cancellation eligibility.
4. Reserved inventory is restored to available inventory.
5. The order status is updated to `CANCELLED`.

Confirmed and already-canceled orders cannot be canceled.

## REST API Endpoints

All endpoints are exposed under the `/api` base path.

### User Management

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users` | Register a customer |
| GET | `/api/users/{userId}` | Retrieve customer details |

### Product Management

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/products` | Create a product |
| GET | `/api/products/{id}` | Retrieve product details |
| GET | `/api/products` | Retrieve active products |
| PUT | `/api/products/{id}` | Update product details |
| DELETE | `/api/products/{id}` | Soft-deactivate a product |

### Inventory Management

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/products/{productId}/inventory` | Retrieve product inventory |
| PUT | `/api/products/{productId}/inventory` | Update available stock |

### Shopping Cart

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users/{userId}/cart` | Retrieve shopping cart |
| POST | `/api/users/{userId}/cart/items` | Add an item to the cart |
| PUT | `/api/users/{userId}/cart/items/{productId}` | Update item quantity |
| DELETE | `/api/users/{userId}/cart/items/{productId}` | Remove an item |
| DELETE | `/api/users/{userId}/cart/items` | Clear shopping cart |

### Order Management

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/users/{userId}/orders` | Place an order |
| GET | `/api/users/{userId}/orders/{orderId}` | Retrieve order details |
| GET | `/api/users/{userId}/orders` | Retrieve customer order history |
| PUT | `/api/users/{userId}/orders/{orderId}/cancel` | Cancel an eligible order |


## Prerequisites

Make sure the following are installed:

- Java 17
- Maven 3.9+
- PostgreSQL 17
- Git

## Local Setup

### 1. Clone the Repository

```bash
git clone https://github.com/SahilKhairnar/ecommerce-order-management.git
cd ecommerce-order-management
```

### 2. Create the PostgreSQL Database

Connect to PostgreSQL and execute:

```sql
CREATE DATABASE ecommerce_order_management;
```

### 3. Configure Database Credentials

Copy the example configuration:

```bash
cp src/main/resources/application-local.properties.example \
   src/main/resources/application-local.properties
```

Update `application-local.properties` with your local PostgreSQL username and password.

### 4. Run the Application

Start the application using Maven:

```bash
mvn spring-boot:run
```

The application uses the `local` Spring profile and connects to PostgreSQL on port `5432`.

Flyway automatically applies the database migrations during application startup.

### 5. Run Automated Tests

Execute the complete test suite:

```bash
mvn clean test
```
