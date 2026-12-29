# LUMORA · Decision Intelligence

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot)
![Angular](https://img.shields.io/badge/Angular-22-DD0031?logo=angular)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791?logo=postgresql)

LUMORA is a multi-tenant retail decision-intelligence portfolio application by **Sonia Francella Rojas Castillo**. It connects a real Angular 22 web client to a Java 21 / Spring Boot 4.1 REST API. Includes **LUMUS**, an executive copilot combining company-scoped evidence with explicitly saved decision priorities and optional local model inference. See the [project documentation](docs/README.md).

<p align="center">
  <img src="docs/media/screenshots/02-dashboard.jpg" alt="LUMORA IQ · Retail decision intelligence — actual executive dashboard" width="100%">
</p>

<p align="center">
  <a href="docs/media/README.md">Explore the application gallery</a> ·
  <a href="#run-the-local-demo-no-postgresql-required">Run the demo</a> ·
  <a href="docs/README.md">Architecture &amp; product docs</a> ·
  <a href="https://github.com/LUMORAIQ/lumora-api/actions/workflows/ci.yml">Continuous integration</a>
</p>

## Personalizable executive dashboard

Four configurable analytical quadrants: choose the indicator and its compatible visualization (area, line, columns, horizontal bars, doughnut, progress or location map), reorder the cards, and restore the original layout. Dashboard selections respect the date and store filters. The layout is remembered per account in the browser; it does not store business data. The offline map plots approximate city centres for the four supported demo locations, with sales-proportional markers; stores without a recognized location are identified as missing. It is not a street map or exact store geolocation.

[![Dashboard configuration](docs/media/screenshots/13-dashboard-personalization.jpg)](docs/media/screenshots/13-dashboard-personalization.jpg)

## LUMUS · Executive copilot

Ask about sales, stock risks, store performance, or monthly goals. LUMUS uses the authenticated company's real indicators and the decision-maker's saved strategic priority and risk approach. Responses show evidence and suggested actions, with no business operations executed automatically.

[![LUMUS executive workspace](docs/media/screenshots/10-lumus-copilot.jpg)](docs/media/screenshots/10-lumus-copilot.jpg)

- **Guided mode:** fully functional Java rules engine; no model, external API or payment required.
- **Optional local AI:** implemented Ollama loopback adapter; requires an independently installed local model. Responses are labeled by engine, with a transparent guided-mode fallback.
- **Personal context:** private strategy and risk, plus up to 20 individually editable/deletable directives (500 characters each, 5,000 total); the local model can interpret these and the last four questions. Guided mode applies structured priority and risk and displays directives. No learned executive behavior or persisted chat history.
- **Voice controls:** optional local-only dictation and Spanish device voice reading, when the browser and installed language support them. Text remains available without voice; no cloud speech fallback.

[Memory editor screenshot](docs/media/screenshots/14-lumus-memory.jpg) · [Local AI setup, architecture and limitations](docs/LUMUS.md).

## Product tour

| Executive reporting | Sales operations |
|:---:|:---:|
| [![Executive report](docs/media/screenshots/03-executive-report.jpg)](docs/media/screenshots/03-executive-report.jpg) | [![Sales workspace](docs/media/screenshots/04-sales.jpg)](docs/media/screenshots/04-sales.jpg) |
| **Inventory intelligence** | **Stock movement history** |
| [![Inventory workspace](docs/media/screenshots/05-inventory.jpg)](docs/media/screenshots/05-inventory.jpg) | [![Stock movement ledger](docs/media/screenshots/06-stock-movements.jpg)](docs/media/screenshots/06-stock-movements.jpg) |

<p align="center">
  <a href="docs/media/portfolio/06-responsive-workspace.jpg"><img src="docs/media/portfolio/06-responsive-workspace.jpg" alt="LUMORA IQ responsive desktop and mobile experience" width="80%"></a>
</p>

All application screenshots are genuine captures of the locally running project with fictional demonstration data. The separate portfolio images use the same captures in sober corporate presentation cards; they are not mockups of unimplemented features. [View all application screenshots and presentation images](docs/media/README.md).

## Run the local demo (no PostgreSQL required)

Prerequisites: JDK **21**, Node **24.15+** (24.x), npm, internet for initial dependency setup.

Open two terminals in the repository.

**Terminal 1 (API)**

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Linux/macOS:

```bash
bash mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Terminal 2 (Angular)**

```bash
cd frontend
npm ci
npm start
```

Open <http://localhost:4200>. The Angular dev server proxies API requests to port 8080. There are no separate external services or paid API calls.

Demo credentials (fictional data, explicit demo profile **only**):

| Email | Password | Access |
|---|---|---|
| demo@lumora.local | LumoraDemo2026! | Company administrator |
| manager@lumora.local | LumoraDemo2026! | Operations manager |
| viewer@lumora.local | LumoraDemo2026! | Read-only executive |
| other@lumora.local | LumoraDemo2026! | Separate tenant |

The H2 demo is reset whenever the API restarts. It contains four stores, 12 products, current stock snapshots, 60 days of synthetic sales and monthly revenue targets. The other tenant is intentionally empty.

Swagger: <http://localhost:8080/swagger-ui/index.html>. REST schema: <http://localhost:8080/v3/api-docs>. Health: <http://localhost:8080/actuator/health>. Login via /api/auth/login; authorize Swagger with the returned JWT.

## Optional single-JAR demo

Build the Angular production bundle first, then package it with the API:

```bash
cd frontend
npm ci
npm run build
cd ..
bash mvnw -Pstandalone clean package -DskipTests
java -jar target/lumora-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

Open <http://127.0.0.1:8080>. This executable contains both the Angular interface and API; the demo runs locally with H2 only. The profile binds to loopback and resets data on restart. On Windows use mvnw.cmd instead of bash mvnw.

## PostgreSQL and Docker (local)

1. Copy .env.example to .env; replace the database password and JWT secret with strong random values (JWT secret >=32 UTF-8 bytes).
2. Keep LUMORA_PROFILE=demo-postgres **only for a local fictional demonstration**.
3. Run `docker compose up --build` and open <http://localhost:4200>.
4. Data persists in the PostgreSQL volume. Stop with `docker compose down` (do not add -v unless you intend to delete data).

For IntelliJ + an existing PostgreSQL server, create a **new development database**, use a non-superuser database role, set LUMORA_DB_URL, LUMORA_DB_USER, LUMORA_DB_PASSWORD, LUMORA_JWT_SECRET as environment variables, and optionally select demo-postgres. A migration of legacy data is not automatic: see [MIGRATION.md](MIGRATION.md).

For non-demo provisioning on a new database, leave LUMORA_PROFILE empty and enable LUMORA_BOOTSTRAP=true with LUMORA_COMPANY_NAME, LUMORA_COMPANY_TAX_ID, LUMORA_ADMIN_EMAIL and a strong LUMORA_ADMIN_PASSWORD (12 characters minimum). Create one tenant per explicit launch; unset bootstrap and credentials after success. No public sign-up.

## Repository structure

```text
lumora-api/
├── src/main/java/com/lumora/
│   ├── config/       # Application configuration and demo data
│   ├── controller/   # REST endpoints, errors and SPA entry
│   ├── dto/          # API contracts
│   ├── entity/       # JPA entities
│   ├── repository/   # Persistence
│   ├── security/     # JWT and authorization
│   └── service/      # Business rules and analytics
├── src/main/resources/
├── src/test/
├── frontend/
│   └── src/app/
│       ├── core/     # API client and auth
│       ├── layout/   # Navigation and application shell
│       ├── features/ # Auth, dashboard, records, sales, targets
│       ├── app.ts
│       └── routes.ts
├── docs/            # Architecture, data model, audit, LUMUS and gallery
└── .github/workflows/
```

Product and technical documentation, architecture diagrams, data model, audit and gallery are consolidated in [docs/](docs/README.md). Generated dependencies, build output and local secrets are not versioned.

## Features
- Dashboard: date/store filters, revenue, transaction count, average ticket, low/excess stock, period-over-period comparison, store ranking, monthly revenue goal, rule-based executive summary; export CSV and printable report.
- Sales: transactional header + line item editing, server-calculated totals, CSV import (all-or-nothing, max 500 rows; each row is one transaction), export.
- Stores, suppliers, categorized products, inventory, departments, company profile and user CRUD with role-aware UI. Platform roles are read-only; company provisioning/deletion is operator-controlled.
- Inventory adjustments record opening, entry, exit and closure events, before/after quantities, reason and actor. The history is read-only and tenant-scoped; sales history remains independent from inventory snapshots.
- Tenant scoping is based on the authenticated database account, not a client-supplied company identifier. Roles ADMIN, MANAGER, VIEWER; admin user management, managers operation edits, viewers read-only.
- Responsive standalone Angular, JWT bearer interceptor, route guard, reactive forms, real API errors and pagination in the interface.
- OpenAPI/Swagger, PostgreSQL, Maven / JUnit integration tests, Vitest CSV tests, Docker Compose and CI workflow.

## Important boundaries
This is a portfolio MVP for retail decision intelligence, not a production POS or general accounting/ERP system. Monetary display is EUR; sales are gross revenue including tax (not margin), and inventory is loaded as independent snapshots, not decremented by imported historical transactions. Goals are company-level monthly revenue targets. Rule-based findings are explicitly **not generative AI**. LUMUS has an opt-in local inference adapter, not a bundled model; real model validation is required on the owner's machine. HR, shrinkage, cost/margin analysis, ETL integrations, predictive AI, production observability and cloud hosting remain future modules. Production requires TLS, migrations reviewed against actual databases, backup/restore, rate limiting, audit logging, stronger session management and security review. Do not expose demo accounts on public infrastructure.

## Tests

```bash
bash mvnw test
cd frontend
npm ci
npm test
npm run build
```

## Author

**Sonia Francella Rojas Castillo** · LUMORAIQ
From business analytics to Java full-stack engineering.
