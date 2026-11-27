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

The contract is [openapi.yaml](src/main/resources/static/openapi.yaml). The controller interface and
DTOs are generated from it during the build, and Swagger UI shows this file, not a document
generated from the code.

### Trigger the endpoints in Swagger UI

1. Start the application with `./mvnw spring-boot:test-run` and wait for `Started
   TimeDepositApplication` in the log.
2. Open <http://localhost:8080/swagger-ui/index.html>.
3. Expand **GET /time-deposits**, click **Try it out**, then **Execute**. The response is 200 with
   the five sample deposits, each with its withdrawals; every balance is `10000.00`.
4. Expand **POST /time-deposits/balance-updates**, click **Try it out**, then **Execute**. It takes
   no parameters or body and returns 204.
5. Execute the GET again. One month of interest has been applied:

   | id | plan | days | balance before | balance after |
   |---|---|---|---|---|
   | 1 | basic | 45 | 10000.00 | 10008.33 |
   | 2 | student | 200 | 10000.00 | 10025.00 |
   | 3 | student | 400 | 10000.00 | 10000.00 (past the first year) |
   | 4 | premium | 30 | 10000.00 | 10000.00 (first 30 days) |
   | 5 | premium | 90 | 10000.00 | 10041.67 |

   Each further POST applies another month.

### The same with curl

```sh
curl http://localhost:8080/time-deposits
curl -i -X POST http://localhost:8080/time-deposits/balance-updates
```

The raw contract is also served at <http://localhost:8080/openapi.yaml>.

## Design and assumptions

The web and JDBC adapters depend on application ports. Separate application services handle
reading deposits and updating balances. The update service coordinates transactions and the
calculator. Interest policies contain the plan rules, allowing another plan
to be registered without changing existing rules. `TimeDeposit` and `TimeDepositCalculator`
retain their original packages and public signatures. The package is part of a class's fully
qualified name, so moving these shared classes would break existing callers at compile time and at
run time; they stay in `org.ikigaidigital`, and `ArchitectureTest` treats them as domain classes.

The original calculator's behaviour is preserved, including annual rates divided by 12, its
floating-point arithmetic and interest rounding. The brief states that `updateBalance` works
correctly, so the balance update calls it: each batch is turned into `TimeDeposit` objects, passed
to `updateBalance`, and the resulting `Double` balances are rounded back to cents. The database
and API keep balances as exact `NUMERIC(19,2)` / `BigDecimal`. A `double` resolves a cent only
below about 70 trillion, so beyond that the original calculation would lose cents; such
balances are out of scope for a time deposit.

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
