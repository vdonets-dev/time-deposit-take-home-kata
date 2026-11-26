# XA Bank Time Deposit - Java solution

Spring Boot 3.5 / Java 21, hexagonal architecture, contract-first OpenAPI, PostgreSQL with Flyway,
Testcontainers.

## Running it

Prerequisites: JDK 21 (developed and tested on 21.0.1) and a running Docker daemon. Maven must run
on that JDK; check with `./mvnw -v`. Nothing else is needed, because PostgreSQL runs in a
Testcontainers-managed container.

```bash
cd java
./mvnw verify            # all tests: unit, architecture and integration (PostgreSQL in Docker)
./mvnw spring-boot:test-run   # starts the API on :8080 with a throwaway database and demo data
```

To run against your own PostgreSQL instead, set `DATABASE_URL`, `DATABASE_USERNAME` and
`DATABASE_PASSWORD` and start `TimeDepositApplication` (`./mvnw spring-boot:run`). Add
`--spring.profiles.active=local` if you also want the demo data.

## Triggering the endpoints with Swagger

The contract is [`src/main/resources/static/openapi.yaml`](src/main/resources/static/openapi.yaml).
It is the source of truth: the controller interface and DTOs are generated from it at build time.

1. Start the app with `./mvnw spring-boot:test-run`.
2. Open http://localhost:8080/swagger-ui/index.html.
3. **GET /time-deposits** -> *Try it out* -> *Execute*. Returns the five demo deposits with their
   withdrawals, all with a balance of 10000.00.
4. **POST /time-deposits/balance-updates** -> *Try it out* -> *Execute*. Returns `204 No Content`.
5. Run the GET again: basic (45 days) is 10008.33, student (200 days) 10025.00, student (400 days)
   unchanged, premium (30 days) unchanged, premium (90 days) 10041.67.

The same with curl:

```bash
curl -s localhost:8080/time-deposits
curl -s -X POST -o /dev/null -w '%{http_code}\n' localhost:8080/time-deposits/balance-updates
```

| Method | Path | Result |
|---|---|---|
| GET | `/time-deposits` | `200`, list of `{id, planType, balance, days, withdrawals[]}` |
| POST | `/time-deposits/balance-updates` | `204`, one month of interest applied to every deposit |

These are the only two API endpoints. Swagger UI and the contract file are static documentation.

## Structure

```
org.ikigaidigital                      domain (framework-free)
  TimeDeposit                          shared class, unchanged
  TimeDepositCalculator                updateBalance signature and behaviour unchanged
  Withdrawal
  interest/                            one InterestPolicy per plan (strategy pattern)
org.ikigaidigital.application          use cases
  port/in/                             GetAllTimeDepositsUseCase, UpdateAllBalancesUseCase
  port/out/                            TimeDepositRepository, WithdrawalRepository
  TimeDepositService                   implements both use cases, owns the transaction
org.ikigaidigital.adapter.in.web       controller implementing the generated TimeDepositsApi
org.ikigaidigital.adapter.out.persistence   JdbcClient repositories
org.ikigaidigital.config               wires the domain calculator as a bean
```

Dependencies point inwards only (adapters -> application -> domain). `ArchitectureTest` enforces this,
so a violation fails the build instead of relying on review.

## How the refactoring was done

1. **Characterization tests first.** The original test called `updateBalance` and then asserted
   `1 == 1`, so it could not catch anything. `TimeDepositCalculatorTest` now pins the existing
   behaviour at every boundary (days 30/31 for all plans, 45/46 for premium, 365/366 for student),
   rounding, unknown plan types, several deposits in one call and compounding over two runs. These
   tests were run green against the untouched original code before anything changed.
2. **Refactor under those tests.** The nested `if/else` on plan-type strings became one
   `InterestPolicy` per plan. A new plan is a new class registered with the calculator, with no edit
   to existing rules (open/closed). The calculator keeps what all plans share: the 30-day grace
   period and rounding interest to cents. The arithmetic (`balance * rate / 12`, then
   `BigDecimal.setScale(2, HALF_UP)`) is kept exactly, so results are bit-for-bit identical.
3. **Build the API around the domain**, one layer per commit (see `git log`).

## Assumptions and decisions

- **Java 21** (the brief asks for at least 17). Its features are used where they make the code simpler:
  a `switch` with `case null` and a guarded pattern (`when`) chooses the interest rule in
  `TimeDepositCalculator`; HTTP requests run on virtual threads; tests use `getFirst()`/`getLast()`
  from sequenced collections. Loops are written as streams. Preview features (string templates,
  unnamed variables) are not used.

- **Behaviour is preserved exactly**, including the parts I would question in production code:
  - Balances stay `double` because `TimeDeposit` must not change. New code uses `BigDecimal`
    (withdrawal amounts, DTOs, the database), and the persistence adapter writes exact cents, so the
    `double` only lives in memory during the calculation.
  - Plan types are matched case-sensitively, and unknown plan types earn no interest without an
    error.
  - "Monthly interest" is the annual rate divided by 12, as in the original code.
- **The 30-day grace period is applied centrally**, because the requirement says it applies "for any
  existing plans". If a future plan needs a different grace period, the check moves into the
  policies.
- **`TimeDepositCalculator` keeps its no-arg constructor** so existing callers keep working. The
  second constructor, which takes a list of policies, is the extension point.
- **`days` is not incremented by the balance update.** The original calculator never changed it, so I
  assume something else keeps the deposit's age up to date.
- **Withdrawals do not affect interest.** No requirement links them; they are only returned by GET.
  Because `TimeDeposit` cannot gain a field, the application layer returns a
  `TimeDepositWithWithdrawals` read model.
- **The balance update is `POST /time-deposits/balance-updates`**, not `PUT`, because it is not
  idempotent: each call applies another month of interest.
- **Table names are snake_case** (`time_deposits.plan_type`) and map one-to-one to the camelCase names
  in the requirements. CamelCase names would have to be quoted in every PostgreSQL query.
- **JdbcClient instead of JPA.** Persistence is three simple queries; JPA entities, mapping and dirty
  checking would add classes without any benefit here.
- **Demo data is a separate Flyway location** that only the `local` profile loads, so it never
  reaches a real database or the tests.
- **Invalid input is not handled** (for example a null plan type), as the brief allows.

## Known limitations / next steps

- **Repeated or concurrent updates.** Each POST applies another month of interest, so a retried
  request applies it twice. Two concurrent requests read the same balances, and one month is lost.
  In production I would record which month has been applied (an idempotency key or an
  "interest applied for period" table) and lock the rows (`SELECT ... FOR UPDATE`) or use optimistic
  locking.
- **All deposits are loaded into memory** in one transaction. For large volumes, process them in
  pages or batches.
- No authentication, since none was requested.

## AI-assisted development

See [`../AI_USAGE.md`](../AI_USAGE.md) and the agent rules in [`../CLAUDE.md`](../CLAUDE.md).
