# Wiremit Transfers Service

A containerized money transfer REST API built with **Java 21**, **Spring Boot 3.4**, and **PostgreSQL 17**.

## Project Structure

```text
wiremit-transfers-service/
├── .github/workflows/ci.yml   # GitHub Actions CI pipeline (tests + Docker build)
├── db/
│   ├── schema.sql             # Database DDL, constraints, indexes, and seed data
│   └── queries.sql            # Reporting SQL queries (Task 1)
├── frontend/                  # Optional React 19 + TypeScript + Tailwind dashboard
├── src/
│   ├── main/java/com/wiremit/transfers/
│   │   ├── config/            # CORS configuration for local frontend integration
│   │   ├── controller/        # REST controllers (/health, /transfers, /customers)
│   │   ├── dto/               # Immutable request/response Java records
│   │   ├── exception/         # Domain exceptions and global @RestControllerAdvice
│   │   ├── repository/        # Parameterized SQL queries via Spring JdbcClient
│   │   └── service/           # FeeCalculator and transactional TransferService
│   └── test/java/com/wiremit/transfers/
│       ├── controller/        # MockMvc endpoint & validation tests
│       └── service/           # FeeCalculator unit tests
├── Dockerfile                 # Multi-stage Docker build (Maven + Temurin JRE)
├── docker-compose.yml         # Full stack orchestration (API + PostgreSQL)
└── .env.example               # Environment variable template
```

## Frontend Dashboard (Optional Showcase)

A lightweight **React 19 + TypeScript + Tailwind CSS** operations console is included in `frontend/` to interact with the live API.

1. Ensure the backend and PostgreSQL are running via `docker compose up -d`.
2. In a separate terminal, install dependencies and start the Vite dev server:
   ```bash
   cd frontend
   npm install
   npm run dev
   
## Where I Chose to Focus & Why

For a money transfer microservice, correctness, data integrity, and operational reliability matter far more than boilerplate complexity. I prioritized four core areas:

1. **Financial Precision & Domain Correctness (`FeeCalculator` & `BigDecimal`)**
   - **Why:** Binary floating-point math (`double`/`float`) introduces subtle rounding drift in monetary calculations. Using `java.math.BigDecimal` (`RoundingMode.HALF_UP`) paired with `NUMERIC(12, 2)` in PostgreSQL guarantees exact cents across fee calculation, minimums (`$2.00`), and totals.
2. **Defense-in-Depth Data Integrity (Database + Application Validation)**
   - **Why:** Application validation alone can be bypassed by direct SQL scripts or concurrent requests. Enforcing invariants at both layers—Bean Validation / service checks in Java plus PostgreSQL `CHECK` constraints (`amount` limits, `fee >= 2.00`, `total = amount + fee`, valid status enums) and foreign keys—ensures the ledger cannot enter an invalid state.
3. **Concurrency-Safe State Transitions (`PATCH /transfers/{id}/cancel`)**
   - **Why:** Payment state machines are prone to race conditions if a transfer is processed while a cancellation request arrives. Instead of a read-then-write check in memory, cancellation executes an atomic conditional update (`UPDATE transfers SET status = 'CANCELLED' WHERE id = :id AND status = 'PENDING'`) so only genuinely pending transfers transition.
4. **Transparent SQL & Reproducible Delivery (`JdbcClient`, Docker Compose, CI)**
   - **Why:** Spring's `JdbcClient` with explicit parameterized SQL keeps queries readable, auditable, and easy to tune without hidden ORM overhead. Pairing a multi-stage Docker build, health-checked PostgreSQL initialization, automated JUnit/MockMvc tests, and GitHub Actions CI ensures any reviewer can clone and verify the system in one command.
