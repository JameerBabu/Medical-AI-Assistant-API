# medai-assist-app

Spring Boot 3.5 / Java 21 / PostgreSQL 16 API for MedAI Assist.

## Run
Needs JDK 21, Maven, Docker (or your own PostgreSQL with db/user/password `medai`).

```bash
docker compose up -d
cp .env.example .env      # set APP_PASSWORD and at least one API key
set -a; source .env; set +a
mvn spring-boot:run
```
PowerShell: set `$env:APP_PASSWORD="..."` and `$env:ANTHROPIC_API_KEY="..."`, then `mvn spring-boot:run`.

Then start `medai-assist-web`. API keys are separate from chat subscriptions and are billed by usage.

## Patient data
- Do not enter names, IDs, phone numbers, exact birth dates or identifiable images.
- The redactor only catches emails, labelled IDs and long numbers in chat and case text. It does not catch names,
  and it does not scan uploaded files.
- Chat text, matching library excerpts and (in Cases/Paper/Poster modes) your latest 100 cases are sent to the
  selected LLM provider. Check your hospital's policy first.
- Listens on localhost only. Do not expose it without HTTPS and stronger login.

## Roadmap
1. Semantic search with pgvector (today: PostgreSQL keyword search, English).
2. OCR for scanned PDFs, image support.
3. Predictive analysis: needs a defined outcome, a few hundred or more consistently logged cases, and ethics
   approval for research use. `GET /api/cases/export` gives the CSV to start from.
