# HMS backend and web

The client backend (Java 21, Spring Boot, PostgreSQL) with the web app in [`../web`](../web) (React, TypeScript).

## Run it

You need JDK 21, Node 22 or newer, and Docker Desktop. On Windows use `mvnw.cmd` instead of `./mvnw`.

```bash
cd backend
docker compose up -d        # the database
./mvnw spring-boot:run      # the backend, on port 8080
```

```bash
cd web                      # in a second terminal
npm install
npm run dev                 # open http://localhost:5173
```

No email is sent locally. The confirmation code appears in the backend's terminal, after `Kodi i konfirmimit`.

Without Docker, install PostgreSQL 16 or newer and run `psql -U postgres -f baza/rolet.sql` once.

## Tests

```bash
cd backend && ./mvnw test   # starts its own PostgreSQL, no Docker needed
cd web && npm test
```

`IsolationTest` checks that no business can reach another's data. It must pass before every release.

## How it is put together

- Tables are in `src/main/resources/db/migration`, with Albanian names from the plan.
- Every read or write of a business's data goes through `Tenant`. It checks the person's role, then tells
  PostgreSQL which business the transaction is for. Row level security hides all the others.
- Money is a whole number: cents for EUR, lek for ALL.
- The browser makes the ids, so sending a request twice does not add a row twice.
- Business types, their modules and their first steps are data, in `V1__llogaria_dhe_shabllonet.sql`.
  A type can sign up when `lloji_biznesit.i_hapur` is true.

## Settings for production

| Variable | What it is |
| --- | --- |
| `HMS_DB_URL` | `jdbc:postgresql://...` |
| `HMS_DB_APP_PASSWORD`, `HMS_DB_OWNER_PASSWORD` | Passwords of `hms_app` and `hms_pronar` |
| `HMS_SMTP_HOST`, `HMS_SMTP_PORT`, `HMS_SMTP_USER`, `HMS_SMTP_PASSWORD`, `HMS_MAIL_FROM` | Outgoing mail |
| `HMS_PRODUCT_NAME` | Defaults to `HMS` |
| `HMS_TRIAL_DAYS` | Defaults to 14 |

Serve `web/dist` and `/api` from the same HTTPS address.
