# LinkPulse — Scalable URL Shortener with Real-Time Analytics

A portfolio-ready software engineering project built around Java, Spring Boot, PostgreSQL, Redis and React. LinkPulse creates short links, redirects visitors, and records link-specific click activity. The dashboard refreshes committed analytics every five seconds.

## Quick start (Windows, easiest)

Install Java 17 or 21, extract the ZIP, open the `LinkPulse` folder and double-click `run-demo.bat`. Wait for Spring Boot to start, then open **http://localhost:8080**. Dashboard key: **local-dev-key**. Press Ctrl+C in the terminal to stop.

The included executable JAR bundles both the backend and compiled React UI. It runs locally with the H2 database and in-memory cache. You do not need Maven, npm, PostgreSQL or Redis just to try the demo. On macOS/Linux, use `./run-demo.sh`; alternatively, from this folder run:

```bash
java -jar demo/linkpulse-1.0.0.jar
```

For development or the full PostgreSQL and Redis configuration, use one of the options below.

## Option A: Docker Compose (full stack)

Install **Docker Desktop** and start it. Extract this project, open the `LinkPulse` folder in VS Code, and run in the terminal:

```bash
docker compose up --build -d
docker compose logs -f backend
```

Wait until Spring Boot reports that it has started (Ctrl+C exits the logs, not the containers). Then open **http://localhost:3000** in a browser. The local dashboard key is **local-dev-key**. The API is at http://localhost:8080/api/health. No manual PostgreSQL or Redis installation is needed.

To stop the project:

```bash
docker compose down
```

PostgreSQL data remains in the named volume; `docker compose down -v` intentionally deletes that data.

### Configuration

The default credentials and local-only ports are intended for a demonstration on your laptop, not public hosting. To customize, copy `.env.example` to `.env` and change `ADMIN_KEY` and `POSTGRES_PASSWORD` **before the first Docker startup**. Use a long random key. If reconnecting to an existing database volume, its stored password must match the configuration. Enter the new key using **Change access key** in the dashboard. Do not commit `.env`.

## Option B: run without Docker or a database server

Install JDK 17 or 21, Apache Maven 3.9+, and Node.js 20.19+ or 22+. A first-time build requires internet access for Maven/npm dependencies.

In VS Code open two terminals:

**Terminal 1 – Java backend**

```bash
cd backend
mvn spring-boot:run
```

This uses a local H2 database file (under backend/data) and a bounded in-memory LRU cache; no Redis server is needed.

**Terminal 2 – React dashboard**

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. Key: `local-dev-key`.

Use `mvn test` in backend to execute the JUnit integration tests and `npm run build` in frontend to build the production UI. Rebuild the bundled demo JAR after source changes by running `npm ci && npm run build` from frontend, then `mvn -Pbundled-ui clean package` from backend. Copy backend/target/linkpulse-1.0.0.jar into demo. Use Docker Compose to exercise the PostgreSQL/Redis configuration. The plain Java/H2 profile is for learning, not load scaling.

## Demo walkthrough

1. Paste `https://example.org/docs` into the destination field and create a short link. Optionally supply a unique custom alias (3–32 ASCII letters, numbers, underscores or hyphens) and a future expiry date.
2. Copy the generated address and open it in another browser tab; the backend sends a temporary HTTP 302 redirect to the destination.
3. Wait up to five seconds. The click count, daily activity chart and link table should update.
4. Click **Stats** on a link to see its individual activity and referrer hosts.
5. Try creating a duplicate alias, an invalid URL or an expired link. The API returns an appropriate error instead of replacing or redirecting it.

Short URLs use the origin of the dashboard that created them. In a Docker demo they look like `http://localhost:3000/r/abc1234`; localhost URLs are accessible only from your own machine.

## Implemented features

- SecureRandom-generated seven-character Base62 identifiers (0–9, A–Z, a–z) with primary-key uniqueness and collision retry.
- Custom alias creation, with concurrent duplicate requests safely rejected (HTTP 409).
- Validation of HTTP/HTTPS destination URLs, optional expiration, and unknown/expired link handling (404/410).
- PostgreSQL persistence and database indexes; H2 file storage for simple local development.
- Redis cache of immutable redirect destinations, with bounded local LRU fallback and expiration-aware TTL.
- Configurable fixed-window link-creation rate limiter, using an atomic Redis Lua operation when enabled and a local fallback otherwise (HTTP 429).
- Click event recording and server-side aggregates (all-time clicks; UTC daily clicks; top referrer hostnames).
- React dashboard with pagination, page-local filtering, per-link analytics, automatic five-second refresh and copy-link actions.
- Admin-key protection on create and analytics endpoints; public redirect endpoint.
- Docker Compose services and automated test source.

## Architecture

```text
Browser / client
      |
React dashboard (Vite or Nginx)
      |   /api/...                      /r/{code}
      +------------> Spring Boot REST API <------+
                        |                        |
                    Link service           Click tracking
                    /       \                   |
              Redis cache   PostgreSQL <-------+
                 |           short_links
              fallback       click_events
              local LRU
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for design details, limitations and scaling improvements, [docs/API.md](docs/API.md) for API examples, and [docs/RESUME.md](docs/RESUME.md) for project presentation and interview preparation.

## Project layout

```text
LinkPulse/
├── backend/             Spring Boot, JPA, entities, REST API, tests
├── frontend/            React/Vite dashboard, Nginx config
├── docs/                API, architecture, resume and interview notes
├── scripts/             HTTP smoke-test script
├── demo/                Executable JAR with bundled React UI
├── run-demo.bat         Windows quick launcher
├── run-demo.sh          macOS/Linux quick launcher
├── docker-compose.yml   PostgreSQL, Redis, backend and frontend
├── .env.example         Local configuration example
└── README.md
```

## Important scope

This is a **single-admin portfolio application**, not a production multi-tenant link platform. "Real-time" means the UI polls every five seconds, not a WebSocket event stream. Caching reduces repeat destination lookups; recording clicks remains synchronous and write-bound. There is no claim of serving any particular traffic volume. See the architecture document for deployment/security work needed before publishing. Keep this project local until you understand and implement those controls. Only include features and test measurements you actually verify on your resume.
