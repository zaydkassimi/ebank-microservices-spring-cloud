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
