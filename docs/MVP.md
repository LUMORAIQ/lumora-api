# LUMORA MVP v0.1

## Objective

Develop a professional SaaS platform that demonstrates Full Stack development skills using Java, Spring Boot and Angular, focused on transforming business data into actionable insights.

## Target User

Business managers and executives who need to monitor business performance and make data-driven decisions.

## Functional Modules

- Authentication
- Companies
- Stores
- Products
- Inventory
- Sales
- Executive Dashboard
- KPI Management

## Core Features

- User login
- Dashboard with KPIs
- Interactive charts
- Inventory management
- Sales management
- CSV data import
- Responsive interface
- REST API documentation with OpenAPI / Swagger

## Technical Stack

- Java 21
- Spring Boot
- Angular 22
- PostgreSQL
- Spring Security
- JPA / Hibernate
- Docker
- OpenAPI / Swagger
- JUnit
- Mockito
- Maven
- Git

## Out of Scope (Future Versions)

- Artificial Intelligence
- Microservices
- Kafka
- Python ETL
- Cloud deployment
- Production-grade CI/CD and hosting (basic CI is included)
- Notifications
- Mobile application

## MVP v0.1 — merged

The full-stack implementation is merged into main in lumora-api, with Angular under frontend/. The executive summary is rule-based, not an LLM. See [AUDIT.md](AUDIT.md) for functionality, verification and operational boundaries.


## v0.2 copilot extension

The [LUMUS module](LUMUS.md) adds an executive workspace, rules-based responses, saved per-account preferences and an optional loopback-only model adapter. The v0.1 scope above is historical.

## v0.3 executive workspace refinement

- Bounded private LUMUS memory: add, edit and delete up to 20 explicit directives per account.
- Temporary conversation, local-only dictation and device voice playback where supported.
- Four configurable analytics quadrants, chart choices, ordering, local per-account layout and offline demo-location map.
- Fresh real application screenshots and portfolio gallery.
