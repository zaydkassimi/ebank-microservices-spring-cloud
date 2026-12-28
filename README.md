# E-Bank — Microservices Architecture

Distributed banking application built with **Spring Boot 3.4.2**, **Spring Cloud 2024.0.0**, **Spring AI 1.0.0** and **MCP**, orchestrated through Eureka, OpenFeign, Resilience4j and Spring Cloud Gateway — with an AI agent exposed over REST, **Telegram** and **Discord**.

---

## Architecture

| Service | Module | Port | Role |
| :--- | :--- | :---: | :--- |
| **Discovery** | `discovery-service` | `8761` | Netflix Eureka server — service registry |
| **Customer** | `customer-service` | `8056` | Customers CRUD (JPA + H2) · MCP server |
| **E-Bank** | `ebank-service` | `8053` | Bank accounts · OpenFeign → customer-service · Circuit Breaker · MCP server |
| **Gateway** | `gateway-service` | `8888` | Reactive API Gateway with Eureka-based routing |
| **Bot** | `ebank-bot` | `8058` | Spring AI agent over MCP → REST + Telegram + Discord |
| **Operation** | `operation-service` | `8086` | Debit, credit, transfer, history · OpenFeign → ebank-service |
| **Credit** | `credit-service` | `8087` | Credit requests, monthly payment, Spring Batch report, Kafka events |
| **Analytics** | `analytics-service` | `8088` | Kafka credit-events consumer, indicators REST endpoint |
| **Keycloak** | Docker | `8080` | OAuth2 / OIDC authorization server, realm `ebank-realm` |

### Architecture diagram

```mermaid
flowchart LR
    Client[Client / Postman] --> GW[gateway-service :8888]
    GW -->|JWT validation| KC[Keycloak :8080<br/>realm ebank-realm<br/>CLIENT AGENT ADMIN]
    GW --> CU[customer-service :8056]
    GW --> EB[ebank-service :8053]
    GW --> OP[operation-service :8086]
    GW --> CR[credit-service :8087]
    GW --> AN[analytics-service :8088]
    EB -->|OpenFeign| CU
    OP -->|OpenFeign| EB
    CR -->|OpenFeign| CU
    CR -->|OpenFeign| EB
    CR -->|credit-events| KF[Kafka :9092]
    KF --> AN
    CR --> BT[Spring Batch<br/>credit-report.csv]
    BOT[ebank-bot :8058<br/>Spring AI + MCP] --> CU
    BOT --> EB
    EU[discovery-service :8761<br/>Eureka] -.-> CU
    EU -.-> EB
    EU -.-> OP
    EU -.-> CR
    EU -.-> AN
    EU -.-> GW
    PR[Prometheus :9090] -->|scrape /actuator/prometheus| GW
    PR --> CR
    PR --> EB
    GR[Grafana :3000] --> PR
```

**Stack:** Java 17 · Spring Boot · Spring Cloud (Eureka, OpenFeign, Gateway, Resilience4j) · Spring AI + MCP · Spring Data JPA / H2 · SpringDoc Swagger · Telegram Bots · JDA (Discord) · Maven

---

## Getting Started

**Startup order** (the bot performs its MCP handshake at boot, so the APIs must be up first):

```
1. discovery-service :8761
2. customer-service  :8056
3. ebank-service     :8053
4. gateway-service   :8888
5. ebank-bot         :8058   →  mvn -B -Dmaven.test.skip=true spring-boot:run
```

**Environment variables** (placeholders only in the repo — no secret is committed):

| Variable | Used for |
| :--- | :--- |
| `OPENAI_API_KEY` | LLM key for the Spring AI agent |
| `TELEGRAM_BOT_TOKEN` | Telegram bot (@zayd_ebank_tp_bot) |
| `DISCORD_BOT_TOKEN` | Discord bot (JDA) |

The agent runs on **Groq** (free, OpenAI-compatible) with the `qwen/qwen3.8-27b` model — any OpenAI-compatible endpoint can be used by changing `spring.ai.openai.base-url`.

**Key URLs**

- Eureka dashboard → `http://localhost:8761`
- Gateway → `http://localhost:8888/customer-service/customers` · `http://localhost:8888/ebank-service/accounts`
- Swagger UI → `http://localhost:8056/swagger-ui/index.html` · `http://localhost:8053/swagger-ui/index.html`
- AI agent → `http://localhost:8058/chat?query=...`

---

## Verified Test Results

Full end-to-end session: **5/5 services UP on Eureka, 0 error in logs.**

| Area | Checks performed | Result |
| :--- | :--- | :---: |
| **Service discovery** | 5 services started in order and registered in Eureka | ✅ |
| **REST APIs** | `GET`/`POST` on customers & accounts, Swagger UI on both services | ✅ |
| **OpenFeign** | All 16 accounts returned enriched with their `customer` object | ✅ |
| **Circuit Breaker** | customer-service stopped → graceful `"Not Available"` fallback (HTTP 200) → auto-recovery on restart | ✅ |
| **API Gateway** | Both routes → 200, unknown route → 404 | ✅ |
| **MCP** | SSE handshake with both servers, **6 tools** listed, 4 tools executed with real data | ✅ |
| **AI Agent `/chat`** | Answers built from live data, including cross-service questions | ✅ |
| **Telegram** | Bot connected, replied to real messages | ✅ |
| **Discord** | JDA logged in, bot replied in `#ebank-tp` | ✅ |

---

## Screenshots

All captures are in [`docs/screenshots/`](docs/screenshots/). Each one is explained, then shown.

**01 — Eureka dashboard:** all 5 services registered and UP in the registry.

![Eureka — 5 services UP](docs/screenshots/01-eureka-5-services.png)

**02 — Swagger UI on customer-service (`:8056`):** generated API docs for the customers endpoints.

![Swagger customer-service](docs/screenshots/02-swagger-customer-8056.png)

**03 — Swagger UI on ebank-service (`:8053`):** generated API docs for the bank accounts endpoints.

![Swagger ebank-service](docs/screenshots/03-swagger-ebank-8053.png)

**04 — Feign enrichment:** `/accounts` returns each account carrying its `customer` object (name, email) fetched live from customer-service.

![Feign enrichment](docs/screenshots/04-feign-enriched.png)

**05 — Circuit Breaker fallback:** with customer-service stopped, the same endpoint answers HTTP 200 with `"Not Available"` instead of crashing.

![Circuit Breaker fallback](docs/screenshots/05-circuit-breaker-fallback.png)

**06 — Gateway routing:** requests proxied through `:8888` return 200, while an unknown route is rejected with 404.

![Gateway routing](docs/screenshots/06-gateway-routes.png)

**07 — MCP tools:** SSE handshake with both MCP servers and the 6 exposed tools with their real results.

![MCP tools](docs/screenshots/07-mcp-tools.png)

**08 — AI agent response:** `GET /chat` answering a question with data pulled live from the microservices.

![AI agent response](docs/screenshots/08-chat-response.png)

**09 — Telegram conversation:** live chat — user question → bot answer built from customers and accounts data.

![Telegram conversation](docs/screenshots/09-telegram-reply.png)

**10 — Discord conversation:** the `#ebank-tp` channel with the bot's live answer.

![Discord conversation](docs/screenshots/10-discord-reply.png)

**11 — Eureka after the new features:** the registry now shows the 5 services including `OPERATION-SERVICE`, all UP.

![Eureka — 5 services UP with operation-service](docs/screenshots/11-eureka-5-services-up.png)

**12 — Keycloak realm `ebank-realm`:** the admin console lists both users, `admin1` and `user1`.

![Keycloak realm users](docs/screenshots/12-keycloak-realm-users.png)

**13 — Swagger UI on operation-service (`:8086`):** the 5 generated endpoints — debit, credit, transfer and history.

![Swagger operation-service](docs/screenshots/13-swagger-operation-service.png)

**14 — Security, no token:** `GET /ebank-service/accounts` through the gateway without a JWT is rejected with **401 Unauthorized**.

![401 without token](docs/screenshots/14-401-no-token.png)

**15 — Security, token user1:** the password grant against `ebank-realm` returns **HTTP 200** with a valid `access_token` (role `USER`).

![Token user1](docs/screenshots/15-token-user1.png)

**16 — Security, with token:** the very same request with `Authorization: Bearer <token>` returns **HTTP 200** and the 15 accounts enriched with their customer.

![Accounts with token](docs/screenshots/16-accounts-with-token.png)

**17 — Operations history:** the account history records the `DEBIT` 100, `CREDIT` 500 and `TRANSFER` 200 — balances really moved (14579.38 → 14779.38 and 5488.81 → 5688.81).

![Operations history](docs/screenshots/17-operations-history.png)


---

## Suite du projet (Parties I, II et III)

### Partie I — Communication synchrone OpenFeign

- `BankAccount` carries `customerId` (Long), enriched at read time with the customer fetched from customer-service.
- DTOs in `ebank-service/.../dto` : `AccountRequestDTO`, `AccountResponseDTO` (with `customerId` and `customer`), `CustomerResponseDTO` (`id`, `name`, `email`).
- `AccountMapper` converts between entity and DTOs (`fromAccount`, `fromAccountRequestDTO`).
- `feign/CustomerRestClient` : `@FeignClient(name = "CUSTOMER-SERVICE")`, `GET /customers/{id}`, protected by Resilience4j Circuit Breaker with the `getDefaultCustomer` fallback ("Not Available").
- `AccountService` / `AccountServiceImpl` : `getAccountById` enriches the account with its customer via Feign. New endpoints `PUT /accounts/{id}/debit?amount=` and `PUT /accounts/{id}/credit?amount=` update the balance (insufficient balance is rejected).

### Partie II — operation-service (port 8086)

New micro-service `operation-service` (Spring Web, Spring Data JPA, H2 `operation-db`, Lombok, Eureka client, OpenFeign, Actuator, SpringDoc), registered in Eureka as `OPERATION-SERVICE`.

- Entities : `OperationType` (`DEBIT`, `CREDIT`, `TRANSFER`), `TransactionOperation` (`id`, `operationDate`, `amount`, `description`, `type`, `accountId`, `destinationAccountId`). Account ids are String UUIDs, as in the existing ebank-service.
- DTOs : `TransferRequest`, `DebitRequest`, `CreditRequest`, `OperationResponseDTO`, local `AccountResponseDTO`.
- `TransactionOperationRepository extends JpaRepository<TransactionOperation, Long>` with `findByAccountId`.
- `feign/AccountRestClient` : `@FeignClient(name = "EBANK-SERVICE")` with `GET /accounts/{id}`, `PUT /accounts/{id}/debit`, `PUT /accounts/{id}/credit`.
- `OperationService` / `OperationServiceImpl` : debit and transfer check the balance first (`Insufficient balance`), then update the real balances through Feign and save the operation.
- REST endpoints :

| Method | Endpoint | Role |
| :--- | :--- | :--- |
| POST | `/operations/debit/{accountId}?amount=&description=` | Debit an account |
| POST | `/operations/credit/{accountId}?amount=&description=` | Credit an account |
| POST | `/operations/transfer/{clientId}` | Transfer between two accounts (JSON `TransferRequest`) |
| GET | `/operations/account/{accountId}` | History of an account |
| GET | `/operations/{id}` | One operation |

### Partie III — Sécurité Keycloak (OAuth2 / OIDC / JWT)

- Keycloak 23.0.1 in Docker, realm `ebank-realm`, client `ebank-client`, roles `USER` and `ADMIN`, users `user1` (USER) and `admin1` (ADMIN), password `1234`. The realm is imported automatically from `keycloak/ebank-realm.json` :

```bash
docker compose up -d
# equivalent to the course command:
# docker run -p 8080:8080 -e KEYCLOAK_ADMIN=admin -e KEYCLOAK_ADMIN_PASSWORD=admin quay.io/keycloak/keycloak:23.0.1 start-dev
```

- customer-service, ebank-service, operation-service and gateway-service are OAuth2 resource servers : `spring-boot-starter-security` + `spring-boot-starter-oauth2-resource-server`, `issuer-uri=http://localhost:8080/realms/ebank-realm`.
- `SecurityConfig` in each service : CSRF disabled, stateless sessions, every request authenticated, JWT validated against Keycloak. Swagger, H2 console, health and the MCP endpoints used by ebank-bot stay open.
- `JwtAuthConverter` converts Keycloak realm roles (`realm_access.roles`) into Spring authorities prefixed with `ROLE_`.
- `FeignInterceptor` forwards the caller's JWT on inter-service Feign calls, so the token follows the request from service to service.

### Test de la Suite

```bash
# 1. Keycloak
docker compose up -d
# 2. Services, in order: discovery 8761, customer 8056, ebank 8053, operation 8086, gateway 8888, bot 8058

# 3. Get a JWT (Postman or curl)
curl -X POST http://localhost:8080/realms/ebank-realm/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ebank-client -d username=user1 -d password=1234

# 4. Without token: 401. With token: 200.
curl http://localhost:8888/ebank-service/accounts
curl -H "Authorization: Bearer <token>" http://localhost:8888/ebank-service/accounts

# 5. Debit, credit, transfer, history (Swagger UI on http://localhost:8086/swagger-ui/index.html)
curl -X POST -H "Authorization: Bearer <token>" "http://localhost:8086/operations/debit/<accountId>?amount=100&description=Retrait"
curl -X POST -H "Authorization: Bearer <token>" "http://localhost:8086/operations/credit/<accountId>?amount=500&description=Depot"
curl -X POST -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  http://localhost:8086/operations/transfer/user1 \
  -d '{"sourceAccountId":"<id1>","destinationAccountId":"<id2>","amount":200,"description":"Virement"}'
curl -H "Authorization: Bearer <token>" http://localhost:8086/operations/account/<accountId>
```

## Suite du projet V3

The V3 statement adds a credit microservice, Keycloak roles CLIENT, AGENT and ADMIN, observability with Prometheus and Grafana, a Spring Batch report, and a Kafka analytics service. The V2 operation-service is kept.

### Partie 1, credit-service, port 8087

`credit-service` manages the life cycle of a credit request: PENDING, then APPROVED or REJECTED by an AGENT or an ADMIN. It verifies the customer through customer-service and the account through ebank-service with OpenFeign, and checks that the account belongs to the customer. Business rules are documented in code: amount between 1 and 500000, duration between 6 and 84 months, interest rate between 0 and 20 percent, and approval is refused when the monthly payment exceeds 40 percent of the monthly income. The monthly payment uses the standard amortization formula. Every creation and every status change publishes a Kafka event on the `credit-events` topic. Endpoints: `POST /credits`, `GET /credits`, `GET /credits/{id}`, `GET /credits/customer/{customerId}`, `PUT /credits/{id}/approve`, `PUT /credits/{id}/reject`. Swagger UI: http://localhost:8087/swagger-ui/index.html. Through the gateway: http://localhost:8888/credit-service/credits.

### Partie 2, Keycloak roles CLIENT, AGENT, ADMIN

The imported realm `ebank-realm` now contains the roles CLIENT, AGENT, ADMIN, plus USER kept from V2. Test users, password 1234: `client1` with CLIENT, `agent1` with AGENT, `admin1` with ADMIN, `user1` with USER and CLIENT. Sensitive endpoints are protected with OAuth2 and JWT, the gateway validates tokens, and credit approval requires AGENT or ADMIN with `@PreAuthorize`. The realm export is `keycloak/ebank-realm.json`, imported automatically by Docker Compose.

### Partie 3, observability

Gateway, credit-service, ebank-service, customer-service, operation-service and analytics-service expose Spring Boot Actuator and Micrometer metrics at `/actuator/prometheus`. Prometheus runs on http://localhost:9090 with the scrape configuration in `observability/prometheus.yml`. Grafana runs on http://localhost:3000, admin and admin, with a provisioned Prometheus datasource and the E-Bank dashboard in `observability/grafana/dashboards/ebank-dashboard.json`: requests, errors, latency and JVM memory.

### Partie 4, Spring Batch report

Inside credit-service, the Spring Batch job `creditReportJob` reads all credit requests and writes an aggregated report to `report/credit-report.csv`: total requests, requests by status, total amount and acceptance rate. The job is restartable and logs its execution. Run it with `POST /batch/credit-report` as AGENT or ADMIN, then read it with `GET /batch/credit-report`.

### Partie 5, analytics-service, port 8088

`analytics-service` consumes the Kafka topic `credit-events` with a dedicated consumer group and earliest offset reset, so it recovers after restart. It counts events by type, credit requests by status and creations by day, with consumption errors logged. Indicators are exposed at `GET /analytics/summary`, through the gateway at http://localhost:8888/analytics-service/analytics/summary.

### Partie 6, demonstration

A complete Postman collection is provided in `postman/ebank-suite-v3.postman_collection.json`: Keycloak token, accounts, credit creation, approval, batch run and report, analytics summary, debit operation. Demo scenario: start Docker Compose, start discovery, customer, ebank, operation, credit, analytics, gateway, then get a token as client1, create a credit request, approve it as agent1, run the batch, check Grafana, and read the analytics summary.

### Partie 7, extension

The chosen extension is the AI assistant from Partie 2 of the project: ebank-bot with Spring AI and MCP tools, reachable by REST, Telegram and Discord. Live test of the assistant through the gateway-free REST endpoint: the question about client 1 is answered by the model after it calls the MCP tools exposed by customer-service and ebank-service, so the answer comes from the real accounts and not from a hardcoded sentence.

![E-Bank AI assistant answering through MCP tools](docs/screenshots/27-bot-chat-mcp.png)

*Chat IA de ebank-bot : question et réponse HTTP 200 construites à partir des vrais comptes via les outils MCP.*

### V3 startup order

1. `docker compose up -d` for Keycloak 8080, Zookeeper 2181, Kafka 9092, Prometheus 9090 and Grafana 3000.
2. discovery-service 8761, customer-service 8056, ebank-service 8053, operation-service 8086, credit-service 8087, analytics-service 8088, gateway-service 8888, ebank-bot 8058.


### Short report: choices, difficulties, limits

**Choices.** The V2 operation-service is kept and the V3 credit-service is added next to it, because account operations and credit requests are two different business domains. Credit approval rules are simple and documented in code: amount 1 to 500000, duration 6 to 84 months, rate 0 to 20 percent, monthly payment at most 40 percent of monthly income. Analytics is a separate Kafka consumer instead of queries inside credit-service, so indicators never slow down credit creation. The demonstration uses a complete Postman collection, which the statement allows instead of a frontend. The chosen extension is the AI assistant, ebank-bot with Spring AI and MCP.

**Difficulties.** Two real incidents during the live test on 28 December 2026. First, the Keycloak container created for V2 ignored the realm reimport, so the new client1 and agent1 users did not exist and tokens failed with invalid_grant; recreating only the Keycloak container forced a fresh realm import. Second, the PC went to sleep for 19 minutes during the test and the in-memory H2 databases were destroyed, so ebank-service answered 500 with Table BANK_ACCOUNT not found; restarting the five data services recreated the schemas and reseeded the data. Both fixes touched no code.

**Limits.** H2 in-memory databases lose their data on restart or sleep, a real deployment would use PostgreSQL per service. Analytics counters live in memory and reset on restart, even though Kafka offset recovery replays from earliest. Structured logs with a correlation request id are not implemented. The bot needs its API keys in environment variables, so it was not part of the V3 live test run. Swagger, H2 console, health and MCP endpoints stay open for the classroom demo while business endpoints require a JWT.

## Captures Suite V3 (testees en direct)

All V3 captures are in [`docs/screenshots/`](docs/screenshots/), taken live during the full test run. Each one is explained, then shown.

**18 — Eureka with the V3 services:** the registry lists all 7 services — CUSTOMER, EBANK, OPERATION, CREDIT, ANALYTICS, GATEWAY and DISCOVERY — every instance UP.

![Eureka — 7 services V3 UP](docs/screenshots/18-eureka-v3-services.png)

*Eureka registry after the V3 startup: 7 instances UP, including the new CREDIT-SERVICE and ANALYTICS-SERVICE.*

**19 — Keycloak realm roles:** the `ebank-realm` roles page showing CLIENT, AGENT and ADMIN next to the USER role kept from V2.

![Keycloak roles CLIENT, AGENT, ADMIN](docs/screenshots/19-keycloak-roles-client-agent-admin.png)

*Realm roles in Keycloak: CLIENT, AGENT and ADMIN protect the V3 endpoints.*

**20 — Swagger UI on credit-service (`:8087`):** generated API docs for the credit endpoints, including `PUT /credits/{id}/approve` and `PUT /credits/{id}/reject`.

![Swagger credit-service](docs/screenshots/20-swagger-credit-service.png)

*Swagger UI of credit-service with the approve and reject operations.*

**21 — Credit created as PENDING:** `POST /credit-service/credits` with token `client1` answers HTTP 200 with `status: PENDING` and the calculated `monthlyPayment` of 2204.78 for 50000 over 24 months at 5.5 percent.

![Credit created PENDING](docs/screenshots/21-credit-created-pending.png)

*Credit request #1 created by client1: PENDING with the amortization monthly payment.*

**22 — Credit approved by agent1:** `PUT /credit-service/credits/1/approve` with token `agent1` answers HTTP 200 with `status: APPROVED`; the same call with token `client1` was refused with HTTP 403.

![Credit approved by agent1](docs/screenshots/22-credit-approved-agent.png)

*Approval by agent1 changes the status to APPROVED, while client1 gets 403.*

**23 — Spring Batch report:** `POST /batch/credit-report` runs the job (COMPLETED), then `GET /batch/credit-report` returns the CSV with total requests, statuses, total amount and acceptance rate.

![Spring Batch credit report](docs/screenshots/23-batch-report.png)

*CSV report produced by the Spring Batch job: 1 request, APPROVED, 50000, 100 percent acceptance.*

**24 — Analytics summary:** `GET /analytics-service/analytics/summary` answers HTTP 200 with the Kafka events consumed — CREDIT_CREATED and CREDIT_APPROVED for the day, by status and by day.

![Analytics summary](docs/screenshots/24-analytics-summary.png)

*analytics-service aggregates the credit-events Kafka topic into the summary.*

**25 — Prometheus targets:** the Prometheus target page shows every scrape endpoint health `up`, including the gateway on 8888, credit on 8087 and ebank on 8053.

![Prometheus targets UP](docs/screenshots/25-prometheus-targets.png)

*Prometheus scrapes all 6 Actuator endpoints, every target health UP.*

**26 — Grafana dashboard E-Bank:** the provisioned dashboard on `:3000` with its four panels — HTTP requests per second, HTTP errors per second, JVM memory used and request latency average.

![Grafana E-Bank dashboard](docs/screenshots/26-grafana-dashboard.png)

*Grafana dashboard E-Bank Microservices: requests, errors, latency and memory.*
