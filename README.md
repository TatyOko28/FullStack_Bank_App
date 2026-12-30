# Digital Bank

[![CI/CD](https://github.com/TatyOko28/FullStack_Bank_App/actions/workflows/ci.yml/badge.svg)](https://github.com/TatyOko28/FullStack_Bank_App/actions/workflows/ci.yml)

A digital banking platform: accounts, transfers, loans, cards, fraud detection and real-time notifications, with a
customer dashboard and an administration dashboard.

**Stack:** Java 21 · Spring Boot 4.1 · Spring Security (OAuth2 Resource Server, JWT) · Hibernate/JPA · PostgreSQL ·
Redis · Flyway · Angular 22 · TypeScript · Docker · Kubernetes/Helm · GitHub Actions · Prometheus · Grafana · OpenTelemetry

![Customer dashboard: accounts, balances and latest operations](docs/images/customer-dashboard.png)

| Administration | Fraud review |
|---|---|
| ![Administration dashboard with pending tasks and activity chart](docs/images/admin-dashboard.png) | ![List of suspended transfers with risk score and decision buttons](docs/images/fraud-review.png) |

<sub>Screenshots show sample data.</sub>

> This is a learning project, not a real bank. Never use real personal or card data in it.

**Contents:** [Quick start](#quick-start) · [Demo accounts](#demo-accounts) · [Guided tour](#guided-tour) ·
[Behind the scenes](#behind-the-scenes) · [Monitoring](#monitoring) · [Kubernetes](#kubernetes-on-your-computer) · [Tests](#automated-tests) ·
[Architecture](#architecture) · [Troubleshooting](#troubleshooting)

---

## Quick start

### Option A: Docker only (nothing else to install)

You need [Docker Desktop](https://www.docker.com/products/docker-desktop/), or Docker Engine with Compose v2, running.

```bash
git clone https://github.com/TatyOko28/FullStack_Bank_App.git
cd FullStack_Bank_App
docker compose -f compose.yaml -f compose.app.yaml up --build -d
```

The first build takes several minutes. Follow it until you see `Started DigitalBankApplication` (`Ctrl+C` leaves the logs):

```bash
docker compose -f compose.yaml -f compose.app.yaml logs -f app
```

Then open **http://localhost:8080**.

### Option B: from your IDE (to read or change the code)

You need JDK 21, [Node.js 24 LTS](https://nodejs.org/) (24.15 or later) and Docker running. Docker still provides the database and Redis.

1. Clone the repository and open its folder in IntelliJ IDEA (the free Community edition is enough). Wait for the Maven import.
2. If asked, accept **Enable annotation processing** (Lombok).
3. Build the Angular interface once, in a terminal at the root of the project:

   ```bash
   cd frontend
   npm ci
   npm run build
   ```

4. Select **1 - Banque (Docker)** next to the ▶ button and run it.

Without an IDE, if Maven is installed, replace step 4 with `mvn spring-boot:run`.

**Working on the interface:** keep the backend running, then run `npm start` in `frontend/` and open
**http://localhost:4200**. The page reloads on every change, and API calls are forwarded to port 8080.

The application starts PostgreSQL, Redis, pgAdmin and Mailpit by itself. Flyway then creates the tables.
Do not run options A and B at the same time: both use port 8080.

### Where everything is

| URL | What it is |
|---|---|
| http://localhost:8080 | Customer and administration dashboards |
| http://localhost:8080/swagger-ui.html | API documentation (Swagger) |
| http://localhost:8025 | Mailpit: every e-mail the bank "sends" lands here |
| http://localhost:5050 | pgAdmin: browse the database (server password: `bank`) |

From another database tool: host `localhost`, port `5433`, and `bank` as database, user and password.

### Stop or reset

These commands work for both options. With option B, stop the application in the IDE first.

```bash
# Stop, keep the data
docker compose -f compose.yaml -f compose.app.yaml down

# Stop and ERASE all data, to start again from the demo state
docker compose -f compose.yaml -f compose.app.yaml down -v
```

---

## Demo accounts

The password is `Password123!` for all of them.

| E-mail | Role | Can do |
|---|---|---|
| `alice@bank.local` | Customer, starts with €8,500 | Own accounts, transfers, loans, cards |
| `bob@bank.local` | Customer, starts with €1,200 | Same |
| `conseiller@bank.local` | Employee | Identity checks, cash desk, loans, fraud review |
| `admin@bank.local` | Administrator | All of the above, plus accounting, users and audit log |

The interface is in French. These are the labels you will need:

| French | English | French | English |
|---|---|---|---|
| Se connecter / Se déconnecter | Sign in / Sign out | Clients | Customers |
| Ouvrir un compte | Open an account | Valider / Refuser | Approve / Reject |
| Mes comptes | My accounts | Guichet | Cash desk |
| Virement | Transfer | Demandes de prêt | Loan requests |
| Prêts | Loans | Contrôle de fraude | Fraud control |
| Cartes | Cards | Comptabilité | Accounting |
| Profil | Profile | Journal d'audit | Audit log |

**Tip:** use a normal window for the customer and a private window for the employee, so both stay signed in.

---

## Guided tour

Start from fresh demo data and follow the steps in order: later steps rely on earlier ones.

### 1. A new customer joins

1. On the home page choose **Ouvrir un compte** and fill in the form. The customer must be an adult, and the password needs at least 12 characters.
2. You are signed in, but you cannot open a bank account yet: your identity must be checked first (KYC).
3. In a private window, sign in as `conseiller@bank.local`, open **Clients** and click **Valider**.
4. Back on the customer side, a notification appears without reloading the page, and you can open an account.
5. Copy the new IBAN. As the employee, open **Guichet** and make a deposit (**Dépôt**) to that IBAN.

Look at Mailpit (http://localhost:8025): each event was also sent by e-mail.

### 2. Fraud detection

Sign in as Bob, copy the IBAN of his checking account (**Compte courant**), then sign in as Alice and open **Virement**.

| Transfer from Alice to Bob | Result | Why |
|---|---|---|
| **€8,000** | Refused immediately | High amount + new beneficiary + account almost emptied = score 90 |
| **€6,000** | Under review, money reserved | High amount + new beneficiary = score 70 |
| **€50** | Executed immediately | No warning sign |

After the €6,000 transfer, Alice's balance has not moved but her available amount has dropped. Bob sees nothing yet.
As the employee, open **Contrôle de fraude**, then authorise it (**Autoriser**) or refuse it (**Refuser**).

Scoring: from 50 a human reviews the transfer, from 90 it is blocked. Other rules cover many transfers in a short time
(after 5 transfers in 10 minutes, the next one is reviewed) and an optional external scoring service. Transfers between
your own accounts are not checked for amount.

### 3. Loans

1. As Alice, open **Prêts**. Use **Simuler** to see the monthly payment, then send a request.
2. As the employee, open **Demandes de prêt** and click **Accorder**. The money is paid immediately.
3. As Alice, open **Échéancier** to see the repayment schedule, and **Régler la prochaine échéance** to pay an instalment early.

### 4. Cards

1. As Alice, open **Cartes** and create a card. The full number and CVV are shown **only once**: they are never stored.
2. Under **Simuler un paiement**, pay €450, then €100. The second payment is refused because of the €500 daily limit.
3. Raise the limit with **Plafond** (maximum €3,000) and try again.
4. **Suspendre** pauses the card and can be undone. **Opposition** blocks it for good.

### 5. Administration

Sign in as `admin@bank.local`.

- **Vue d'ensemble**: figures to act on, and activity over 14 days.
- **Clients > Comptes**: freeze an account (**Geler**). It can still receive money but can no longer spend it.
- **Comptabilité**: the trial balance, and the check that customer balances match the journal.
- **Utilisateurs**: create employees, disable access.
- **Journal d'audit**: every business event.

---

## Behind the scenes

These features have no button in the interface, but they are the core of the project.

### Using the API

**Swagger:** run `POST /api/v1/auth/login` with the body below, copy `accessToken`, click **Authorize** and paste it.
Tokens last 15 minutes.

```json
{ "email": "alice@bank.local", "password": "Password123!" }
```

**Postman:** import [`docs/postman_collection.json`](docs/postman_collection.json) and run the requests in order, starting
with all of folder 1. Tokens and identifiers are saved automatically.

### Paying twice is impossible (idempotency)

1. In Postman, run folder 1, then **Mes comptes**, and open **Virement de 25 €**.
2. In **Headers**, replace the value of `Idempotency-Key` (`{{$guid}}`) with `my-test-key-001`.
3. Send it **three times**. You get the same transaction `id` each time, and Alice is debited once.
4. Change the amount but keep the key: the API answers `422 IDEMPOTENCY_KEY_REUSED`.

### Stolen session detection

1. Log in through Swagger and keep the `refreshToken` (call it A).
2. Call `POST /api/v1/auth/refresh` with A: you receive a new token, B.
3. Call it again with A: `401`. Reusing an old token looks like theft, so the whole session is revoked: B no longer works either.

### Account lockout

Use a customer you created yourself, and enter a wrong password 5 times. Even the right password is then refused for
15 minutes. To unlock it immediately, run this in pgAdmin:

```sql
UPDATE users SET locked_until = NULL, failed_attempts = 0 WHERE email = 'your-customer@example.com';
```

### Role-based access

With Alice's token, call `GET /api/v1/admin/dashboard`: `403`. With the employee's token it works, but
`GET /api/v1/admin/ledger/trial-balance` still answers `403`, because it is reserved for administrators.

### Closing an account

Call `GET /api/v1/accounts` to find an account `id`, then `POST /api/v1/accounts/{id}/close`. It is accepted only if the
balance is zero and no loan is attached.

### An accounting journal nobody can alter

Every movement writes equal debits and credits, and PostgreSQL itself protects them. In pgAdmin, open
**Servers > Digital Bank > Databases > bank**, then **Tools > Query Tool**:

```sql
-- See double-entry accounting at work
SELECT e.reference, a.code, l.direction, l.amount
FROM journal_lines l
JOIN journal_entries e ON e.id = l.journal_entry_id
JOIN ledger_accounts a ON a.id = l.ledger_account_id
ORDER BY e.created_at DESC, l.direction DESC LIMIT 20;

-- Try to tamper with it: the database refuses
DELETE FROM journal_lines;
```

### Detecting a falsified balance

```sql
UPDATE accounts SET balance = balance + 1
WHERE id = (SELECT id FROM accounts WHERE status = 'ACTIVE' ORDER BY created_at LIMIT 1);
```

Reload **Comptabilité** as the administrator: the discrepancy is reported. Run the same query with `- 1` to repair it.

### Automatic loan collection

Instalments are collected every day at 6 a.m. (server time). To see it now:

1. Have at least one active loan, and stop the application.
2. Set the variable `BANK_LOAN_COLLECTION_CRON` to `0 * * * * *` so that the job runs every minute:
   - **Docker (option A):** add `BANK_LOAN_COLLECTION_CRON: "0 * * * * *"` under `environment:` in `compose.app.yaml`, then run the `up` command again.
   - **IntelliJ (option B):** **Run > Edit Configurations > Environment variables**.
3. Once the application is running, make the first instalments due, in pgAdmin:

   ```sql
   UPDATE loan_installments SET due_date = CURRENT_DATE - 1 WHERE number = 1 AND status = 'PENDING';
   ```

Within a minute the instalment is debited, or marked **Impayée** (overdue) if there is not enough money. Remove the
variable afterwards.

### Events flowing through Redis

Each event is saved in the same database transaction as the operation (outbox pattern), then published to Redis Streams.
Two independent consumers read it: one creates notifications, the other writes the audit log.

```bash
docker compose exec redis redis-cli XINFO GROUPS bank:events
docker compose exec redis redis-cli XREVRANGE bank:events + - COUNT 3
```

---

## Monitoring

```bash
docker compose -f compose.observability.yaml up -d
```

Use the application for a minute or two, then open:

| URL | What to look at |
|---|---|
| http://localhost:3000 | Grafana: **Dashboards > Digital Bank** |
| http://localhost:9090/targets | Prometheus: `digital-banking` should be **UP** |
| http://localhost:9090/alerts | Alert rules (accounting mismatch, errors, slowness) |

**Distributed traces** require option B with the **3 - Banque + monitoring** configuration. In Grafana, sign in with
`admin` / `admin`, then open **Explore**, choose **Tempo** and select **Search**.

---

## Kubernetes on your computer

Run two instances of the bank on the cluster built into Docker Desktop, using the Helm chart and the **production**
profile. You need [Helm](https://helm.sh/docs/intro/install/) and **Settings > Kubernetes > Enable Kubernetes** in Docker
Desktop (`kubeadm` type). Stop the application elsewhere first to free memory.

**1. Build the image**, from the root of the project:

```bash
kubectl config use-context docker-desktop
docker build -t digital-banking:local .
```

**2. Create the key that signs the tokens.** It is ignored by Git; never publish it.

```bash
# macOS, Linux or Git Bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt-private.pem
```

```powershell
# Windows PowerShell
docker run --rm -v "${PWD}:/w" alpine/openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /w/jwt-private.pem
```

**3. Create the secret** (sample values, for this trial only):

```bash
kubectl create namespace bank
kubectl -n bank create secret generic digital-bank --from-literal=DB_USERNAME=bank --from-literal=DB_PASSWORD=local-db-pass --from-literal=REDIS_PASSWORD=local-redis-pass --from-literal=CARD_HMAC_SECRET=local-card-secret-32-characters-min --from-literal=ADMIN_EMAIL=admin@bank.local --from-literal=ADMIN_PASSWORD='Password123!' --from-file=jwt-private.pem
```

**4. Install**, one command at a time:

```bash
kubectl -n bank apply -f deploy/local/dependencies.yaml
kubectl -n bank rollout status deployment/postgresql
kubectl -n bank rollout status deployment/redis-master
helm upgrade --install bank deploy/helm/digital-bank -n bank -f deploy/local/values.yaml
kubectl -n bank rollout status deployment/bank-digital-bank
```

Open **http://localhost:8088** and sign in with `admin@bank.local` / `Password123!`.

This database is separate and starts empty: Alice and Bob do not exist here. To get a customer with money: sign up
(**Ouvrir un compte**), approve the identity as the administrator (**Clients > Valider**), open an account as the
customer, then make a deposit to its IBAN (**Guichet > Dépôt**).

**5. Simulate a failure.** Run `kubectl -n bank get pods`, then delete one of the two `bank-digital-bank-...` pods:

```bash
kubectl -n bank delete pod NAME-OF-THE-POD
```

The other instance keeps serving requests while Kubernetes creates a replacement.

**Remove everything**, including this trial's data: `kubectl delete namespace bank`.

| Problem | Solution |
|---|---|
| `CreateContainerConfigError` | The secret is missing: redo step 3 |
| `ErrImageNeverPull` | The image is missing: redo step 1 |
| "Connexion au serveur interrompue" in the browser | Check the address: the port is `8088`, not `8080` or `4200` |

---

## Automated tests

JDK 21, Maven and a running Docker are required. Without Maven installed, use the **Maven > Lifecycle** panel in IntelliJ.

| Command | What it runs |
|---|---|
| `npm test` (in `frontend/`) | Angular unit tests (Vitest); only Node.js needed |
| `mvn test` | Unit tests (JUnit 5, Mockito); Docker not needed |
| `mvn verify` | Unit and integration tests on real PostgreSQL and Redis (Testcontainers, REST Assured, WireMock) |
| `mvn verify -Pe2e` | Unit and browser tests (Playwright); build the interface first |

The tests use temporary databases, so your data is not touched. Good places to start reading:

- [`TransferIT`](src/test/java/com/digitalbank/transaction/TransferIT.java): 20 simultaneous transfers, retries, access to someone else's account.
- [`ExternalScoringIT`](src/test/java/com/digitalbank/fraud/ExternalScoringIT.java): the external fraud service answers, fails or is too slow.
- [`LedgerDatabaseIT`](src/test/java/com/digitalbank/ledger/LedgerDatabaseIT.java): protections enforced by the database.

---

## Architecture

One application split into modules, rather than microservices: a transfer remains a single database transaction. It is
designed to run as several instances.

```
Angular ── REST + WebSocket ──> Spring Boot ──> PostgreSQL (accounts, journal, outbox)
                                     │  ▲
                                     ▼  │
                                Redis Streams ──> notifications, e-mails, audit log
```

| Module | Role | Migration |
|---|---|---|
| `common`, `event`, `audit` | Idempotency, outbox, audit log | V1 |
| `auth` | Sign-up, JWT, refresh token rotation, roles | V2 |
| `customer` | Profile and identity check | V3 |
| `account` | Accounts, IBAN, freezing, closing | V4 |
| `ledger` | Double-entry accounting, reconciliation | V5 |
| `transaction` | Deposits, withdrawals, transfers | V6 |
| `fraud` | Rules, external score, manual review | V7 |
| `loan` | Simulation, approval, schedule, collection | V8 |
| `card` | Cards, limits, payments | V9 |
| `notification` | In-app notifications, WebSocket, e-mail | V10 |
| `dashboard` | Administration figures | - |

Each module follows the same layout: `enums`, `entity`, `repository`, `dto`, `mapper`, `exception`, `validator`,
`service`, `controller`.

The Angular application lives in [`frontend/`](frontend): `core` (session, HTTP interceptor, guards, notifications),
`shared` (reusable components), `auth`, `customer` and `admin`. Its build is written to `src/main/resources/static`
(ignored by Git), so Spring Boot serves the interface and the API from a single address.

**Main design decisions**

- **Concurrency:** accounts are locked (`SELECT ... FOR UPDATE`) in a fixed order, which prevents double spending and deadlocks.
- **Events:** delivered at least once. Consumers ignore duplicates, retry failures and set aside messages that keep failing.
- **Secrets:** passwords are hashed with BCrypt, refresh tokens are stored as hashes, and card numbers and CVVs are never stored.
- **Interface:** standalone components, signals, lazy-loaded pages. The access token is renewed automatically, and a retried payment reuses the same idempotency key.
- **Production profile:** no default secrets, Swagger disabled, metrics on a separate port.

**CI/CD:** each push to `main` runs all tests, checks the Helm chart and publishes a Docker image to GitHub Container
Registry. A `v*` tag deploys to your own online cluster once it is configured: see
[`docs/DEPLOIEMENT.md`](docs/DEPLOIEMENT.md) (in French).

---

## Troubleshooting

| Problem | Solution |
|---|---|
| `Unable to start docker compose` or cannot connect to the Docker daemon | Start Docker and wait until it is ready |
| `address already in use` / `port is already allocated` | Another program uses the port. In the Compose file, change the host port, for example `127.0.0.1:5051:80` instead of `127.0.0.1:5050:80` |
| Port 8080 is already used | Stop the other instance, for example with `docker rm -f digital-banking-app-1` |
| `depends on undefined service "postgres"` | `compose.app.yaml` cannot run alone: use both `-f` options as shown in option A |
| `No Docker Compose file found` | Open the folder that directly contains `pom.xml` |
| `No JDK for module` | In IntelliJ: **File > Project Structure > Project > SDK**, choose 21 |
| Port 8080 answers but the page is missing | The interface has not been built: run `npm ci` and `npm run build` in `frontend/`, then restart |
| `cannot find symbol getXxx()` | Enable annotation processing, then **Build > Rebuild Project** |
| Signed out after a restart | Expected in development: the signing key is regenerated at each start |
| `Migration checksum mismatch` | An applied migration was changed. Reset the data (see [Stop or reset](#stop-or-reset)) |

**Using your own PostgreSQL instead of Docker's:** create a `bank` user (password `bank`) and a `bank` database that it
owns, on port 5432. Run `docker compose up -d redis mailpit`, set the environment variable `REDIS_PORT=6380`, and start
**2 - Banque (PostgreSQL local)**.

---

## Known limits

- Payment networks (SEPA, SWIFT, card schemes) are simulated; transfers only work between accounts of this bank.
- The identity check is a manual approval: no document is uploaded.
- There is no currency conversion, two-factor authentication or password reset.
- The passwords in this repository are for local use only. Never reuse them online.
