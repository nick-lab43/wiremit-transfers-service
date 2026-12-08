# Wiremit Transfers Service

A containerized money transfer REST API built with **Java 21**, **Spring Boot 3.4**, and **PostgreSQL 17**.

## Project Structure

```text
wiremit-transfers-service/
├── .github/workflows/ci.yml   # GitHub Actions CI pipeline (tests + Docker build)
├── db/
│   ├── schema.sql             # Database DDL, constraints, indexes, and seed data
│   └── queries.sql            # Reporting SQL queries (Task 1)
├── src/
│   ├── main/java/com/wiremit/transfers/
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