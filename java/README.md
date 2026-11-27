# XA Bank Time Deposit - Java solution

Spring Boot 3.5 and Java 21, with PostgreSQL, Flyway, an OpenAPI contract and Testcontainers.

## Run

Use JDK 21 and a running Docker daemon.

```sh
cd java
./mvnw clean verify
./mvnw spring-boot:test-run
```

The second command starts the application at port 8080 with a temporary PostgreSQL database and
sample deposits. To use an existing database, set `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`, then run
`./mvnw spring-boot:run`.

## API

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) and use **Try it out** to call:

- `GET /time-deposits` returns all deposits with their withdrawals.
- `POST /time-deposits/balance-updates` applies one month of interest and returns 204.

The contract is [openapi.yaml](src/main/resources/static/openapi.yaml). DTOs and the controller
interface are generated from it during the build. Swagger UI and Springdoc also serve documentation
routes.

## Design and assumptions

The web and JDBC adapters depend on application ports. Separate application services handle
reading deposits and updating balances. The update service coordinates transactions and the
calculator. Interest policies contain the plan rules, allowing another plan
to be registered without changing existing rules. `TimeDeposit` and `TimeDepositCalculator`
retain their original packages and public signatures.

The original calculator's behaviour is preserved, including annual rates divided by 12, its
floating-point arithmetic and interest rounding. The stored deposit and API retain balances as
`BigDecimal`. For an update, the original calculation produces an interest amount from a `Double`
balance. The rounded interest is added to the exact stored balance. Large balances can therefore
produce a different final balance from calling `updateBalance` directly, and their interest still
has the precision limitations of `double`.

Each update processes ordered batches under one database transaction. Row locks prevent concurrent
updates from overwriting each other, and a failure rolls back earlier batches. Batch size defaults
to 500 and is configured by `time-deposits.balance-update.batch-size`. Each batch uses a
new read-committed snapshot. If another system inserts a deposit behind the current batch cursor
during the run, that deposit is not included in the current update.

Every POST applies another month. Deposit age is not incremented and withdrawals do not change
the calculation, matching the original calculator.

GET returns every deposit and loads the withdrawals in one query. The full result is held in memory.

Flyway V1 creates the `time_deposits` and `withdrawals` tables using snake_case column names.
The `local` profile adds sample data.

The tests cover the plan boundaries and rounding, the API and persistence with PostgreSQL,
rollback, batching, concurrency and architecture dependencies.

## AI-assisted development

See [AI_USAGE.md](../AI_USAGE.md) and [CLAUDE.md](../CLAUDE.md).
