# Independent Makers Marketplace — Spring Boot Lab 02

RESTful backend API for managing independent maker storefronts (`SellerProfile`) and handmade product listings (`Product`) built with Java 17, Spring Boot 4.1.4, Spring Data JPA, and PostgreSQL.

> **Lab 02 Scope:** Implements seller profiles, product listings, seller-product ownership (`ManyToOne`), exact case-insensitive tag searches, full `PUT` replacement, tri-state `PATCH` partial updates, PostgreSQL persistence, and automated tests. Out-of-scope features (JWT authentication, carts, checkout, inventory, orders, payments, shipping, pagination) are intentionally excluded.

---

## Technology Stack

- **Language:** Java 17
- **Framework:** Spring Boot 4.1.4 (Spring Web MVC, Spring Data JPA, Jakarta Bean Validation)
- **Database:** PostgreSQL 16 (Hibernate ORM 7.4)
- **Build Tool:** Apache Maven + Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test (`@WebMvcTest`, `@SpringBootTest`), Testcontainers (`testcontainers-postgresql`)

---

## Architecture

The codebase strictly follows a layered architecture:

```text
Controller (REST / DTOs) -> Service (Business Logic & Transactions) -> Repository (JPA / JPQL) -> PostgreSQL
```

- Controllers accept only request DTOs, return only response DTOs, and never inject repositories or expose JPA entities.
- All dependencies are injected via constructor injection.
- Read service methods run under `@Transactional(readOnly = true)`; write methods (`create`, `replace`, `patch`) run under `@Transactional`.

### Package Structure

```text
src/main/java/edu/sst/independentmakersmarketplace
├── IndependentMakersMarketplaceApplication.java
├── controller/
│   ├── ProductController.java
│   └── SellerProfileController.java
├── dto/
│   ├── ProductCreateRequest.java
│   ├── ProductPatchRequest.java
│   ├── ProductReplaceRequest.java
│   ├── ProductResponse.java
│   ├── SellerProfileCreateRequest.java
│   ├── SellerProfilePatchRequest.java
│   ├── SellerProfileReplaceRequest.java
│   └── SellerProfileResponse.java
├── entity/
│   ├── Product.java
│   └── SellerProfile.java
├── exception/
│   ├── ApiErrorResponse.java
│   ├── BadRequestException.java
│   ├── DuplicateEmailException.java
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
├── repository/
│   ├── ProductRepository.java
│   └── SellerProfileRepository.java
└── service/
    ├── ProductService.java
    ├── SellerProfileService.java
    └── ServiceInputHelper.java
```

---

## Database Setup & Configuration

All database credentials are injected via environment variables with no hardcoded passwords in version control. See [`.env.example`](.env.example).

### Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP port the Spring Boot server listens on |
| `DB_URL` | `jdbc:postgresql://localhost:5432/independent_makers_marketplace` | PostgreSQL JDBC connection URL |
| `DB_USERNAME` | `postgres` | PostgreSQL database user |
| `DB_PASSWORD` | *(empty)* | PostgreSQL database password (required in practice) |
| `JPA_DDL_AUTO` | `update` | Hibernate schema management mode (`update` preserves data across restarts) |

### Option A: Local PostgreSQL Installation

1. Install PostgreSQL 16+ from [postgresql.org](https://www.postgresql.org/download/) and ensure the PostgreSQL service is running.
2. Create the database:
   ```sql
   CREATE DATABASE independent_makers_marketplace;
   ```
3. Set environment variables in PowerShell before running:
   ```powershell
   $env:DB_URL="jdbc:postgresql://localhost:5432/independent_makers_marketplace"
   $env:DB_USERNAME="postgres"
   $env:DB_PASSWORD="your_postgres_password"
   ```

### Option B: PostgreSQL via Docker

```powershell
docker run -d --name imm-postgres `
  -e POSTGRES_DB=independent_makers_marketplace `
  -e POSTGRES_USER=postgres `
  -e POSTGRES_PASSWORD=localdevpassword `
  -p 5432:5432 `
  postgres:16-alpine
```

Then set `$env:DB_PASSWORD="localdevpassword"`.

---

## Running the Application

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Or build and run the executable JAR:

```powershell
.\mvnw.cmd clean package "-DskipTests"
java -jar target\independent-makers-marketplace-0.0.1-SNAPSHOT.jar
```

Hibernate uses `spring.jpa.hibernate.ddl-auto=update` by default, so created seller profiles and product listings persist in PostgreSQL across application restarts.

---

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Path | Controller Method | Description | Success Status |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | Create a new seller profile | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | List all seller profiles | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | Retrieve a seller profile by ID | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace complete editable seller state | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partially update supplied seller fields | `200 OK` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | Case-insensitive exact tag search | `200 OK` |

### Product Listings (`/api/listings`)

| Method | Path | Controller Method | Description | Success Status |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | Create a product under an existing `ownerId` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | List all product listings | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | Retrieve a product listing by ID | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | Replace complete editable product state | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | Partially update supplied product fields | `200 OK` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | Case-insensitive exact tag search | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | List all products owned by a seller | `200 OK` |

---

## DTO Design & PUT vs PATCH Semantics

### DTO Structure

- **SellerProfileCreateRequest / SellerProfileReplaceRequest:** `shopName` (required), `email` (required, valid email), `shopDescription` (optional), `makerCategories` (optional set of non-blank tags).
- **SellerProfileResponse:** `id`, `shopName`, `email`, `shopDescription`, `makerCategories`.
- **ProductCreateRequest / ProductReplaceRequest:** `productName` (required), `description` (optional), `categoryTags` (optional set of non-blank tags), `ownerId` (required positive `Long`).
- **ProductResponse:** `id`, `productName`, `description`, `categoryTags`, `ownerId`.

### PUT Replacement

`PUT` replaces the complete editable state of the resource while preserving its `id`:
- Required fields (`shopName`, `email` for sellers; `productName`, `ownerId` for products) are validated.
- Omitted optional fields (`shopDescription`, `description`) are set to `null`; omitted or empty collections clear the stored tags/categories.

### PATCH Partial Update & Explicit `null` Handling

`SellerProfilePatchRequest` and `ProductPatchRequest` record setter-presence booleans (`*Provided`) alongside field values during JSON deserialization:

- **Omitted JSON property** (`*Provided == false`): Existing database value is preserved unchanged.
- **Explicit `null` on required or collection fields** (`shopName`, `email`, `makerCategories`, `productName`, `categoryTags`, `ownerId`): Rejected with `400 Bad Request`.
- **Explicit `null` on optional text fields** (`shopDescription`, `description`): Clears the optional field to `null`.
- **Empty array `[]` on collection fields** (`makerCategories`, `categoryTags`): Clears all tags/categories for that resource.
- **Valid supplied value**: Validates, normalizes, and updates only the supplied field.

---

## Sample Workflow (JSON)

### 1. Create Seller Profile (`POST /api/profiles`)

Request:
```json
{
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "shopDescription": "Makes ceramic kitchenware",
  "makerCategories": ["ceramics"]
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "shopDescription": "Makes ceramic kitchenware",
  "makerCategories": ["ceramics"]
}
```

### 2. Create Product Listing (`POST /api/listings`)

Request (using the seller `id` returned above):
```json
{
  "productName": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "categoryTags": ["drinkware"],
  "ownerId": 1
}
```

Response (`201 Created`):
```json
{
  "id": 1,
  "productName": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "categoryTags": ["drinkware"],
  "ownerId": 1
}
```

### 3. Tag Search & Owner Lookup

- `GET /api/profiles/search?tag=ceramics` (also matches `"CERAMICS"`, does not match `"ceramicware"`)
- `GET /api/listings/search?tag=drinkware`
- `GET /api/listings/by-owner/1`

---

## Error & Status Code Reference

Errors return a consistent `ApiErrorResponse` JSON body without stack traces or SQL details:

| Status | Meaning | Triggered When |
| --- | --- | --- |
| `200 OK` | Success | Reads (`GET`), full updates (`PUT`), partial updates (`PATCH`), and empty lists/searches (`[]`) |
| `201 Created` | Created | Successful `POST /api/profiles` or `POST /api/listings` |
| `400 Bad Request` | Invalid input | Bean validation errors, invalid email, malformed JSON, explicit `null` on required fields in `PATCH`, invalid IDs |
| `404 Not Found` | Missing resource | Unknown seller profile ID, unknown product ID, or unknown `ownerId` in create/replace/patch/`by-owner` |
| `409 Conflict` | Email conflict | Creating or updating a seller profile with an email already used by another seller (case-insensitive) |
| `500 Internal Server Error` | Unexpected failure | Generic fallback error with sanitized message |

---

## Testing & Verification

### Running the Test Suite

Requires Docker running for Testcontainers PostgreSQL integration tests:

```powershell
.\mvnw.cmd clean test
```

### Observed Verification Results

- **Maven Test Suite (`.\mvnw.cmd clean test`):**
  - `SellerProfileServiceTest`: 10 tests passed
  - `ProductServiceTest`: 8 tests passed
  - `SellerProfileControllerTest`: 8 tests passed
  - `ProductControllerTest`: 10 tests passed
  - `MarketplacePostgreSqlIntegrationTest` (Testcontainers `postgres:16-alpine` + full Spring context restart test): 5 tests passed
  - `IndependentMakersMarketplaceApplicationTests`: 1 test passed
  - **Total:** `42` tests run, `0` failures, `0` errors, `0` skipped (`BUILD SUCCESS`).
- **Live PostgreSQL Verification:**
  - Verified packaged JAR against PostgreSQL 16.16 across `POST /api/profiles` (`201`), duplicate email (`409`), `POST /api/listings` (`201`), `GET` by ID (`200`), mixed-case tag search (`200`), `by-owner` (`200` and `404`), `PATCH` partial update (`200`), and `PATCH` explicit `null` (`400`).
  - Stopped and restarted the Spring Boot process against the same PostgreSQL database and confirmed `Clay Studio` and `Glazed tea mug` persisted with HTTP `200`.

### Postman Collection

Import [`postman_collection.json`](postman_collection.json) into Postman and configure `baseUrl` (default `http://localhost:8080`) to execute the complete request checklist.
