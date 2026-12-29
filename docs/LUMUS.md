# LUMUS · Executive decision copilot

LUMUS is the executive-facing assistant inside LUMORA IQ. It connects the current financial and operational indicators to the individual decision-maker's explicitly saved priorities. A CEO may ask a question in Spanish and inspect the underlying indicators, suggested actions, and the date range.

## Two modes, one interface

| Mode | What happens |
|---|---|
| Guided analysis (default) | Java evaluates the actual company-scoped dashboard data, explains sales, inventory, stores and monthly objectives, and adapts recommendations to the saved structured priorities and risk approach. No model or internet connection is necessary after the application starts. |
| Local model (optional) | An explicitly enabled loopback HTTP adapter sends bounded aggregate evidence and the executive's saved preferences to a locally installed Ollama model. The adapter returns the model response if available; otherwise it falls back to the guided analysis. |

Every answer labels the engine that produced it. The guided mode is not generative AI and does not claim to learn or predict the executive's behavior. Free-text business directives are shown as context in guided mode; they are interpreted only by the optional model. LUMUS neither writes business records nor takes decisions on behalf of the executive.

## Run with a local model (same machine as Spring Boot)

1. Install Ollama independently and download a compatible **local** model, for example `qwen2.5:3b`. This is a suggested model, not an included dependency. The model download requires network access; inference is intended to run locally.
2. Start the Ollama service on loopback. Keep the service private and do not configure cloud models, cloud inference, forwarding, or external tools. The application rejects model names containing `cloud`, but administrators must verify their local Ollama configuration and actual model location.
3. Start the Spring Boot application from a host process with the environment variables:

```powershell
$env:LUMUS_LOCAL_ENABLED="true"
$env:LUMUS_LOCAL_MODEL="qwen2.5:3b"
$env:LUMUS_LOCAL_PORT="11434"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

On Linux/macOS, export the same three variables and use `bash mvnw spring-boot:run -Dspring-boot.run.profiles=demo`. Start Angular as described in the [application README](../README.md).

The host adapter deliberately supports only `http://127.0.0.1:<port>/api/chat`, not a remote endpoint; it rejects redirects and uses a timeout and one concurrent local request. Docker loopback is the application container, not the host: use the default guided mode in Compose until a private, explicitly designed local-inference deployment is configured. No cloud API key or paid AI provider is used by LUMORA.

## Evidence and personal context

- The company is resolved from the authenticated database account. Request bodies contain the question and period, never a company ID.
- Data is drawn from the existing dashboard service: gross revenue and comparable prior period, transactions, average ticket, current stock exceptions, selected store aggregates, and monthly targets.
- Local-model context is bounded to five store aggregates, eight stock exceptions, company-level metrics, and the authenticated executive's declared preferences. No individual transactions, emails, hashes, IDs or credentials are provided.
- The user chooses their strategic priority, risk approach and up to 20 free-text directives (500 characters each, 5,000 characters in total). Preferences persist in their own user record, can be individually added, edited or deleted, and are not returned in other user lists. A legacy single directive is migrated on first save; a deleted list stays empty. They do not update company strategy for other people.
- Only the current browser view retains up to ten question/answer pairs; the last four questions may accompany the current question to the optional local model. A new conversation clears the view. Conversations are not persisted by LUMORA. External/local model service logging is controlled by its operator.
- The response provides relevant figures and rules-based next steps. Model text is advisory and may be incorrect; check numbers against the independently calculated evidence.
- No margin, costs, HR, cash balance, shrinkage or predictive inputs are currently modeled. The default engine declines unsupported questions rather than inventing answers.

## Voice and conversation

The workspace offers quick questions, a text composer, temporary conversation history, optional dictation and read-aloud. Speech recognition starts only if the browser exposes on-device processing; a Spanish offline language pack and microphone permission may be needed. Read-aloud uses a Spanish voice marked local by the device. LUMORA never falls back to cloud speech recognition or a remote voice. Support varies by browser and operating system; typing always works.

## Architecture

```mermaid
flowchart LR
  A[Angular 22 / LUMUS workspace] -->|JWT + question + date range| B[Spring Boot / LumusController]
  B --> C[Tenant-scoped DashboardService]
  B --> D[Private executive preferences]
  C --> E[(PostgreSQL / H2 demo)]
  D --> E
  C --> F[LUMUS guided analysis]
  D --> F
  F --> G{Local model enabled?}
  G -->|No / unavailable| H[Guided answer + evidence]
  G -->|Yes| I[Loopback-only Ollama adapter]
  I --> J[Local model]
  J --> H
  H --> A
```

## Verification and release limits

The default guided experience is functional with fictitious demo data. The local adapter is an implemented integration, not a mock API; its protocol must be verified with a locally installed real model on the owner's machine. The repository includes HTTP tests for tenant and per-user preference isolation, validation, unsupported-data handling, and a controlled local-server test of the adapter protocol. A live model is not bundled or required by CI. This is a portfolio feature, not a production-grade autonomous AI decision system; a real enterprise deployment requires model evaluation, privacy review, service isolation, operational controls, security testing, and monitored performance.
