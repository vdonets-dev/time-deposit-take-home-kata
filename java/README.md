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

To run against your own PostgreSQL instead, set `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` and start `TimeDepositApplication`
(`./mvnw spring-boot:run`). There are deliberately no defaults: without them the application fails
at startup. Add `--spring.profiles.active=local` if you also want the demo data.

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
6. Each further POST applies one more month of interest.
7. **GET /time-deposits** with `page` `1` and `size` `2` returns deposits 3 and 4 only.

The same with curl:

```bash
curl -s localhost:8080/time-deposits
curl -s 'localhost:8080/time-deposits?page=1&size=2'
curl -s -X POST -o /dev/null -w '%{http_code}\n' localhost:8080/time-deposits/balance-updates
```

| Method | Path | Result |
|---|---|---|
| GET | `/time-deposits` | `200`, list of `{id, planType, balance, days, withdrawals[]}`; optional `page`/`size` |
| POST | `/time-deposits/balance-updates` | `204`, one month of interest applied to every deposit |

The contract exposes two business operations. Springdoc also serves the Swagger UI and its documentation routes.

Without `size`, GET returns every deposit, as the requirements ask. With `size` and an optional
zero-based `page`, it returns one page, for example `/time-deposits?page=1&size=2`.

## Code style

No magic numbers (rates, day limits, scale, batch size and test timeouts are named constants);
methods are short and named with verbs, so nesting stays shallow; SQL uses named parameters; tests
are parameterized wherever several cases share one shape. Google Java Style throughout, checked on every build: Spotless runs google-java-format, and
Checkstyle runs the official `google_checks.xml` with zero violations allowed. Run
`./mvnw spotless:apply` to reformat. Test names follow Google's
`methodUnderTest_scenario_expectedResult` pattern. The only exception is Checkstyle's Javadoc
requirement for `TimeDeposit` (see Structure).

## Structure

```
org.ikigaidigital                      original public entry points
  TimeDeposit                          shared class, public API unchanged
  TimeDepositCalculator                updateBalance signature and behaviour unchanged
org.ikigaidigital.domain               framework-free domain types
  Withdrawal, StoredTimeDeposit
  interest/
    InterestPolicy                     strategy: one rule per plan type
    Basic/Student/PremiumInterestPolicy  one self-contained class per plan
    StandardInterestPolicies           the one place plans are registered
org.ikigaidigital.application          use cases
  port/in/                             GetAllTimeDepositsUseCase, UpdateAllBalancesUseCase
  port/out/                            TimeDepositRepository, WithdrawalRepository
  TimeDepositService                   implements both use cases, owns the transactions
org.ikigaidigital.adapter.in.web       controller implementing the generated TimeDepositsApi
org.ikigaidigital.adapter.out.persistence   JdbcClient repositories
org.ikigaidigital.config               exposes the calculator as a Spring bean
```

Dependencies point inwards only (adapters -> application -> domain). `ArchitectureTest` enforces this,
so a violation fails the build instead of relying on review.

The shared types keep their original names, `org.ikigaidigital.TimeDeposit` and
`org.ikigaidigital.TimeDepositCalculator`. Existing clients can keep their imports,
constructors and calls to `updateBalance(List<TimeDeposit>)`.

## How the refactoring was done

1. **Characterization tests first.** The original test called `updateBalance` and then asserted
   `1 == 1`, so it could not catch anything. `TimeDepositCalculatorTest` now pins the existing
   behaviour at every boundary (days 30/31 for all plans, 45/46 for premium, 365/366 for student),
   rounding, unknown plan types, several deposits in one call and compounding over two runs. These
   tests were run green against the untouched original code before anything changed.
2. **Refactor under those tests.** The nested `if/else` on plan-type strings became the
   `InterestPolicy` strategy, with one self-contained class per plan (`BasicInterestPolicy`,
   `StudentInterestPolicy`, `PremiumInterestPolicy`). Changing one plan touches only its class.
   The three classes repeat the one-line formula `balance * rate / 12` on purpose: the similarity
   is coincidental, the plans are separate products that will change independently, and a shared
   base class or generic record would couple them for the sake of one line. Each policy owns its
   whole eligibility rule, including the 30-day grace period, so a new plan never requires editing
   the calculator or the existing plans: it is a new class plus one entry in
   `StandardInterestPolicies.all()` (open/closed). A second policy for
   the same plan type is rejected when the calculator is built. Rates and day limits are named
   constants. The arithmetic (`balance * rate / 12`, then `new BigDecimal(interest).setScale(2, HALF_UP)`) is kept
   exactly, so results are bit-for-bit identical.
3. **Build the API around the domain**, one layer per commit (see `git log`).

## Assumptions and decisions

- **Java 21** supplies records for read models and sequenced collection accessors for ordered
  batches. The update loop locks and writes each batch within the same transaction.
- **No virtual threads.** Throughput here is limited by the database connection pool, not by
  threads, so they would add a setting without a measurable benefit.
- **Lombok only for `@RequiredArgsConstructor` and `@Slf4j`**, outside the domain. Value types are
  Java records, which do what `@Value`/`@Data` would. `TimeDeposit` has no Lombok, so its API stays
  explicit.

- **Money and compatibility.** The public calculator still adds a rounded interest credit to
  the shared class's `Double` balance. PostgreSQL, the read model and the HTTP response carry
  decimal balances. A stored deposit uses the same legacy formula and binary rounding for its
  interest credit, then adds the credit directly to its original `BigDecimal` principal.
  For example, a student balance of 6.00 earns 0.01. A deposit in its grace period retains
  every stored cent, including balances beyond the cent precision of a double.
- Plan types are case-sensitive. Unknown plan types earn zero. The original calculation treats
  the listed rates as annual rates and divides by twelve for each monthly run.
- **The 30-day grace period belongs to each policy.** The requirement says it applies "for any
  existing plans", so each of the three plans states it in its own eligibility rule (premium's
  45 days already covers it); a future plan decides for itself.
- **Rates live in code, not in configuration.** They are business rules covered by the
  characterization tests; a rate in a properties file could change interest without any test
  noticing. Moving them to configuration is straightforward if rates must change without a release.
- **`TimeDepositCalculator` keeps its no-arg constructor** so existing callers keep working. The
  second constructor, which takes a list of policies, is the extension point.
- **`days` is not incremented by the balance update.** The original calculator never changed it, so I
  assume something else keeps the deposit's age up to date.
- **Withdrawals do not affect interest.** No requirement links them; they are only returned by GET.
  Because `TimeDeposit` cannot gain a field, the application layer returns a
  `TimeDepositWithWithdrawals` read model.
- **The balance update is `POST /time-deposits/balance-updates`**, not `PUT`, because it is not
  idempotent: each call applies another month of interest, exactly like the original
  `updateBalance`. A scheduler is expected to call it once a month. Guarding against a second call
  in the same month needs a record of applied months, a new table and a business rule the brief
  does not ask for, so it is listed under next steps instead.
- **Concurrency: row locks in a consistent order.** The update reads deposits with
  `SELECT ... FOR UPDATE`, so a second run that starts while the first is still running waits, then
  sees the first run's committed balances. Without this, both read the same balances and one month
  of interest is lost. Both lock rows in id order, so they cannot deadlock.
  `updateAllBalances_concurrentRuns_eachAppliesFullMonth` reproduces the race; it fails when
  `FOR UPDATE` is removed.
- **Performance: keyset batches inside one transaction.** The update reads, locks and writes 500
  deposits at a time (`time-deposits.balance-update.batch-size`). Batches use `WHERE id > :last` on
  the primary key, so each batch is an index seek, unlike `OFFSET`, which gets slower the further it
  goes. Writes are JDBC batch updates. Memory stays bounded; the run as a whole stays atomic, so a
  failure halfway leaves no deposit half-updated. The trade-off is one long
  transaction holding row locks until it commits (see below).
- **GET loads withdrawals with one range query.** Deposits come back ordered by id, so their
  withdrawals are exactly those with `time_deposit_id BETWEEN first AND last`: one indexed query per
  request, with no N+1 queries and no IN list that could exceed PostgreSQL's parameter limit. Both
  queries run in one `REPEATABLE READ` read-only transaction, so they see the same snapshot.
- **Paging is opt-in** so GET still returns all deposits by default, as the requirements say.
  Page/size paging uses `OFFSET`, which is fine for browsing; very deep pages would need keyset
  paging (`afterId`) like the batch update.
- **Table names are snake_case** (`time_deposits.plan_type`) and map one-to-one to the camelCase names
  in the requirements. CamelCase names would have to be quoted in every PostgreSQL query.
- **JdbcClient instead of JPA.** Persistence is a handful of explicit queries, and the locking and
  batching are visible in the SQL; JPA entities, mapping and dirty checking would add classes and
  hide exactly that.
- **Demo data is a separate Flyway location** that only the `local` profile loads, so it never
  reaches a real database or the tests.
- **Invalid input is not handled**, as the brief allows: the schema requires a plan type. The original public
  calculator ignores a null plan type through day 30 and fails on it afterwards.
- **Each run logs one line** with the number of deposits updated. An audit trail per deposit is
  listed below.
- **Configuration fails fast.** `batch-size` must be at least 1 (0 would silently update nothing),
  and there are no database defaults. Graceful shutdown is Spring Boot's default since 3.4, and an
  interrupted run rolls back completely.

## Known limitations / next steps

- **A repeated call applies another month.** A retry after a timeout or a double trigger by the
  scheduler would pay interest twice. The fix is to pass the month to the update
  (`?period=2026-11`) and record applied months in a table with the month as primary key: a second
  insert for the same month waits for the first transaction and then conflicts, so the repeat does
  nothing. I left it out because the brief does not ask for it, but it is the first thing I would
  add before production.
- **One long transaction.** For millions of deposits the run holds row locks until it commits,
  which blocks other writes to deposits and holds back vacuum. The next step is one transaction per
  batch plus a ledger, `interest_postings` with a unique `(deposit_id, period)`, written together
  with each balance. A failed run then resumes where it stopped, and a deposit can never get the
  same month twice. That ledger is also the per-deposit audit trail.
- **A long run behind a synchronous HTTP call** can outlive a gateway timeout, and the client's
  retry then applies another month (see the first point). Seeing the run's progress would need a
  status endpoint, and the brief allows only two.
- **`page` and `size` are not validated.** `size=0` returns an empty list, a negative value fails in
  PostgreSQL with a 500, and a very large `size` returns the whole table again. In production I
  would cap `size` (for example at 1000) and return 400 for values outside the limits.
- **No lock or statement timeouts.** A request waiting for another run's lock waits until that run
  ends.
- **No authentication.** Anyone who can reach the service can trigger the balance update; in
  production it would be restricted to the scheduler or to an operator role.

## AI-assisted development

See [`../AI_USAGE.md`](../AI_USAGE.md) and the agent rules in [`../CLAUDE.md`](../CLAUDE.md).
