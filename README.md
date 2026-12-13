# E-Bank Microservices Architecture (Spring Boot, Spring Cloud & Spring AI)

Distributed microservices application built with **Spring Boot 3.4.2**, **Spring Cloud 2024.0.0**, **Spring AI 1.0.0**, **Model Context Protocol (MCP)**, and **Java 17**.

---

## Architecture Overview

| Service | Module | Port | Description |
| :--- | :--- | :---: | :--- |
| **Discovery Service** | `discovery-service` | `8761` | Netflix Eureka Server for service registration and discovery |
| **Customer Service** | `customer-service` | `8056` | Manages customer entities using Spring Data JPA & in-memory H2 database, and exposes tools via `customer-mcp-server` |
| **E-Bank Service** | `ebank-service` | `8053` | Manages bank accounts, communicates with `customer-service` via **OpenFeign** with **Resilience4j** fault tolerance, and exposes tools via `ebank-mcp-server` |
| **Gateway Service** | `gateway-service` | `8888` | Reactive Spring Cloud Gateway with dynamic Eureka route discovery |
| **E-Bank Bot** | `ebank-bot` | `8058` | Spring AI chatbot agent connected via MCP to `customer-service` and `ebank-service`, exposed over REST, Telegram, and Discord |

---

## Tech Stack

- **Java 17** & **Spring Boot 3.4.2**
- **Spring Cloud** (Netflix Eureka, OpenFeign, Spring Cloud Gateway, Circuit Breaker)
- **Spring AI** & **Model Context Protocol (MCP)** (`spring-ai-starter-mcp-client`, `spring-ai-starter-model-openai`)
- **Resilience4j** (`@CircuitBreaker` with graceful fallback responses)
- **Telegram Bots Longpolling Starter** (`8.3.0`) & **JDA (Java Discord API)** (`5.3.0`)
- **Spring Data JPA** & **H2 Database**
- **SpringDoc OpenAPI (Swagger UI)**
- **Lombok** & **Maven**

---

## Configuration & Environment Variables

Sensitive keys and tokens are externalized via placeholders in `ebank-bot/src/main/resources/application.properties` — **no secret is ever committed**:

| Variable | Placeholder | Purpose |
| :--- | :--- | :--- |
| `OPENAI_API_KEY` | `YOUR_OPENAI_API_KEY` | LLM key used by the Spring AI agent |
| `TELEGRAM_BOT_TOKEN` | `YOUR_TELEGRAM_BOT_TOKEN` | Telegram Bot API token |
| `DISCORD_BOT_TOKEN` | `YOUR_DISCORD_BOT_TOKEN` | Discord bot token (JDA) |

### LLM provider (Groq — free, OpenAI-compatible)

The agent runs on **Groq** instead of OpenAI (same `/chat/completions` protocol, no credit card required):

```properties
spring.ai.openai.api-key=${OPENAI_API_KEY:YOUR_OPENAI_API_KEY}
spring.ai.openai.base-url=https://api.groq.com/openai      # Spring AI appends /v1 itself
spring.ai.openai.chat.options.model=qwen/qwen3.8-27b
```

> Any OpenAI-compatible endpoint works: revert `base-url` to the default and set `OPENAI_API_KEY` to use OpenAI directly.

### Run the bot (tests must be skipped)

`ebank-bot` has no `spring-boot-starter-test` dependency, so its test class does not compile. Launch it with:

```powershell
mvn -B -Dmaven.test.skip=true spring-boot:run   # in ebank-bot/
```

---

## Startup Order

1. **`DiscoveryServiceApplication`** (`8761`) — Wait until the Eureka dashboard is accessible at `http://localhost:8761`
2. **`CustomerServiceApplication`** (`8056`) — Seeds initial customer records (`Mohamed`, `Iman`, `Yassin`) and exposes MCP tools (`customer-mcp-server`)
3. **`EbankServiceApplication`** (`8053`) — Seeds bank accounts linked to customer IDs via `CustomerRestClient` and exposes MCP tools (`ebank-mcp-server`)
4. **`GatewayServiceApplication`** (`8888`) — Enables dynamic routing to registered services
5. **`EbankBotApplication`** (`8058`) — Registers with Eureka (`EBANK-BOT`), connects to MCP servers (`8056` and `8053`), and starts REST, Telegram, and Discord interfaces

> ⚠️ **Order matters:** `ebank-bot` performs its MCP SSE handshake **at startup**. If `customer-service`/`ebank-service` are not yet up, the bot fails with `McpError: Failed to wait for the message endpoint` — always start the two API services **before** the bot.

---

## Key Endpoints & Interfaces

### Eureka Dashboard
- `http://localhost:8761`

### API Gateway Routes
- **Get all customers:** `GET http://localhost:8888/customer-service/customers`
- **Get customer by ID:** `GET http://localhost:8888/customer-service/customers/{id}`
- **Get all bank accounts (with customer details):** `GET http://localhost:8888/ebank-service/accounts`
- **Get bank account by ID:** `GET http://localhost:8888/ebank-service/accounts/{id}`

### E-Bank Bot & Swagger UI Documentation
- **E-Bank Bot Swagger UI:** `http://localhost:8058/swagger-ui/index.html`
- **Customer Service Swagger UI:** `http://localhost:8056/swagger-ui/index.html`
- **E-Bank Service Swagger UI:** `http://localhost:8053/swagger-ui/index.html`
- **Messaging Channels:** REST endpoint (`EBankChatbotController`), Telegram bot, and Discord bot (`Message Content Intent` enabled in Discord Developer Portal)

---

## Fault Tolerance (Resilience4j)

`CustomerRestClient` in `ebank-service` is protected with `@CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")`. If `customer-service` becomes unavailable, `ebank-service` returns account data gracefully with `"Not Available"` customer placeholders instead of failing, and automatically recovers once `customer-service` is back online.

---

## End-to-End Test Results

Full test session — all 5 services running, Eureka **5/5 UP**, **0 error** in service logs.

### Part 1 — Backend

| # | Service | Endpoint / Test | Result |
| :-: | :--- | :--- | :---: |
| 1 | discovery-service | Startup `:8761` + Eureka dashboard | ✅ OK |
| 2 | discovery-service | `GET /eureka/apps` → **5/5 instances UP** | ✅ OK |
| 3 | customer-service | Startup `:8056` + Eureka registration | ✅ OK |
| 4 | ebank-service | Startup `:8053` + Eureka registration | ✅ OK |
| 5 | gateway-service | Startup `:8888` + Eureka registration | ✅ OK |
| 6 | ebank-bot | Startup `:8058` + Eureka registration | ✅ OK |
| 7 | customer-service | Swagger UI → `GET /customers`, `GET /customers/{id}`, `POST /customers` | ✅ OK |
| 8 | ebank-service | Swagger UI → `GET /accounts`, `GET /accounts/{id}`, `POST /accounts` | ✅ OK |
| 9 | customer-service | `GET /customers` → JSON list · `POST /customers` → created | ✅ OK |
| 10 | customer-service | `GET /customers/999` → **HTTP 500 (should be 404)** | ❌ ÉCHEC* |
| 11 | ebank-service | `GET /accounts` → 16 accounts · `POST /accounts` → server-generated id | ✅ OK |
| 12 | ebank-service | `GET /accounts/not-a-uuid` → **HTTP 500 (should be 400)** | ❌ ÉCHEC* |
| 13 | ebank-service | `PUT` / `DELETE` → **405, not implemented in this TP** | ✅ constat |
| 14 | ebank-service (Feign) | `GET :8053/accounts` → **16/16 enriched with `customer`** | ✅ OK |
| 15 | ebank-service (CB) | Stop customer-service → `GET :8053/accounts` → **HTTP 200 + `"Not Available"`** | ✅ OK |
| 16 | ebank-service (CB) | Restart customer-service → real names return (recovery) | ✅ OK |
| 17 | gateway-service | `GET :8888/customer-service/customers` & `/ebank-service/accounts` → **200** | ✅ OK |
| 18 | gateway-service | Unknown route → **404** | ✅ OK |
| 19 | gateway-service | ebank-service down → **500** (no gateway-level fallback) | ✅ constat |

\* *Behavioural gaps of the provided code, not regressions — noted for the report.*

### Part 2 — AI Agent, MCP & Bots

| # | Service | Endpoint / Test | Result |
| :-: | :--- | :--- | :---: |
| 20 | ebank-bot (MCP) | SSE handshake on `:8056` + `:8053` → **6 tools listed** (3+3) | ✅ OK |
| 21 | ebank-bot (MCP) | 4 read tools executed → real data from both services | ✅ OK |
| 22 | ebank-bot (MCP) | Stateless `GET /mcp` → 404 (SSE transport only) | ✅ constat |
| 23 | ebank-bot | `GET /chat?query=...` → **200**, 3/3 questions incl. cross-service | ✅ OK |
| 24 | Telegram | `getMe` → `@zayd_ebank_tp_bot` · `deleteWebhook: true` | ✅ OK |
| 25 | Telegram | **Bot replies** to 2 live messages (customers list, Mohamed's accounts) | ✅ OK |
| 26 | Discord | JDA `Login Successful!` + `Finished Loading!` in guild GSI3A | ✅ OK |
| 27 | Discord | **Bot replies** in `#ebank-tp` (customers list) | ✅ OK |

**Known issue found & fixed during testing:** the agent initially failed with
`HTTP 401 - Incorrect API key provided: YOUR_OPE*******_KEY` (no `OPENAI_API_KEY` set), and `openai/gpt-oss-120b` on Groq intermittently hallucinated tool names
(`Tool call validation failed ... not in request.tools`). Switching the model to `qwen/qwen3.8-27b` made all calls deterministic.

---

## Screenshots

All captures live in [`docs/screenshots/`](docs/screenshots/):

| # | File | What it shows |
| :-: | :--- | :--- |
| 01 | `01-eureka-5-services.png` | Eureka dashboard with all **5 services UP** |
| 02 | `02-swagger-customer-8056.png` | Swagger UI — customer-service (`:8056`) |
| 03 | `03-swagger-ebank-8053.png` | Swagger UI — ebank-service (`:8053`) |
| 04 | `04-feign-enriched.png` | `GET :8053/accounts` — Feign-enriched customers (16/16) |
| 05 | `05-circuit-breaker-fallback.png` | Circuit breaker fallback `"Not Available"` while customer-service is **down** |
| 06 | `06-gateway-routes.png` | Gateway routes: `200` / `200` / `404` |
| 07 | `07-mcp-tools.png` | MCP `initialize` + `tools/list` — **6 tools** and their results |
| 08 | `08-chat-response.png` | `GET :8058/chat` → HTTP 200, real answer from the agent |
| 09 | `09-telegram-reply.png` | **Telegram**: user question → bot answer (live conversation) |
| 10 | `10-discord-reply.png` | **Discord**: `#ebank-tp` channel with the bot's live reply |

![Eureka — 5 services UP](docs/screenshots/01-eureka-5-services.png)
![Swagger customer-service](docs/screenshots/02-swagger-customer-8056.png)
![Swagger ebank-service](docs/screenshots/03-swagger-ebank-8053.png)
![Feign enriched accounts](docs/screenshots/04-feign-enriched.png)
![Circuit breaker fallback](docs/screenshots/05-circuit-breaker-fallback.png)
![Gateway routes](docs/screenshots/06-gateway-routes.png)
![MCP tools](docs/screenshots/07-mcp-tools.png)
![Agent /chat response](docs/screenshots/08-chat-response.png)
![Telegram bot reply](docs/screenshots/09-telegram-reply.png)
![Discord bot reply](docs/screenshots/10-discord-reply.png)
