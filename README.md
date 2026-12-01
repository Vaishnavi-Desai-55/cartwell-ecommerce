# Cartwell — E-Commerce Platform

A full-stack e-commerce application built with **Spring Boot, Spring Security, JWT, Spring Data JPA, MySQL, React, and Vite**.

Cartwell provides a customer shopping experience together with an admin console for catalog, inventory, orders, shipping, and coupons. The backend also demonstrates transactional order processing, pessimistic locking for inventory, payment callback idempotency, order status history, shipping tracking, and invoice generation.

> **Project status:** Week 2 e-commerce project completed and verified through the main customer and admin flows.

---

## Features
## Screenshots

### Customer Storefront

![Shop Home](screenshots/01-shop-home.png)

![Product Details](screenshots/02-product-details.png)

### Shopping & Checkout

![Cart](screenshots/03-cart.png)

![Wishlist](screenshots/04-wishlist.png)

![Checkout](screenshots/05-checkout.png)

![Payment](screenshots/06-payment.png)

### Orders & Tracking

![Order Confirmation](screenshots/07-order-confirmation.png)

![Order Tracking](screenshots/08-order-tracking.png)

### Admin Panel

![Admin Dashboard](screenshots/09-admin-dashboard.png)

![Admin Orders and Shipping](screenshots/10-admin-orders.png)


### Customer

- User registration and login
- JWT-based authentication
- Product browsing and category filtering
- Product variants with SKU, size, color, and price
- Product inventory visibility
- Shopping cart
- Wishlist
- Saved delivery addresses
- Coupon application at checkout
- Order placement and cancellation
- Payment simulation with success/failure callbacks
- Customer order history and order details
- Order tracking and status history
- Shipping status visibility
- Invoice generation/viewing
- Product reviews and ratings

### Admin

- Admin dashboard
- Product management
- Category management
- Product variant management
- Inventory management
- Order management
- Order status progression
- Shipping management
- Tracking number management
- Coupon management
- Order status history
- Revenue/order summary information

### Backend engineering highlights

- Stateless JWT authentication
- BCrypt password hashing
- Role-based authorization (`CUSTOMER`, `ADMIN`)
- Transactional order placement
- Pessimistic locking for inventory rows
- Consistent inventory lock ordering to reduce deadlock risk
- Pessimistic locking for order/payment operations
- Overselling protection during concurrent order placement
- Payment callback idempotency
- Duplicate payment protection
- Server-side price and stock validation
- Transactional inventory updates
- Shipping and order-status synchronization
- Idempotent invoice generation
- Centralized exception handling
- OpenAPI/Swagger documentation

---

## Technology Stack

### Backend

| Technology | Version / Usage |
|---|---|
| Java | 17 |
| Spring Boot | 4.2.0 |
| Spring Web MVC | REST APIs |
| Spring Data JPA | Persistence and repositories |
| Spring Security | Authentication and authorization |
| MySQL Connector/J | MySQL database connectivity |
| JJWT | 0.12.6 |
| Lombok | Boilerplate reduction |
| SpringDoc OpenAPI | 3.2.1 |
| Maven | Build and dependency management |

### Frontend

| Technology | Version / Usage |
|---|---|
| React | 18.3.1 |
| Vite | 5.4.11 |
| React Router | 6.28.0 |
| Axios | 1.7.9 |
| JavaScript | ES modules |
| CSS | Custom responsive UI |

### Database

- MySQL
- Database name used by the application: `ecommerce_db`
- JPA/Hibernate schema update mode is currently configured as `update`

---

## Project Structure

```text
Cartwell/
├── ecommerce-backend/
│   └── ecommerce-backend/
│       ├── src/main/java/com/example/ecommerce_backend/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── entity/
│       │   ├── enums/
│       │   ├── exception/
│       │   ├── repository/
│       │   ├── security/
│       │   └── service/
│       │       └── impl/
│       ├── src/main/resources/
│       │   └── application.properties
│       └── pom.xml
│
└── ecommerce-frontend/
    └── ecommerce-frontend/
        ├── src/
        │   ├── api/
        │   ├── assets/products/
        │   ├── components/
        │   ├── context/
        │   ├── hooks/
        │   ├── layouts/
        │   ├── pages/
        │   │   └── admin/
        │   ├── routes/
        │   ├── services/
        │   ├── styles.css
        │   └── App.jsx
        ├── .env.example
        ├── package.json
        └── vite.config.js
```

---

## Backend Architecture

The backend follows a layered Spring Boot architecture:

```text
Controller
    ↓
Service Interface
    ↓
Service Implementation
    ↓
Repository
    ↓
JPA Entity
    ↓
MySQL
```

DTOs are used for API requests/responses, while services contain the business rules and transaction boundaries.

---

## Core Modules

| Module | Main responsibility |
|---|---|
| Authentication | Registration, login, JWT generation |
| Products | Product catalog and active products |
| Categories | Product categorization |
| Variants | SKU, size, color, price |
| Inventory | Available/reserved stock and stock updates |
| Cart | Add, update, remove, clear cart items |
| Wishlist | Save/remove product variants |
| Addresses | Customer delivery addresses |
| Orders | Order creation, retrieval, cancellation, status flow |
| Payments | Payment initiation and callback simulation |
| Coupons | Coupon validation and discount calculation |
| Reviews | Product reviews and ratings |
| Shipping | Shipment creation, status, and tracking |
| Order Tracking | Status history and tracking timeline |
| Invoice | Invoice generation and retrieval |
| Admin | Catalog, inventory, order, shipping, and coupon management |

---

## Database / Entity Relationships

The main domain relationships are represented by the following high-level model:

```mermaid
erDiagram
    USER ||--|| CART : owns
    USER ||--o{ ADDRESS : has
    USER ||--o{ ORDER : places
    USER ||--o{ REVIEW : writes
    USER ||--o{ WISHLIST : saves

    CATEGORY ||--o{ PRODUCT : contains
    PRODUCT ||--o{ PRODUCT_VARIANT : has
    PRODUCT_VARIANT ||--|| INVENTORY : tracks
    PRODUCT_VARIANT ||--o{ CART_ITEM : added_to
    PRODUCT_VARIANT ||--o{ ORDER_ITEM : ordered_as
    PRODUCT_VARIANT ||--o{ REVIEW : reviewed
    PRODUCT_VARIANT ||--o{ WISHLIST : saved

    CART ||--o{ CART_ITEM : contains
    ORDER ||--o{ ORDER_ITEM : contains
    ORDER ||--o{ ORDER_STATUS_HISTORY : records
    ORDER ||--o| PAYMENT : has
    ORDER ||--o| SHIPPING : has
    ORDER ||--o| INVOICE : generates
    ORDER }o--o| COUPON : uses
```

---

## Authentication & Authorization

The application uses **Spring Security + JWT**.

### Roles

- `CUSTOMER` — shopping, cart, wishlist, checkout, payments, orders, reviews, addresses, and customer shipping/order tracking
- `ADMIN` — catalog, variants, inventory, coupons, orders, and shipping administration

Passwords are stored using **BCrypt**.

JWT tokens are returned by the authentication endpoints and are sent to protected APIs using:

```text
Authorization: Bearer <JWT_TOKEN>
```

Public APIs include authentication endpoints and public product/category/variant GET operations. Protected operations require authentication, while administrative write operations require the `ADMIN` role.

---

## Order Processing Flow

The main customer order flow is:

```text
Login / Register
      ↓
Browse Products
      ↓
Select Variant
      ↓
Add to Cart
      ↓
Add / Select Address
      ↓
Apply Coupon (optional)
      ↓
Place Order
      ↓
Inventory Locked + Stock Validated
      ↓
Payment Initiated
      ↓
Sandbox Payment Callback
      ↓
Payment SUCCESS / FAILED
      ↓
Order CONFIRMED (on success)
      ↓
PROCESSING
      ↓
SHIPPED
      ↓
OUT_FOR_DELIVERY
      ↓
DELIVERED
```

Failed payments release the reserved inventory according to the backend payment failure flow.

---

## Concurrency & Overselling Protection

Order placement is transactional and locks inventory rows before stock validation and deduction.

The inventory repository uses a pessimistic write lock:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

The order service also sorts cart items by product-variant ID before acquiring inventory locks. This provides a consistent lock acquisition order when multiple orders contain overlapping variants.

This design protects the classic overselling scenario where two customers attempt to purchase the last available unit at the same time.

Inventory also uses JPA `@Version` for optimistic version tracking.

---

## Payment Sandbox

The payment system is implemented as a backend simulation rather than a live third-party payment gateway.

Supported payment methods:

- Card
- UPI
- Net banking
- Wallet
- Cash on delivery

The frontend allows the user to simulate:

- Successful payment
- Failed payment

The backend creates a transaction ID, stores the payment state, and processes the callback.

### Payment idempotency

Payment callbacks are protected against duplicate processing. Once a payment reaches `SUCCESS` or `FAILED`, repeating the same callback returns the existing final state rather than applying the payment logic again.

Payment and order rows are also locked during critical payment operations to serialize concurrent requests for the same order/payment.

---

## Shipping & Order Tracking

Shipping is synchronized with the order lifecycle.

Supported shipping statuses:

- `PENDING`
- `SHIPPED`
- `OUT_FOR_DELIVERY`
- `DELIVERED`
- `CANCELLED`

The application records order status history and exposes a customer tracking timeline.

Administrators can update shipping status and tracking information from the admin console.

---

## Product Images

Product images are currently stored as **frontend assets**, not as image URLs in the backend database.

The React frontend maps product IDs to local image files under:

```text
src/assets/products/
```

Current catalog images include:

- iPhone 15
- Samsung Galaxy S25
- Apple AirPods Pro 2
- Sony WH-1000XM5
- Dell Inspiron 15
- Samsung 55-inch 4K Smart TV
- Nike Men's T-Shirt
- Levi's Men's Jeans
- Adidas Women's Hoodie
- Puma Women's Running Shoes

This keeps product image rendering independent from backend image storage for the current project version.

---

## API Documentation

The backend exposes OpenAPI/Swagger documentation.

After starting the backend, open:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON is available at:

```text
http://localhost:8080/v3/api-docs
```

### Main API groups

| Base path | Purpose |
|---|---|
| `/api/auth` | Register/login |
| `/api/products` | Products |
| `/api/categories` | Categories |
| `/api/variants` | Product variants |
| `/api/inventory` | Inventory |
| `/api/cart` | Shopping cart |
| `/api/wishlist` | Wishlist |
| `/api/addresses` | Delivery addresses |
| `/api/orders` | Customer orders, tracking, history |
| `/api/admin/orders` | Admin order management |
| `/api/payments` | Payment initiation/callbacks |
| `/api/shipping` | Shipping and tracking |
| `/api/invoices` | Invoice generation/retrieval |
| `/api/coupons` | Coupon management/application |
| `/api/reviews` | Product reviews |

Swagger should be used as the authoritative source for the complete request/response schemas.

---

## Frontend Routes

### Storefront

| Route | Purpose |
|---|---|
| `/` | Home |
| `/products` | Product catalog |
| `/products/:id` | Product details |
| `/login` | Login |
| `/register` | Registration |
| `/cart` | Shopping cart |
| `/wishlist` | Wishlist |
| `/addresses` | Saved addresses |
| `/checkout` | Checkout |
| `/checkout/payment/:orderId` | Payment simulation |
| `/orders` | Customer orders |
| `/orders/:id` | Order details/tracking |

### Admin

| Route | Purpose |
|---|---|
| `/admin` | Admin dashboard |
| `/admin/orders` | Order management |
| `/admin/shipping` | Shipping management |
| `/admin/products` | Product management |
| `/admin/variants` | Variant management |
| `/admin/inventory` | Inventory management |
| `/admin/categories` | Category management |
| `/admin/coupons` | Coupon management |

Admin routes are protected with the `ADMIN` role.

---

## Local Setup

### Prerequisites

Install:

- Java 17
- Maven 3.9.x or use the included Maven wrapper
- MySQL 8.x (or a compatible MySQL installation)
- Node.js and npm
- Git

---

## 1. Database Setup

Create the database in MySQL:

```sql
CREATE DATABASE ecommerce_db;
```

Configure the backend database connection in:

```text
src/main/resources/application.properties
```

Example configuration:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce_db
spring.datasource.username=root
spring.datasource.password=YOUR_DB_PASSWORD

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

server.port=8080

jwt.secret=YOUR_SECURE_JWT_SECRET
jwt.expiration=86400000
```

> **Security:** never commit a real database password or JWT secret to a public Git repository. Use environment variables or a local-only configuration for secrets before pushing the project.

---

## 2. Start the Backend

Open PowerShell in the backend project directory:

```powershell
cd ecommerce-backend\ecommerce-backend
```

Run:

```powershell
mvn spring-boot:run
```

Or on Windows with the Maven wrapper:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

Swagger:

```text
http://localhost:8080/swagger-ui/index.html
```

---

## 3. Configure the Frontend

Open PowerShell in the frontend project directory:

```powershell
cd ecommerce-frontend\ecommerce-frontend
```

Create `.env` from `.env.example`:

```env
VITE_API_BASE_URL=http://localhost:8080
VITE_USE_DEV_PROXY=true
```

The Vite development server proxies `/api` requests to the Spring Boot backend.

Install dependencies:

```powershell
npm install
```

Start the frontend:

```powershell
npm run dev
```

The default Vite port is `5173`. If that port is already in use, Vite may select another available port.

---

## 4. Basic End-to-End Test Flow

A new installation can be verified with the following flow:

1. Register or log in as a customer.
2. Open the Shop page.
3. Filter Electronics and Clothing.
4. Open a product and select a variant.
5. Check inventory availability.
6. Add the product to the cart.
7. Add a delivery address.
8. Apply a coupon if desired.
9. Place an order.
10. Initiate payment.
11. Simulate payment success.
12. Confirm the order becomes `CONFIRMED`.
13. Open the order details page.
14. Create/request shipping for the confirmed or processing order.
15. Log in as an administrator.
16. Progress shipping/order status through `PROCESSING`, `SHIPPED`, `OUT_FOR_DELIVERY`, and `DELIVERED`.
17. Verify the customer tracking timeline and invoice.

A failed payment should also be tested to verify that the payment reaches `FAILED` and reserved stock is released.

---

## Inventory Test Scenario

A key concurrency scenario for this project is:

> Two customers attempt to purchase the last available unit of the same product variant at approximately the same time.

Expected behavior:

- Only one transaction can acquire the inventory row lock at a time.
- The first successful transaction deducts the available stock.
- The second transaction re-checks stock after acquiring the lock.
- If no stock remains, the second order fails with an insufficient-stock error.
- Inventory must never become negative.

---

## Payment Test Scenario

For a pending order:

1. Initiate a payment.
2. Choose a supported payment method.
3. Simulate `SUCCESS`.
4. Verify the payment status becomes `SUCCESS`.
5. Verify the order becomes `CONFIRMED`.
6. Repeat the same callback and verify that the final payment state is not processed twice.

Repeat with `FAILED` to verify the failure path and inventory release.

---

## Error Handling

The backend includes a centralized exception handler and domain-specific exceptions including:

- `InsufficientStockException`
- `InvalidOrderException`
- `PaymentException`
- `DuplicatePaymentException`
- `ResourceNotFoundException`
- `UnauthorizedException`

The frontend displays API errors through reusable error/async state components and toast notifications.

---

## Frontend State & UI

The React application uses context and reusable components for common application state and UI behavior.

### Contexts

- `AuthContext` — authentication state and JWT session
- `CartContext` — shopping cart state
- `WishlistContext` — wishlist state
- `ToastContext` — user notifications

### Reusable UI components

- Buttons
- Form fields
- Quantity stepper
- Modal/confirmation dialog
- Loading/error/empty states
- Status badges
- Product tiles/cards
- Rating stars

---

## Important Configuration Notes

### Backend

The current backend project uses:

```text
Port: 8080
Database: ecommerce_db
JPA ddl-auto: update
JWT expiration: 86400000 ms (24 hours)
```

### Frontend

The frontend uses:

```text
VITE_API_BASE_URL=http://localhost:8080
VITE_USE_DEV_PROXY=true
```

Product images are bundled with the frontend under `src/assets/products`.

---

## Git / Repository Hygiene

Before the first public Git push, verify that the repository does **not** contain:

- Real database passwords
- JWT secrets
- `.env` files containing secrets
- `node_modules`
- `dist`
- Maven `target`
- IDE-specific files

The frontend `.gitignore` already excludes `.env`, `node_modules`, and `dist`. The backend `.gitignore` excludes Maven build output and IDE files.

The backend `application.properties` should still be reviewed before the first push because it currently contains local database/JWT configuration.

---

## Future Enhancements

Potential improvements for a future version include:

- Store product image URLs in the backend/database instead of frontend-only mappings
- Connect a real payment provider
- Add refresh-token authentication
- Add automated integration/concurrency tests for overselling
- Add database migrations with Flyway or Liquibase
- Add Docker / Docker Compose support
- Add cloud deployment
- Add automated CI/CD
- Add pagination and advanced product search/filtering
- Add persistent product image management from the admin console

---

## License

This project is intended as a learning/portfolio e-commerce application. Add a specific open-source license if you plan to distribute the code under one.

---

## Author

**Vaishnavi Desai**

BE Computer Science & Engineering — 2026

Built as a full-stack e-commerce project using Spring Boot and React.
