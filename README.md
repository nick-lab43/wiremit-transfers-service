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
