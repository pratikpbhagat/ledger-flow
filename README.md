# LedgerFlow

Event-driven transaction processing and reconciliation pipeline. See
[`docs/design.md`](docs/design.md) for the full design doc; this README covers what's built and
how to run it.

```
Ingestion --SNS--> transactions-raw --SQS--> Validation --SNS--> transactions-valid/rejected
                                                                        |            |
                                                          SQS: enrichment-sub    SQS: rejected-sub
                                                                        |            |
                                                                  Enrichment    Rejection Handler
                                                                        |            (writes rejected_transactions)
                                                        SNS: transactions-enriched.fifo
                                                                        |
                                                        SQS: reconciliation-sub.fifo
                                                                        |
                                                                 Reconciliation
                                                          (writes reconciled_transactions)
                                                                        |
                                                        SNS: transactions-reconciled
```

Every SQS queue has a matching DLQ wired via a redrive policy (max 5 receives). `dlq-monitor-service`
exposes `GET /health/dlq-status` to report depth per DLQ.

## Modules

| Module | Role |
|---|---|
| `common` | Shared event DTOs, topic/queue name constants, `EventPublisher` (SNS wrapper) |
| `ingestion-service` | `POST /transactions` → publishes to `transactions-raw` |
| `validation-service` | Structural validation, stateless, routes to `transactions-valid`/`transactions-rejected` |
| `enrichment-service` | Resolves account + FX reference data from Postgres, publishes to `transactions-enriched.fifo` |
| `reconciliation-service` | Matches against `expected_ledger_entries`, writes `reconciled_transactions` (system of record) |
| `rejection-handler-service` | Persists `rejected_transactions` for audit |
| `dlq-monitor-service` | `GET /health/dlq-status` |

## Ordering decision

`transactions-enriched` / `reconciliation-sub` are FIFO (`MessageGroupId` = `accountId`,
`MessageDeduplicationId` = `transactionId`) because reconciliation's matching logic is
order-sensitive per account. Every other topic/queue is standard, since validation and
enrichment don't need ordering and blanket FIFO would cost throughput for no benefit.

## Idempotency

Enforced twice, per the design doc:
1. **Application check** — `ReconciliationService.reconcile` checks `existsByTransactionId`
   before doing any matching work, and `RejectedTransactionListener` does the same.
2. **DB constraint** — `reconciled_transactions.transaction_id` and
   `rejected_transactions.transaction_id` both carry a unique constraint; a
   `DataIntegrityViolationException` on insert (the race where two redelivered copies pass the
   check concurrently) is caught and treated as "already processed, skip."

## Running locally

Prerequisites: Java 21, Maven, Docker + Docker Compose.

```bash
# 1. Build everything
mvn clean install -DskipTests

# 2. Bring up Postgres + LocalStack (SNS/SQS) + run Flyway migrations
docker compose up -d

# 3. Run each service in its own terminal
(cd ingestion-service && mvn spring-boot:run)
(cd validation-service && mvn spring-boot:run)
(cd enrichment-service && mvn spring-boot:run)
(cd reconciliation-service && mvn spring-boot:run)
(cd rejection-handler-service && mvn spring-boot:run)
(cd dlq-monitor-service && mvn spring-boot:run)

# 4. Submit a transaction that matches seeded account ACC-1002 (see db/migration/V2__seed_reference_data.sql)
curl -X POST http://localhost:8081/transactions \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN-SEED-2","accountNumber":"ACC-1002","amount":1000.00,"currency":"EUR"}'

# 5. Check DLQ depth (should be all zeros on a healthy run)
curl http://localhost:8086/health/dlq-status
```

Watch the service logs to follow the transaction through validation → enrichment →
reconciliation. Submitting the same `transactionId` again exercises the idempotency path — the
second delivery should be logged and skipped rather than double-written.

## CI

`.github/workflows/ci.yml` runs on every push/PR to `main`:
- **build** — `mvn clean verify` across all modules, uploads the packaged jars as a build artifact.
- **integration-smoke-test** — spins up real Postgres + LocalStack service containers, applies
  the Flyway migrations, provisions the SNS topics/SQS queues via `scripts/localstack-init.sh`,
  boots `ingestion-service` against them, and confirms a submitted transaction actually reaches
  the `validation-sub` queue. This is the check that catches wiring bugs the module-level
  `mvn compile` can't (it's what caught the `spring-boot-maven-plugin` repackage binding being
  missing, before this workflow existed).

There's no deploy stage yet since there's no Terraform/CDK defined - see below.

## What's scaffolded vs. not yet built

Built: schema + seed data, all six services wired end-to-end, FIFO ordering where it matters,
idempotency at both layers, DLQs with redrive policies, the DLQ monitor endpoint.

Not yet built (natural next steps, see `docs/design.md` §7-9):
- Terraform/CDK for real AWS deployment (this scaffold only provisions LocalStack for local dev,
  via `scripts/localstack-init.sh`)
- An automated idempotency/redelivery test harness
- A deliberate load/failure test (kill a service mid-processing, send malformed data)

**Note on this session:** the code was verified by compiling every module (`mvn clean install`
succeeds and produces a runnable jar per service), but a live `docker compose up` end-to-end run
was not performed here — this sandbox's egress policy blocks the Docker Hub host needed to pull
the `postgres` and `localstack` images. Run the steps above on a machine with normal Docker Hub
access to verify the full pipeline.
