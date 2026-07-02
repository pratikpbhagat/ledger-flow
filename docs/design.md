# LedgerFlow — Event-Driven Transaction Processing & Reconciliation Pipeline (Design Doc)

A Java-based, event-driven microservices system simulating financial transaction ingestion, validation, enrichment, and reconciliation — built as a portfolio piece demonstrating async messaging, service decoupling, and PostgreSQL-backed state management. Originally scoped around GCP/Pub/Sub per the inspiring job brief; this version uses AWS equivalents per your preference.

**Stack:** Java (Spring Boot), AWS (SQS/SNS or EventBridge, ECS/Fargate or Lambda), PostgreSQL (RDS)

**Portability note:** the architecture and service boundaries below are cloud-agnostic by design — if you later want to demonstrate the GCP-specific stack (Pub/Sub, Cloud Run/GKE) for a brief like the one that inspired this, the service logic ports over almost unchanged; only the messaging/deployment layer swaps. Worth mentioning explicitly in an interview if this project comes up.

---

## 1. Why This Shape (mapped to the brief's requirements)

| Requirement | How this project demonstrates it |
|---|---|
| Java | Spring Boot services throughout |
| Event-driven architecture | Every service boundary is a pub/sub event, not a direct call |
| Async processing | Each service is an independent consumer, processes at its own pace |
| Messaging systems (Pub/Sub/RabbitMQ) | AWS SNS+SQS (fan-out pattern) — directly analogous to Pub/Sub topics/subscriptions |
| PostgreSQL | Reference data + final reconciled state |
| System design for performance/reliability/scalability | DLQ strategy, idempotency, backpressure handling — all explicitly designed, not afterthoughts |
| Finance sector (nice-to-have) | Transaction/reconciliation domain throughout |

---

## 2. Architecture Overview

```
[Simulated feed] → Ingestion Service
                         │ publish → SNS topic: transactions.raw
                         ▼
              ┌──────────────────────┐
              │  SQS: validation-sub  │──▶ Validation Service
              └──────────────────────┘         │
                                    publish ────┼──▶ SNS: transactions.valid
                                                 └──▶ SNS: transactions.rejected
                                                          │
                                          ┌───────────────┘
                                          ▼
                              SQS: rejected-sub ──▶ Rejection Handler Service
                                                          (logs, notifies, persists)

              transactions.valid
                    │
                    ▼
         SQS: enrichment-sub ──▶ Enrichment Service (reads reference data from Postgres)
                    │ publish
                    ▼
         SNS: transactions.enriched
                    │
                    ▼
         SQS: reconciliation-sub ──▶ Reconciliation Service
                    │                     - matches against ledger/expected records
                    │                     - persists final state to Postgres
                    ▼
         SNS: transactions.reconciled ──▶ (downstream consumers / reporting)

  Every SQS queue has a DLQ attached — failed messages after N retries
  land there, visible via a small admin/monitoring endpoint, reprocessable.
```

**Why SNS+SQS fan-out rather than SQS alone:** SNS gives you the "topic" concept (multiple independent consumers can subscribe to the same event without the publisher knowing about them), while SQS gives each consumer its own durable, at-least-once queue with visibility timeout and retry semantics — together this is the closest AWS-native analogue to GCP Pub/Sub's topic/subscription model, which is exactly the concept the original brief is testing for.

---

## 3. Services

### 3.1 Ingestion Service
- Simulated entry point: accepts transactions via a REST endpoint (or reads from a mock feed file/generator) rather than a real bank integration
- Publishes raw transaction events to `transactions.raw` — does no validation itself, keeping this service's responsibility narrow (ingest and hand off, nothing else)
- Assigns a unique, idempotent `transaction_id` at ingestion if the source doesn't provide one — this ID is what every downstream service uses to guarantee idempotency

### 3.2 Validation Service
- Consumes `transactions.raw`
- Validates structure, required fields, currency codes, amount sanity checks
- Publishes to `transactions.valid` or `transactions.rejected` depending on outcome
- Stateless — no DB writes here, keeps this service trivially horizontally scalable

### 3.3 Enrichment Service
- Consumes `transactions.valid`
- Looks up reference data from PostgreSQL: account metadata, currency conversion rates, counterparty info
- Publishes enriched event to `transactions.enriched`
- This is where PostgreSQL read load actually matters — worth designing with connection pooling (HikariCP) and read replicas in mind if you want to discuss scalability decisions in an interview

### 3.4 Reconciliation Service
- Consumes `transactions.enriched`
- Matches each transaction against an expected/ledger record (simulate a simple "expected transactions" table to reconcile against)
- Flags discrepancies (amount mismatch, missing counterpart record, duplicate)
- **Writes final state to PostgreSQL** — this is the system of record
- Publishes `transactions.reconciled` for any downstream consumers (e.g. a reporting service, out of scope for MVP)

### 3.5 Rejection Handler Service
- Consumes `transactions.rejected`
- Persists rejected transactions with reason codes for audit/investigation
- Simple, but demonstrates that failure paths are treated as first-class, not just logged and forgotten

### 3.6 DLQ Monitor (small, but worth building)
- A lightweight endpoint or scheduled job that reports DLQ depth per queue
- In a real system this would page someone; here, even just a `GET /health/dlq-status` endpoint returning counts is enough to demonstrate you designed for failure visibility

---

## 4. Idempotency & Ordering (the design conversation this project is really for)

This is the part worth over-preparing on, since it's exactly what a senior backend interview for this kind of role will probe:

- **Idempotency:** every service upserts/checks by `transaction_id` before acting — e.g. the Reconciliation Service checks "have I already written a final record for this transaction_id?" before writing, so redelivery (which SQS's at-least-once guarantee makes inevitable) never double-processes. A unique constraint on `transaction_id` in the relevant Postgres tables enforces this at the DB level as a second line of defense, not just application logic.
- **Ordering:** standard SQS doesn't guarantee order; if a specific stream needs strict per-account ordering, use **FIFO SQS queues** with `MessageGroupId = account_id`, which orders messages within a group while still allowing parallelism across accounts — worth explicitly designing which topics need this (reconciliation likely does, validation likely doesn't) rather than blanket-applying FIFO everywhere and losing throughput.
- **Retry/backoff:** configure SQS redrive policy (max receive count before DLQ), combined with exponential backoff in the consumer for transient failures (e.g. a Postgres connection blip) vs immediate DLQ for permanent failures (e.g. malformed data that will never succeed on retry) — distinguishing these two failure classes is a good thing to articulate explicitly.
- **Schema evolution:** version event payloads (`schema_version` field) from day one, even in a portfolio project — lets you talk credibly about how you'd evolve the system without breaking existing consumers, which is a real concern in any long-lived event-driven system.

---

## 5. PostgreSQL Schema

### `accounts` (reference data)
- id, account_number, name, currency, created_at

### `exchange_rates` (reference data)
- id, from_currency, to_currency, rate, as_of_date

### `expected_ledger_entries` (what reconciliation matches against)
- id, transaction_id (nullable until matched), account_id, expected_amount, expected_currency, status

### `reconciled_transactions` (system of record — final state)
- id, transaction_id (unique constraint — idempotency enforcement), account_id, amount, currency, amount_usd (normalized), status (matched/discrepancy/unmatched), discrepancy_detail (nullable), reconciled_at

### `rejected_transactions`
- id, transaction_id, raw_payload (jsonb), reason_code, rejected_at

---

## 6. AWS Resource Choices

| component | choice | notes |
|---|---|---|
| Compute | ECS/Fargate (one task definition per service) | avoids managing servers, still "real" containers — reasonable middle ground vs Lambda for services with sustained SQS polling |
| Messaging | SNS (topics) + SQS (per-consumer queues) + DLQs | closest analogue to Pub/Sub's topic/subscription model |
| DB | RDS PostgreSQL | managed, supports read replicas if you want to discuss scaling enrichment reads |
| IaC | Terraform or AWS CDK | strongly recommended — deploying this repeatably is itself a portfolio point |
| Observability | CloudWatch Logs + a couple of custom metrics (DLQ depth, processing latency per stage) | even minimal observability shows "reliability" thinking, which the brief explicitly lists |
| Secrets | AWS Secrets Manager | DB credentials, never hardcoded |

---

## 7. Suggested Build Order

1. **PostgreSQL schema + a simple seed script** (accounts, exchange rates, expected ledger entries)
2. **Ingestion Service** — REST endpoint or mock generator, publish to SNS, get one message flowing end to end to a "do nothing" consumer first
3. **Validation Service** — wire in real logic, valid/rejected branching
4. **Enrichment Service** — Postgres reads, connection pooling
5. **Reconciliation Service** — the idempotency + matching logic, Postgres writes with the unique constraint
6. **Rejection Handler + DLQ monitor**
7. **Idempotency test harness** — deliberately redeliver the same message multiple times, prove no double-processing occurs; this test is one of the most valuable artifacts in the whole project for an interview conversation
8. **IaC (Terraform/CDK)** to deploy the whole thing repeatably
9. **A short load/failure test**: kill a service mid-processing, show messages aren't lost (they redeliver from SQS); intentionally send malformed data, show it lands in DLQ rather than crashing the consumer

---

## 8. What to Highlight in an Interview/Application

- **Idempotency enforcement at two layers** (application check + DB unique constraint) — a senior-level detail many candidates miss
- **Explicit ordering decisions** (FIFO where needed, standard where throughput matters more) rather than a blanket policy
- **Distinguishing transient vs permanent failure handling** in retry logic
- **Schema versioning from day one**, even in a small project — shows you think about long-lived systems, not just "make it work once"
- **The redelivery test** — walk through exactly how you proved the system doesn't double-process, with actual logs/screenshots if you build it

---

## 9. If You Do Want the GCP Version Later

Since the actual job brief specifically requires GCP, consider a follow-up pass (or a parallel branch) translating this to Pub/Sub + Cloud Run/GKE if you're seriously applying to roles like this one — the service logic, idempotency design, and schema are all portable; only the messaging/deployment layer changes (Pub/Sub topics+subscriptions instead of SNS+SQS, Cloud Run or GKE instead of ECS/Fargate, Cloud SQL instead of RDS). Having *both* versions of the same well-designed system would be a genuinely distinctive portfolio artifact, since it also demonstrates you understand the concepts independent of any one cloud vendor's specific APIs.

---

## 10. Originality Note

Built as a generalized event-driven transaction processing pattern, not tied to any specific company's actual systems or proprietary business logic. Use synthetic/simulated transaction and reference data when building.
