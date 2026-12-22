# HTTP API

The examples use the backend directly on port 8080. The frontend also proxies /api and /r. Authentication for management operations uses the `X-Admin-Key` header (default `local-dev-key` in demo mode).

| Method | Route | Auth | Successful response |
| --- | --- | --- | --- |
| GET | /api/health | None | 200, process liveness |
| POST | /api/links | Admin | 201, created link |
| GET | /api/dashboard?page=0&size=12&days=7 | Admin | 200, totals, links, analytics |
| GET | /api/links/{code}/analytics?days=7 | Admin | 200, link-specific analytics |
| GET | /r/{code} | None | 302 temporary redirect |

## Create a link

```bash
curl -X POST http://localhost:8080/api/links \
  -H "X-Admin-Key: local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"destination":"https://example.org/","alias":"my-demo"}'
```

Alias and expiresAt are optional; omit rather than send an empty alias. expiresAt accepts a future ISO 8601 instant such as `2035-01-01T12:00:00Z`. Example response:

```json
{
  "code": "my-demo",
  "destination": "https://example.org/",
  "createdAt": "2026-12-22T10:30:00Z",
  "expiresAt": null,
  "clicks": 0
}
```

Create a generated code by omitting alias. Each redirect is counted, including repeats and automation; this is not a unique-person counter. No full referrer URL is stored; only a normalized hostname or "Direct / unknown".

## Redirect without following the destination

```bash
curl -i -H "Referer: https://example.net/some-page" http://localhost:8080/r/my-demo
```

Expected: `302 Found`, `Location: https://example.org/`, `Cache-Control: no-store`.

## Dashboard and link analytics

```bash
curl -H "X-Admin-Key: local-dev-key" "http://localhost:8080/api/dashboard?page=0&size=12&days=7"
curl -H "X-Admin-Key: local-dev-key" "http://localhost:8080/api/links/my-demo/analytics?days=7"
```

Dashboard response keys: totalLinks, totalClicks, todayClicks, links (array of link objects), analytics (object). Analytics keys: totalClicks (all time), daily (array of {day, clicks}, including zero-count days), referrers (up to eight {host, clicks} for the selected date window). All days are UTC. Pagination uses zero-based page, 1–100 size; days is 1–30.

## Errors

- 400: invalid destination, alias, expiry or pagination.
- 401: missing/incorrect admin key.
- 404: unknown code.
- 409: custom alias already taken.
- 410: expired link.
- 429: creation quota exceeded; Retry-After is conservatively set to 60 seconds.
- 503: generated-code retries exhausted.

Application validation/authorization errors return JSON with a message field. Malformed HTTP bodies and other framework errors can use Spring Boot's default error format.

## Configuration variables

| Variable | Local default |
| --- | --- |
| PORT | 8080 |
| BIND_ADDRESS | 127.0.0.1 |
| ADMIN_KEY | local-dev-key |
| DB_URL | jdbc:h2:file:./data/linkpulse |
| DB_USER | sa |
| DB_PASSWORD | empty |
| REDIS_ENABLED | false |
| REDIS_HOST | localhost |
| REDIS_PORT | 6379 |
| CREATE_PER_MINUTE | 60 |

Docker Compose supplies PostgreSQL and Redis settings automatically. The health endpoint reports process liveness only, not database readiness.
