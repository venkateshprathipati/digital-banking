# 🏦 Digital Banking & Payments Platform

> A production-oriented digital banking backend built with **Java 21, Spring Boot 3.5, PostgreSQL, Apache Kafka and Redis**. The project focuses on transactional correctness, secure APIs, idempotent operations, reliable event delivery and practical distributed-systems patterns.

This is an evolving backend engineering project. The current implementation is a **domain-organized modular monolith**: business capabilities are separated into modules within one Spring Boot application. It uses asynchronous messaging and reliability patterns without claiming that the modules have already been extracted into independently deployable microservices.

**Repository:** [venkateshprathipati/digital-banking](https://github.com/venkateshprathipati/digital-banking)  
**Primary development branch:** `dev`  
**README reviewed:** 3 December 2026

---

## Project progress

The implementation has progressed beyond the initial account and transfer workflows into payment reliability, scheduled processing, outbox publishing and Kafka event-consumer idempotency.

| Capability | Current implementation evidence | Status / qualification |
|---|---|---|
| Account management | Account API, service, repository, entity and account-state types | Implemented in code |
| Identity and access | Registration/login, Spring Security, JWT, user/role model | Implemented in code; public registration is restricted to the customer role |
| Payments and transfers | Transfer API/service, validation, payment persistence and transaction records | Implemented in code |
| Payment history | Payment-history API and service | Implemented in code |
| Fraud checks | Fraud engine with blocked-account and large-amount rules | Implemented in code |
| Audit trail | Audit API, service, repository and payment-completion listener | Implemented in code |
| Payment request idempotency | Idempotency persistence, request fingerprinting and transfer service integration | Implemented in code |
| Scheduled payments | API, scheduler, claim, execution and failure-processing components | Implemented in code; verify scheduler behavior against a running database |
| Transactional outbox | Outbox entity/repository, claim and completion services, publisher, status and reliability fields | Implemented in code; verify retries and multi-instance behavior |
| Kafka publishing | Payment event producer and Kafka configuration | Implemented in code; verify broker delivery locally |
| Kafka consumption | Payment-completed consumer, event processor and handler implementation | Implemented in code; end-to-end delivery still requires a running broker |
| Consumer idempotency | Processed Kafka event repository and migration; idempotent payment-event processing components | Implemented in code; verify duplicate delivery and concurrency scenarios |
| Notification idempotency | Notification idempotency entity, repository and service | Implemented in code |
| Redis integration | Redis/cache configuration, Redis service and account cache consistency test | Configured in code; PostgreSQL remains authoritative for financial data |
| Database migrations | Flyway migrations through V14 | Present in repository |
| API documentation | Springdoc/OpenAPI configuration and endpoint documentation | Present in repository |
| Integration testing | Authentication, authorization, transfers, payment history, rollback and cache-consistency tests | Test code is present; run the suite to confirm current pass status |
| Observability | Spring Boot Actuator dependency and request/correlation support | Foundation present; dashboards, alerting and distributed tracing are future hardening |

**How to read this table:** “Implemented in code” means the relevant source/configuration/migration exists in the `dev` branch. It is not a claim that every test passes or that production-scale behavior has been verified.

---

## Architecture

### Current architecture: modular monolith with asynchronous event processing

```text
                         API Clients
                             |
                             v
                    Spring Boot REST API
                             |
       +---------------------+----------------------+
       |           |         |          |           |
       v           v         v          v           v
   Identity     Account   Payments   Fraud       Audit
   & Security   Module    Module     Rules       Module
                            |
                    +-------+--------+
                    |                |
                    v                v
              Transactions     Scheduled Payments
                    |
                    v
             PostgreSQL Database
          (financial source of truth)
                    |
           Same-transaction write
             + business event
                    |
                    v
            Transactional Outbox
                    |
             Outbox Publisher
           (claim / publish / mark)
                    |
                    v
                 Kafka
                    |
           +--------+---------+
           |                  |
           v                  v
    Payment Event       Other Event
      Consumer           Consumers
           |
           v
  Processed Event Store
    (consumer dedupe)
           |
           v
  Idempotent Event Handler
           |
           +------> Audit / Notification

       Redis: supporting cache / fast lookups
```

### Key architectural decisions

1. **PostgreSQL owns financial state.** Account balances, payment state and transaction records are persisted transactionally.
2. **Business state and outbox event are committed together.** This avoids relying on a database commit followed by an unrelated direct broker send.
3. **Outbox publication is treated as at-least-once.** A publisher can send an event and fail before marking it complete; duplicate delivery must be expected.
4. **Consumers are idempotent.** Processed-event persistence and idempotent handlers protect business processing against repeated messages.
5. **Database locking coordinates concurrent workers.** Outbox and scheduled-payment claim flows are designed to coordinate work at the database level.
6. **Redis is not the financial source of truth.** Cache entries must not replace authoritative PostgreSQL state.

> The current application is not yet a set of independently deployable microservices. The modular structure and messaging boundaries provide a foundation for selective future extraction.

---

## Implemented modules and capabilities

### 1. Identity, authentication and authorization

- User registration and login APIs.
- Spring Security integration with JWT authentication.
- User and role persistence.
- Protected endpoints and identity-aware operations.
- Public registration restricted to the customer role.

### 2. Account management

- Account creation and account retrieval.
- Deposit and withdrawal request models.
- Account status and currency types.
- Freeze/unfreeze and account-state validation flows.
- PostgreSQL persistence and Redis/cache support.

### 3. Payments and transfers

- Transfer API and request validation.
- Source/destination account validation.
- Transactional debit and credit workflow.
- Payment and transaction persistence.
- Payment history API.
- Failure handling and rollback-oriented test coverage.
- Payment request idempotency using persisted idempotency information and request fingerprinting.

### 4. Fraud detection

- Rule-based fraud engine.
- Blocked-account and large-amount rules.
- Fraud context and decision result models.
- Fraud evaluation integrated into payment processing.

### 5. Audit

- Audit event model and repository.
- Audit service and API endpoints.
- Payment-completion audit listener.
- Actor, event and resource classifications for audit records.

### 6. Scheduled payments

- Scheduled payment API and persistence model.
- Scheduled-payment scheduler.
- Claim, execution and failure-processing components.
- Status and configuration models.
- Database migrations for scheduled-payment storage.

The scheduler and multi-instance execution behavior should be verified using a running application and PostgreSQL instance, including due-time selection, claiming, retries and duplicate-execution scenarios.

### 7. Transactional outbox

- Outbox event model, repository and status model.
- Outbox claim and completion services.
- Publisher and outbox service.
- Reliability fields introduced through database migration.
- Database-coordinated event claiming to support competing publisher instances.

The intended flow is: commit the business transaction and outbox row together, claim eligible rows, publish to Kafka, and then record publication completion. Recovery behavior must account for failures between each step.

### 8. Kafka event processing and consumer idempotency

- Kafka producer for payment events.
- Payment-completed Kafka consumer.
- Kafka consumer error-handler configuration.
- Payment-completed event processor and handler abstraction.
- Handler implementation separated from the Kafka listener.
- Processed Kafka event repository and database migration.
- Notification idempotency components.

**Delivery semantics:** The outbox and Kafka consumer design should be treated as at-least-once delivery with idempotent processing. Do not assume end-to-end exactly-once business execution merely because Kafka producer idempotence or transactions are configured.

### 9. Notifications

- Notification service and sender abstraction.
- Notification event listener.
- Notification failure simulation component for exercising failure paths.
- Notification idempotency persistence and service.

### 10. Common infrastructure

- Centralized API response and error response models.
- Global exception handling and business error types.
- Correlation ID filter/context.
- Request logging filter.
- Async, cache, Redis and Kafka configuration.
- Date/time and identifier utilities.
- Validation utilities.

---

## Technology stack

| Concern | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.16 |
| API | Spring MVC / REST |
| Security | Spring Security, JWT (JJWT) |
| Persistence | Spring Data JPA, Hibernate |
| Primary database | PostgreSQL |
| Schema migration | Flyway |
| Messaging | Apache Kafka, Spring Kafka |
| Cache / supporting data access | Redis, Spring Data Redis |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Object mapping | MapStruct |
| Validation | Jakarta Bean Validation |
| Testing | JUnit, Spring Boot Test, Spring Security Test, Testcontainers |
| Monitoring foundation | Spring Boot Actuator |
| Build | Maven |

Dependency versions are maintained in `pom.xml`.

---

## Repository structure

The code is organized by business capability and shared infrastructure.

```text
src/
├── main/
│   ├── java/com/novalabs/digitalbanking/
│   │   ├── account/          # Account API, domain, persistence and services
│   │   ├── audit/            # Audit events, API, listeners and service
│   │   ├── common/
│   │   │   ├── config/       # Async, cache, Kafka and Redis configuration
│   │   │   ├── exception/    # Business exceptions and global API errors
│   │   │   ├── kafka/        # Kafka producer and shared consumer
│   │   │   ├── outbox/       # Outbox persistence, claiming and publishing
│   │   │   ├── redis/        # Redis operations
│   │   │   ├── response/     # Standard API response models
│   │   │   └── util/         # Correlation and common utilities
│   │   ├── config/           # Request filters and OpenAPI configuration
│   │   ├── fraud/            # Fraud engine, context and rules
│   │   ├── identity/         # Registration, login, users and roles
│   │   ├── notification/     # Notification listener, sender and idempotency
│   │   ├── payment/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── event/
│   │   │   ├── idempotency/  # Request and Kafka event idempotency
│   │   │   ├── repository/
│   │   │   ├── scheduled/    # Scheduled payment workflow
│   │   │   ├── service/
│   │   │   └── validation/
│   │   ├── security/         # JWT filter, JWT service and security config
│   │   └── transactions/     # Transaction history and event handling
│   └── resources/
│       ├── application.yaml
│       ├── application-dev.yaml
│       ├── application-test.yaml
│       ├── application-prod.yaml
│       └── db/migration/     # Flyway migrations V1–V14
└── test/
    └── java/com/novalabs/digitalbanking/
        ├── account/
        ├── identity/integration/
        ├── payment/integration/
        ├── payment/service/
        └── support/
```

The tree is representative; consult the source directory for the exact current package contents.

---

## Local development setup

### Prerequisites

- JDK 21.
- Docker Engine / Docker Desktop with Docker Compose.
- Maven (or the included Maven Wrapper).
- Git.

The supplied `docker-compose.yml` starts:

| Container | Image | Host port |
|---|---|---:|
| PostgreSQL | `postgres:16-alpine` | `5432` |
| Redis | `redis:7-alpine` | `6379` |
| Kafka (KRaft) | `apache/kafka:latest` | `9092` |

> The Compose file currently uses development credentials for local use. Do not reuse these credentials in production. For repeatable builds, consider pinning the Kafka image to a specific version rather than `latest`.

### 1. Start infrastructure

From the repository root:

```bash
docker compose up -d
docker compose ps
```

Check container logs when a service is not healthy:

```bash
docker compose logs -f postgres
docker compose logs -f redis
docker compose logs -f kafka
```

### 2. Configure the application

Review:

- `src/main/resources/application.yaml`
- `src/main/resources/application-dev.yaml`
- `src/main/resources/application-test.yaml`
- `src/main/resources/application-prod.yaml`

Make sure database, Redis, Kafka and JWT settings match the environment. Keep secrets outside source control and inject them through environment variables or a secret manager.

### 3. Run the application

Linux / macOS:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Flyway migrations are located under `src/main/resources/db/migration` and are applied according to the application configuration.

### 4. Useful local endpoints

When the application is running and the active profile exposes these endpoints:

| Resource | URL |
|---|---|
| Swagger UI | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| OpenAPI JSON | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) |
| Actuator health | [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) |

Endpoint availability depends on the active profile and security configuration.

---

## Testing

Run the complete test suite:

```bash
./mvnw clean test
```

Run an individual test class:

```bash
./mvnw -Dtest=TransferServiceRollbackTest test
```

Current test source includes coverage for:

- Authentication and authorization integration.
- Payment transfer and payment history integration.
- Transfer rollback behavior.
- Account cache consistency.
- Testcontainers PostgreSQL support.

Testcontainers-backed tests require Docker to be available. The existence of a test class does not guarantee it currently passes; run the relevant test suite after changing application code or configuration.

---

## Financial correctness and reliability principles

- Keep PostgreSQL as the authoritative store for balances and payment state.
- Perform related financial writes inside clear transaction boundaries.
- Apply optimistic or pessimistic locking based on the consistency and contention requirements.
- Acquire multiple account locks in a deterministic order to reduce deadlock risk.
- Use request idempotency to make retryable payment APIs safe.
- Persist outbox events in the same transaction as the business change.
- Expect at-least-once event delivery and deduplicate at the consumer boundary.
- Make consumer side effects safe against duplicate and concurrent processing.
- Use bounded retries and define a dead-letter / recovery strategy.
- Preserve correlation identifiers across asynchronous processing where applicable.
- Never log passwords, JWTs, signing secrets or unnecessary personal/financial information.

---

## Current engineering focus

The latest work in the active development stream is focused on **Kafka consumer idempotency and reliable payment-event handling**. The branch includes a payment-completed Kafka listener, an event processor, a handler interface and implementation, plus persistence for processed Kafka events.

The next engineering/verification tasks are:

1. Resolve any remaining application-context or bean-wiring issues in the Kafka event-processing path and ensure the listener delegates to the processor.
2. Verify that a payment-completed event is consumed and handled successfully with a running Kafka broker.
3. Publish the same event more than once and verify the processed-event record prevents duplicate business side effects.
4. Test concurrent duplicate delivery and transaction boundaries around deduplication plus handling.
5. Verify consumer retry, error-handler and dead-letter behavior for transient and permanent failures.
6. Exercise outbox publication with two application instances against the same PostgreSQL database.
7. Verify scheduled-payment claiming and execution under competing scheduler instances.
8. Run `./mvnw clean test` and record the actual results.
9. Validate health/metrics exposure and add operational dashboards, alerting and distributed tracing.

These are verification and hardening goals; they are not represented as already passing end-to-end tests.

---

## Planned evolution

The following remain future enhancements, not completed implementation claims:

- Extract bounded contexts into independently deployable microservices when ownership and scaling needs justify it.
- Add an API Gateway and service-to-service authentication for a distributed deployment.
- Introduce service discovery and centralized configuration if the deployment topology requires them.
- Define versioned event contracts and schema compatibility rules.
- Add distributed tracing, centralized logging, dashboards and actionable alerts.
- Perform load, soak, concurrency, failure-injection and recovery testing.
- Establish CI/CD pipelines, deployment automation and rollback procedures.
- Add production-grade secrets management and operational runbooks.

---

## Learning outcomes

This project provides practical implementation experience with:

- Java 21 and Spring Boot backend development.
- Domain-oriented modular application design.
- REST API development and JWT-based security.
- PostgreSQL modelling and Flyway schema evolution.
- Transaction boundaries, locking, isolation and rollback.
- Idempotent financial APIs and event consumers.
- Transactional outbox and reliable asynchronous messaging.
- Kafka producers, consumers, retries and consumer groups.
- Scheduled workflows and concurrent job claiming.
- Redis cache integration and consistency considerations.
- Integration testing with Testcontainers.
- Production-readiness and observability foundations.

---

## Documentation

- [Documentation index](docs/README.md)
- [API documentation overview](docs/api/README.md)
- [Endpoint guide](docs/api/endpoints.md)
- [Architecture review](docs/architecture/architecture-review.md)
- [Development backlog](docs/backlog/august-backlog.md)

---

## Project links

- [Repository](https://github.com/venkateshprathipati/digital-banking)
- [Development branch](https://github.com/venkateshprathipati/digital-banking/tree/dev)
- [Source code](https://github.com/venkateshprathipati/digital-banking/tree/dev/src)
- [Documentation](https://github.com/venkateshprathipati/digital-banking/tree/dev/docs)

---

## Disclaimer

This is an engineering and learning project. It is not a licensed banking system and must not be used to process real customer funds or sensitive production financial data.
