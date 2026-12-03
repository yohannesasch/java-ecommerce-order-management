# E-Commerce Order Management System

A console-based E-Commerce Order Management System built with **Java 21, JDBC, MySQL, and Maven**, following layered architecture, object-oriented design principles, and professional backend engineering practices.

The application simulates essential e-commerce operations, including product management, customer management, shopping carts, order processing, inventory management, and business reporting.

**Version 2 introduces persistent MySQL storage**, JDBC-based repository implementations, HikariCP connection pooling, and transaction management to ensure data consistency during critical business operations.

## Project Overview

The E-Commerce Order Management System provides a structured implementation of the core operations of an online shopping platform.

The application follows a layered architecture that separates business logic from data access and user interaction. Repository interfaces allow the application to use either in-memory or JDBC-based implementations without requiring major changes to the service layer.

The current application uses MySQL for persistent storage.

## Features

### 1. Product Management
- Create and manage products.
- Retrieve products by ID.
- List all products.
- Update product prices.
- Update product stock quantities.
- Activate and deactivate products.
- Prevent duplicate product IDs.
- Persist product information in MySQL.

### 2. Customer Management
- Register customers.
- Retrieve customer information.
- List registered customers.
- Update customer names and email addresses.
- Activate and deactivate customer accounts.
- Prevent duplicate customer IDs and email addresses.
- Persist customer information in MySQL.

### 3. Shopping Cart Management
- Create shopping carts for customers.
- Add products to shopping carts.
- Automatically merge duplicate products.
- Update product quantities.
- Remove products from carts.
- Calculate cart totals.
- Clear shopping carts.
- Persist shopping cart information in MySQL.

### 4. Order Management
- Place orders using shopping cart contents.
- Validate customer and product availability.
- Check product stock before placing orders.
- Automatically update inventory after successful orders.
- Preserve product names and prices as order-item snapshots.
- Manage the order lifecycle:
  - PLACED
  - CONFIRMED
  - SHIPPED
  - DELIVERED
  - CANCELLED
- Cancel eligible orders and restore inventory.
- Prevent invalid order state transitions.
- Retrieve orders by ID and customer.
- Persist orders and order items in MySQL.

### 5. Reporting and Analytics
- Calculate total revenue.
- Count total orders.
- Generate order statistics by status.
- Identify best-selling products.
- Calculate revenue by product.
- Identify top customers by spending.
- Find low-stock products.
- Generate customer order statistics.

### 6. Database and Transaction Management
- JDBC-based database connectivity.
- MySQL relational database integration.
- HikariCP connection pooling.
- Reusable connection provider.
- Centralized transaction management.
- Transaction commit and rollback.
- Nested transaction support.
- Atomic order placement and cancellation.
- Database constraints and indexes.
- UTC-based timestamp handling.

### 7. Exception Handling and Validation
- Custom exception hierarchy.
- Centralized validation utilities.
- Input validation and business rule enforcement.
- Meaningful exceptions for missing resources, duplicate resources, and invalid business operations.
- Database exception handling.

## Architecture

The application follows a layered architecture:

```text
Console Layer
     |
     v
Service Layer
     |
     v
Repository Interfaces
     |
     +----------------------+
     |                      |
     v                      v
In-Memory Repositories   JDBC Repositories
                            |
                            v
                   Connection Provider
                            |
                            v
                    Transaction Manager
                            |
                            v
                      HikariCP Pool
                            |
                            v
                         MySQL
```

### Project Structure

```text
src/
├── main/
│   ├── java/
│   │   └── com/yohannes/ecommerce/
│   │       ├── config/
│   │       ├── console/
│   │       ├── domain/
│   │       ├── exception/
│   │       ├── reporting/
│   │       ├── repository/
│   │       │   ├── impl/
│   │       │   └── jdbc/
│   │       ├── service/
│   │       ├── transaction/
│   │       ├── validation/
│   │       └── Main.java
│   │
│   └── resources/
│       └── db/
│           └── migration/
│               └── V1__create_schema.sql
│
└── test/
    └── java/
        └── com/yohannes/ecommerce/
```

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Domain | Represents business entities and their invariants. |
| Repository | Defines data access contracts. |
| In-Memory Repository | Provides in-memory data storage. |
| JDBC Repository | Implements database operations using JDBC. |
| Service | Implements business logic and application operations. |
| Transaction | Manages database transactions and connection handling. |
| Config | Configures database connection pooling. |
| Exception | Defines application-specific exceptions. |
| Validation | Provides reusable input validation utilities. |
| Reporting | Generates business reports and analytics. |
| Console | Handles user interaction. |

## Database Design

The application uses **MySQL** as its relational database.

Database name: `ecommerce_db`

The schema contains six tables:

| Table | Purpose |
|---|---|
| `customers` | Stores customer information. |
| `products` | Stores product information and inventory. |
| `shopping_carts` | Stores customer shopping carts. |
| `cart_items` | Stores products and quantities in shopping carts. |
| `orders` | Stores order information and status. |
| `order_items` | Stores purchased products and price snapshots. |

### Database Engineering Practices

- Primary keys and foreign key constraints.
- Unique constraints for customer email addresses.
- Check constraints for prices, quantities, and order statuses.
- Indexes for frequently queried columns.
- Appropriate deletion rules using `CASCADE` and `RESTRICT`.
- `DECIMAL` for accurate monetary values.
- Product name and price snapshots in order items.
- UTC timestamp handling.
- Database-level integrity enforcement.

The database schema is available at:

`src/main/resources/db/migration/V1__create_schema.sql`

## Technologies Used

- **Java 21** – Primary programming language.
- **Maven** – Build and dependency management.
- **MySQL 8.0** – Relational database.
- **JDBC** – Database connectivity.
- **MySQL Connector/J** – MySQL JDBC driver.
- **HikariCP** – Database connection pooling.
- **JUnit 5** – Automated testing.
- **Mockito** – Mocking and unit testing.
- **Git** – Version control.
- **GitHub** – Source code hosting and collaboration.
- **BigDecimal** – Accurate monetary calculations.

## Engineering Practices

This project applies several professional software engineering practices:

- Object-Oriented Programming (OOP).
- SOLID design principles.
- Separation of Concerns.
- Layered Architecture.
- Repository Pattern.
- Service Layer Pattern.
- Dependency Injection through constructors.
- Encapsulation and immutability where appropriate.
- Custom exception handling.
- Centralized input validation.
- JDBC resource management.
- Connection pooling.
- Transaction management and rollback.
- Database normalization and constraints.
- Automated unit and integration testing.
- Git feature branches and pull requests.

## Getting Started

### Prerequisites

Make sure you have installed:

- Java Development Kit (JDK) 21 or later.
- Apache Maven.
- MySQL Server 8.0 or later.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/yohannesasch/java-ecommerce-order-management.git
```

### 2. Navigate to the Project

```bash
cd java-ecommerce-order-management
```

### 3. Create the Database

Create the application database in MySQL:

```sql
CREATE DATABASE ecommerce_db;
```

Create a dedicated application user rather than using the MySQL root account:

```sql
CREATE USER 'ecommerce_app'@'localhost'
IDENTIFIED BY 'YOUR_DATABASE_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE
ON ecommerce_db.*
TO 'ecommerce_app'@'localhost';
```

Replace `YOUR_DATABASE_PASSWORD` with your own database password.

### 4. Create the Database Schema

Execute the migration script:

`src/main/resources/db/migration/V1__create_schema.sql`

You can open this file in MySQL Workbench, select the `ecommerce_db` database, and execute the script.

### 5. Configure Environment Variables

The application reads database configuration from environment variables.

Required variables:

| Variable | Example |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/ecommerce_db?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` |
| `DB_USERNAME` | `ecommerce_app` |
| `DB_PASSWORD` | Your database password |

For Windows PowerShell:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/ecommerce_db?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"

$env:DB_USERNAME="ecommerce_app"

$env:DB_PASSWORD="YOUR_DATABASE_PASSWORD"
```

**Security:** Never commit actual database passwords, credentials, or private environment files to GitHub.

### 6. Build the Project

```bash
mvn clean install
```

### 7. Run the Application

```bash
mvn exec:java "-Dexec.mainClass=com.yohannes.ecommerce.Main"
```

### 8. Run Tests

```bash
mvn clean test
```

Database integration tests require a running MySQL instance and valid database configuration.

## Application Screenshots

Screenshots demonstrating the application's functionality are available below.

### Main Menu

![main-menu.png](docs/screenshoots/main-menu.png)

### Product Management

![product-management.png](docs/screenshoots/product-management.png)

### Customer Management

![customer-management.png](docs/screenshoots/customer-management.png)

### Shopping Cart

![shopping-cart.png](docs/screenshoots/shopping-cart.png)

### Order Management

![order-management.png](docs/screenshoots/order-management.png)

### Reporting and Analytics

![reporting.png](docs/screenshoots/reporting.png)

### Test Results

!![img.png](img.png)[test-results.png](docs/screenshoots/test-results.png)

## Project Development Roadmap

### Version 1 — Core E-Commerce System <span>Completed</span>

- [x] Domain modeling.
- [x] Repository layer.
- [x] Service layer.
- [x] Product management.
- [x] Customer management.
- [x] Shopping cart management.
- [x] Order management and lifecycle.
- [x] Inventory management.
- [x] Reporting and analytics.
- [x] Console application.
- [x] Custom exception handling.
- [x] Centralized validation.
- [x] Automated unit testing.

### Version 2 — MySQL Database Integration <span>Completed</span>

- [x] MySQL database design and schema.
- [x] JDBC integration.
- [x] Database-backed repository implementations.
- [x] HikariCP connection pooling.
- [x] Transaction management and rollback.
- [x] Atomic order placement and cancellation.
- [x] Database constraints and indexes.
- [x] Database integration testing.
- [x] JDBC application integration.
- [x] Persistent data storage.

### Future Development

- [ ] Spring Boot REST API.
- [ ] Authentication and authorization.
- [ ] API documentation.
- [ ] Docker containerization.
- [ ] Concurrency and performance testing.
- [ ] Deployment.

## Author

**Yohannes Aschalew**

Software Engineering Student | Java Backend Developer in Progress

GitHub: [@yohannesasch](https://github.com/yohannesasch)

## License

This project is licensed under the MIT License.

See the [LICENSE](LICENSE) file for details.