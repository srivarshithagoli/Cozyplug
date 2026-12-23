# CozyPlug

CozyPlug is a full-stack winter donation coordination platform that connects drop-off collection points, sorted donation inventory, and shelter requests. It includes a Spring Boot + Amazon DynamoDB backend with a deterministic **Smart Allocation** matching engine and a React + TypeScript coordinator dashboard.

---

## Features & Integration Status

| Feature | Route | Status |
| --- | --- | --- |
| **Add Donation** | `/add-donation` | Live (`POST /api/donations` → DynamoDB) |
| **Inventory Management** | `/inventory` | Live (list, filter, sort, paginate, reserve/release via `/api/donations`) |
| **Collection Points** | `/collection-points` | Live read-only UI (`GET /api/collection-points`; backend supports full CRUD) |
| **Shelter Requests** | `/shelter-requests` | Live (list, urgency sorting, status transitions via `PATCH /api/shelter-requests/{id}/status`; backend supports full CRUD) |
| **Smart Allocation (Match & Assign)** | `/smart-allocation` | Live (weighted compatibility scoring, drag-and-drop & click assignment, confirmation, removal with compensating rollback via `/api/allocations`) |
| **Dashboard Overview** | `/` | UI implemented with static/mock data (`src/data/inventory.ts` + hardcoded board stats) |
| **Deliveries** | `/deliveries` | UI implemented with static/mock data (`src/data/deliveries.ts` + simulated delay; no backend API yet) |

> **Current limitations:** Authentication/authorization, real geospatial distance calculation, Deliveries backend persistence, and deployment/IaC configuration (Dockerfile/Compose, Terraform/CDK, CI) are not yet implemented. Live API base URLs in the frontend are currently hardcoded to `http://localhost:8080`.

---

## Tech Stack

**Backend**
- Java 21
- Spring Boot 4.2.1 (`spring-boot-starter-webmvc`, `spring-boot-starter-validation`)
- AWS SDK for Java v2 (`2.61.0` BOM) — **Amazon DynamoDB** (`DynamoDbClient`)
- Maven (`mvnw` / `mvnw.cmd`), Lombok (optional annotation processor)
- Testing: JUnit 5, Mockito, AssertJ, Spring MockMvc (`@WebMvcTest`, `@SpringBootTest`)

**Frontend**
- React 19.3, TypeScript 6.0, Vite 8.4
- React Router DOM 7.18
- Framer Motion 15, Lucide React, CSS Modules + CSS design tokens
- ESLint 10 + `typescript-eslint`

---

## Architecture

### Backend (`backend/src/main/java/com/cozyplug/backend`)

Layered Spring Boot MVC architecture (**46 main Java files**):

- `config/` — `ApplicationProperties` (validated `@ConfigurationProperties`), `DynamoDbConfig` (profile-isolated client: DynamoDB Local in `dev`, `DefaultCredentialsProvider` in `prod`), `DynamoDbTableConfig` (auto-creates tables on startup in `dev`), `WebCorsConfig`, `AppConfig`
- `controller/` — 5 `@RestController` classes exposing **24 REST endpoints**
- `service/` — Business logic (`DonationService`, `CollectionPointService`, `ShelterRequestService`, `AllocationService`, `HealthService`) and `AllocationMatcher`
- `repository/` — Low-level `DynamoDbClient` repositories with manual `AttributeValue` mapping and paginated `scan` support
- `dto/` — Java `record` payloads, `ApiResponse<T>`, `ApiErrorResponse`, and `FieldValidationError`
- `entity/` — Domain models (`Donation`, `CollectionPoint`, `ShelterRequest`, `Allocation`) and lifecycle enums
- `exception/` — `ApiException` hierarchy (`400`, `404`, `409`) and centralized `GlobalExceptionHandler` (`@RestControllerAdvice`)

### Frontend (`frontend/src`)

- **7 routed pages** (`DashboardPage`, `AddDonationPage`, `CollectionPointsPage`, `InventoryPage`, `ShelterRequestsPage`, `SmartAllocationPage`, `DeliveriesPage`) plus an unrouted `SectionPage` placeholder
- **14 reusable components** (`ActionButton`, `AllocationCard`, `AvatarGroup`, `Badge`, `CommandModal` with `Ctrl/⌘+K`, `DataTable`, `FilterSelect`, `SearchField`, `SidebarNav`, `SlideOverDrawer`, `StatCard`, `StatePanel`, `StatusBadge`, `ToastContainer`)
- Custom hooks (`useAsyncData`, `useDialogFocus`, `useMediaQuery`, `useToast`) and `ToastProvider`
- API service modules under `src/services/` (`allocationService`, `collectionService`, `inventoryService`, `shelterService`, and mock `deliveryService`)

---

## Database (Amazon DynamoDB)

Uses **4 tables** prefixed by `DYNAMODB_TABLE_PREFIX` (default: `cozyplug-dev` in `dev`, `cozyplug-prod` in `prod`). Every table uses `PAY_PER_REQUEST` billing and a single string partition key `id` (`S`, `HASH`), with no sort keys or secondary indexes.

| Table Suffix | Key Attributes | Operations |
| --- | --- | --- |
| `-donations` | `id`, `donorId`, `title`, `description`, `category`, `quantity`, `location`, `status`, `createdAt`, `updatedAt` | `putItem`, `getItem`, paginated `scan`, `deleteItem` (`ALL_OLD`) |
| `-collection-points` | `id`, `name`, `neighborhood`, `address`, `status`, `hours`, `capacityPercent`, `acceptedItems` (`L`), `lead`, `volunteers`, `lastIntake` | `putItem`, `getItem`, paginated `scan`, `deleteItem` (`ALL_OLD`) |
| `-shelter-requests` | `id`, `reference`, `shelter`, `contactName`, `contactRole`, `need`, `category`, `quantity`, `status`, `distanceKm`, `requestedAt`, `neededBy`, `notes` | `putItem`, `getItem`, paginated `scan`, `deleteItem` (`ALL_OLD`) |
| `-allocations` | `id`, `donationId`, `shelterRequestId`, `quantity`, `matchScore`, `status`, denormalized snapshot fields, `createdAt`, `updatedAt` | `putItem`, `getItem`, paginated `scan`, `deleteItem` (`ALL_OLD`) |

In `dev`, `DynamoDbTableConfig` automatically creates missing tables on startup. Cross-table consistency in `AllocationService` is coordinated with an in-JVM `synchronized` lock and explicit compensating rollbacks on write failures (rather than DynamoDB `TransactWriteItems`).

---

## Smart Allocation Engine

`AllocationMatcher` scores each eligible `(available donation, open shelter request)` pair on a normalized **0–100** scale:

| Criterion | Max Points | Details |
| --- | --- | --- |
| **Category compatibility** | 40 | Compatible `DonationCategory` → `InventoryCategory` mapping (40 pts with keyword hit in title/description, 26 pts without; `OTHERS`: 30/12; `null` + keyword: 28; unlisted + keyword: 24; incompatible: 0 / excluded) |
| **Quantity coverage** | 25 | 25 pts if `available >= needed`, else `round(25 × available / needed)` |
| **Urgency** | 20 | `CRITICAL` = 20, `HIGH` = 15, `OPEN` = 10, `IN_TRANSIT` = 4, `FULFILLED` = 0 |
| **Distance** | 15 | `≤ 2 km` = 15, `≤ 5 km` = 11, `≤ 10 km` = 7, `> 10 km` = 3 (omitted from denominator if `distanceKm` is absent) |

**Ranking tie-break order:** `score` (desc) → urgency (`CRITICAL` first) → `distanceKm` (asc, nulls last) → `suggestedQuantity` (desc).

**Allocation lifecycle:**
1. **Assign (`POST /api/allocations`):** Prevents duplicate `(donationId, shelterRequestId)` pairs, decrements donation quantity, and marks the donation `RESERVED` if exhausted.
2. **Confirm (`PATCH /api/allocations/{id}/confirm`):** Marks allocation `CONFIRMED`, marks a depleted donation `DONATED`, and moves the shelter request to `IN_TRANSIT` (partial) or `FULFILLED` (fully confirmed).
3. **Remove (`DELETE /api/allocations/{id}`):** Allowed only while `ASSIGNED`; deletes the allocation and restores quantity (`RESERVED` → `AVAILABLE` when stock > 0).

---

## REST API Reference (24 Endpoints)

Responses use the standard `ApiResponse<T>` envelope (`success`, `message`, `data`, `timestamp`) except `204 No Content` deletes. Errors return `ApiErrorResponse` via `GlobalExceptionHandler`.

### Health
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/health` | Service health status, version, environment, and UTC timestamp |

### Donations (`/api/donations`)
| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/donations` | Create a donation (`201`, defaults status to `AVAILABLE`) |
| `GET` | `/api/donations` | List all donations |
| `GET` | `/api/donations/{id}` | Get donation by ID |
| `PUT` | `/api/donations/{id}` | Update donation (preserves `createdAt`) |
| `DELETE` | `/api/donations/{id}` | Delete donation (`204`) |

### Collection Points (`/api/collection-points`)
| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/collection-points` | Create a collection point (`201`, validated DTO) |
| `GET` | `/api/collection-points` | List all collection points |
| `GET` | `/api/collection-points/{id}` | Get collection point by ID |
| `PUT` | `/api/collection-points/{id}` | Update a collection point (validated DTO) |
| `DELETE` | `/api/collection-points/{id}` | Delete a collection point (`204`) |

### Shelter Requests (`/api/shelter-requests`)
| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/shelter-requests` | Create a shelter request (`201`, validated DTO) |
| `GET` | `/api/shelter-requests` | List all shelter requests |
| `GET` | `/api/shelter-requests/{id}` | Get shelter request by ID |
| `PUT` | `/api/shelter-requests/{id}` | Update a shelter request (validated DTO) |
| `PATCH` | `/api/shelter-requests/{id}/status` | Update only the request status |
| `DELETE` | `/api/shelter-requests/{id}` | Delete a shelter request (`204`) |

### Allocations (`/api/allocations`)
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/allocations/workspace` | Combined payload (available donations, open requests, active allocations, ranked matches) |
| `GET` | `/api/allocations/matches` | Ranked candidate matches only |
| `GET` | `/api/allocations` | List all allocation records |
| `GET` | `/api/allocations/{id}` | Get allocation by ID |
| `POST` | `/api/allocations` | Assign a donation to a shelter request (`201`, `409` on conflict) |
| `PATCH` | `/api/allocations/{id}/confirm` | Confirm an allocation and update related statuses |
| `DELETE` | `/api/allocations/{id}` | Remove an unconfirmed allocation and restore donation stock (`204`, `409` if confirmed) |

---

## Getting Started (Local Development)

### Prerequisites
- **Java 21** (required — older runtimes fail with `UnsupportedClassVersionError`)
- **Node.js & npm**
- **DynamoDB Local** running at `http://localhost:8000`

### 1. Start DynamoDB Local
Run DynamoDB Local on port `8000` (for example, using the official Docker image):

```bash
docker run -d --name cozyplug-dynamodb -p 8000:8000 amazon/dynamodb-local
```

### 2. Run the Backend
The default Spring profile is `dev`, which connects to `http://localhost:8000` using dummy local credentials and automatically creates the 4 `cozyplug-dev-*` tables.

```bash
cd backend
./mvnw spring-boot:run
```
*(On Windows, use `mvnw.cmd spring-boot:run`.)*

The API listens on `http://localhost:8080`. Verify with:

```bash
curl http://localhost:8080/api/health
```

### 3. Run the Frontend

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

### Environment Variables (Backend)

| Variable | Default (`dev`) | Default (`prod`) | Purpose |
| --- | --- | --- | --- |
| `SPRING_PROFILES_DEFAULT` | `dev` | — | Active profile when none is specified |
| `SERVER_PORT` | `8080` | `8080` | HTTP server port |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | *(empty — fail-closed)* | Allowed CORS origins for `/api/**` |
| `AWS_REGION` | `ap-south-1` | `ap-south-1` | AWS region for `DynamoDbClient` |
| `DYNAMODB_TABLE_PREFIX` | `cozyplug-dev` | `cozyplug-prod` | Prefix for all 4 DynamoDB table names |
| `DYNAMODB_ENDPOINT` | `http://localhost:8000` | *(disallowed in `prod`)* | Local DynamoDB endpoint override |

---

## Testing

The backend includes **18 test classes (113 `@Test` methods)** under `backend/src/test/java/com/cozyplug/backend`:
- Config & context tests (`BackendApplicationTests`, `DynamoDbConfigTest`, `DynamoDbTableConfigTest`) — 15 tests
- Controller `@WebMvcTest` / MockMvc tests — 26 tests
- `GlobalExceptionHandlerTest` — 11 tests
- Repository unit tests (mocked `DynamoDbClient`) — 21 tests
- Service & `AllocationMatcher` unit tests — 40 tests

Run the backend test suite (with Java 21 active):

```bash
cd backend
./mvnw test
```

Frontend lint and production build:

```bash
cd frontend
npm run lint
npm run build
```

*(There are currently no automated frontend test files configured.)*

---

## Project Structure

```text
Cozyplug/
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── src/
│       ├── main/java/com/cozyplug/backend/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── entity/
│       │   ├── exception/
│       │   ├── repository/
│       │   └── service/
│       ├── main/resources/
│       │   ├── application.yml
│       │   ├── application-dev.yml
│       │   └── application-prod.yml
│       └── test/java/com/cozyplug/backend/
└── frontend/
    ├── package.json
    ├── vite.config.ts
    └── src/
        ├── components/    # 14 reusable UI components
        ├── config/        # Navigation definitions
        ├── context/       # Toast context
        ├── data/          # Static/mock datasets (Dashboard & Deliveries)
        ├── hooks/         # Shared React hooks
        ├── layouts/       # DashboardLayout
        ├── pages/         # 7 routed pages + unused SectionPage
        ├── providers/     # ToastProvider
        ├── services/      # REST API clients + mock deliveryService
        ├── styles/        # Design tokens
        ├── types/         # TypeScript interfaces & unions
        └── utils/         # Formatting, errors, imagery helpers
```
