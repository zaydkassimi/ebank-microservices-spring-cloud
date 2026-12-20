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
| **Keycloak** | Docker | `8080` | OAuth2 / OIDC authorization server, realm `ebank-realm` |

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

All captures are in [`docs/screenshots/`](docs/screenshots/).

| # | Capture | What it shows |
| :-: | :--- | :--- |
| 01 | **Eureka dashboard** | All 5 services registered and UP in the registry |
| 02 | **Swagger — customer-service** | Generated API docs for the customers endpoints |
| 03 | **Swagger — ebank-service** | Generated API docs for the bank accounts endpoints |
| 04 | **Feign enrichment** | `/accounts` response where each account carries its customer (name, email) fetched via Feign |
| 05 | **Circuit Breaker fallback** | Same endpoint returning HTTP 200 with `"Not Available"` while customer-service is down |
| 06 | **Gateway routing** | Requests proxied through `:8888` (200) and unknown route rejected (404) |
| 07 | **MCP tools** | Handshake with both MCP servers and the 6 exposed tools with their results |
| 08 | **AI agent response** | `GET /chat` answering with real data from the microservices |
| 09 | **Telegram conversation** | Live chat: user question → bot answer with customers and accounts data |
| 10 | **Discord conversation** | `#ebank-tp` channel with the bot's live answer |

![Eureka — 5 services UP](docs/screenshots/01-eureka-5-services.png)
![Swagger customer-service](docs/screenshots/02-swagger-customer-8056.png)
![Swagger ebank-service](docs/screenshots/03-swagger-ebank-8053.png)
![Feign enrichment](docs/screenshots/04-feign-enriched.png)
![Circuit Breaker fallback](docs/screenshots/05-circuit-breaker-fallback.png)
![Gateway routing](docs/screenshots/06-gateway-routes.png)
![MCP tools](docs/screenshots/07-mcp-tools.png)
![AI agent response](docs/screenshots/08-chat-response.png)
![Telegram conversation](docs/screenshots/09-telegram-reply.png)
![Discord conversation](docs/screenshots/10-discord-reply.png)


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
