# Small Wallet API

A small REST API for creating wallet accounts, depositing integer paise, transferring funds, and reading balances. Transfers are atomic and account balances are protected against overspending.

## Technology stack

- Java 17
- Spring Boot 3 / Spring MVC
- Spring Data JPA and Hibernate
- H2 file database
- Maven and JUnit 5 / Spring Boot Test

## Prerequisites and commands

Install Java 17 or later and Maven 3.8 or later.

Start the application:

```sh
mvn spring-boot:run
```

Run the full test suite:

```sh
mvn clean test
```

The API listens on port 8080 by default. Local H2 data is stored in `./data/wallet` relative to the working directory.

## API

All monetary values are integer paise. Requests and responses use JSON.

### Create an account

```sh
curl -i -X POST http://localhost:8080/api/accounts
```

Returns `201 Created`, for example `{"accountId":1,"balance":0}`.

### Deposit

```sh
curl -i -X POST http://localhost:8080/api/accounts/1/deposit \
  -H 'Content-Type: application/json' \
  -d '{"amount":5000}'
```

Returns `200 OK`, for example `{"accountId":1,"balance":5000}`.

### Transfer

```sh
curl -i -X POST http://localhost:8080/api/transfers \
  -H 'Content-Type: application/json' \
  -d '{"fromAccountId":1,"toAccountId":2,"amount":2000}'
```

Returns `200 OK`, for example `{"transferId":1,"fromAccountId":1,"toAccountId":2,"amount":2000}`.

### Read a balance

```sh
curl -i http://localhost:8080/api/accounts/1/balance
```

Returns `200 OK`, for example `{"accountId":1,"balance":3000}`.

Invalid or nonpositive amounts and same-account transfers return `400 Bad Request`. Missing accounts return `404 Not Found`. Insufficient funds and balance overflow return `409 Conflict`. Errors use `{"error":"..."}` and do not include stack traces.

## Database design

The `accounts` table stores an identity ID, `BIGINT` balance, and creation timestamp. A database check constraint requires `balance >= 0`. The `transfers` table stores an identity ID, source account ID, destination account ID, integer amount, and creation timestamp, with indexes on both account ID columns. Hibernate manages the schema with `spring.jpa.hibernate.ddl-auto=update`.

## Transactions and concurrency

Money is stored and calculated using Java `Long` values. Deposits and transfers are transactional and lock affected account rows with a database pessimistic write lock. A transfer requests locks in ascending account ID order, checks funds while holding the locks, computes the receiver's balance with `Math.addExact`, updates both accounts, and writes the transfer record in the same transaction. An exception rolls back all changes. Deposits acquire the same account lock, preventing lost updates when deposits overlap transfers or other deposits.

## Tests

The Spring integration suite uses H2 and covers successful transfers, insufficient funds with unchanged balances, invalid amounts, concurrent transfers, and transaction rollback after a simulated failure immediately after the sender debit. The rollback failure hook is configured only in test source; the production application has no such bean or API.

## Known limitations

This is a small assignment implementation. It does not provide authentication, rate limiting, idempotency, a transfer history endpoint, database migrations, or production database configuration. The H2 file database is intended for local use rather than production workloads.

## What I Would Improve With More Time

I would move money movements to a double-entry ledger with immutable entries, which would improve auditability and support stronger reconciliation. I would add database migrations, operational reconciliation, and production observability with structured logs, metrics, tracing, and alerts.
