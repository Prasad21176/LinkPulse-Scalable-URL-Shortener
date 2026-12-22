# Design and engineering notes

## Problem

Build a short-link service with reliable identifier allocation, fast repeat destination lookups and meaningful click analytics. This is intentionally an engineering-focused SDE internship portfolio project.

## Data model

| Table | Columns | Indexes |
| --- | --- | --- |
| short_links | code (PK), destination, created_at, expires_at | PK, created_at |
| click_events | id (PK), link_code, event_day, referrer | PK, (link_code,event_day), event_day |

Links are immutable after creation. Expired links remain stored for historical analytics. No deletion endpoint is provided. Individual clicks are tracked at UTC-day resolution; there is no IP, full referrer path, geolocation or user-agent collection. The referrer hostname can be supplied or forged by a client; counts are approximate measures of origin, not identity. Clicks are stored without a physical foreign key because link codes are immutable and never removed by the app; production schema migrations should add a foreign key and explicit retention policy.

## Request flows

### Create

Authenticate the single administrator, enforce the global application creation quota, validate the URL/expiry, choose a generated Base62 code or requested alias, and insert it in a transaction. Database primary-key uniqueness is the authoritative collision detector. The service retries generated-code conflicts, rejects duplicate custom aliases with 409, and warms the cache only after successful persistence.

### Redirect

Validate code format. Redis is the first destination cache if enabled, followed by a bounded local LRU fallback and database lookup. Recheck expiry independently of the cached value. Persist one click event and respond with 302 and Cache-Control: no-store. Since destinations are immutable, cache invalidation is not needed except TTL/expiry. Failed click writes currently fail the redirect: this keeps analytics consistent with successful application processing but trades away availability.

### Analytics

Aggregate SQL counts by link and UTC date, zero-fill the missing date buckets, and query the top eight referrer hosts. The dashboard displays paginated links and polls every five seconds. Each poll issues several read queries; independent queries may observe slightly different snapshots during concurrent writes. It is not a strict real-time streaming solution.

## DSA and complexity

- Base62 converts nonnegative integers using repeated division and modulo operations (O(log base 62 n), with seven digits in the generated codes).
- Random 7-character code space: 62^7 = 3,521,614,606,208 possibilities. Randomness alone does not guarantee uniqueness; the PK does.
- Cache lookup: expected O(1) key lookup, bounded local LRU of 2,000 entries; Redis is shared across instances. Cache TTL is the shorter of ten minutes and time remaining to expiry.
- Database indexes accelerate link lookup and date aggregation. Actual query latency depends on cardinality, database execution plan, and hardware.
- Fixed-window rate limiting: O(1) counter storage per active minute; Redis Lua makes increment + initial TTL atomic. The local fallback counts requests per JVM rather than globally. Fixed windows allow boundary bursts.

## Security, reliability and scalability scope

The management API uses a single shared administrator key compared in constant time. Replace local demo credentials; use TLS, strong authentication/authorization, tenant isolation, audit logs, and rotate keys before any public deployment. Shorteners can be abused for deceptive links: require abuse reporting, destination reputation controls, and explicit link previews or interstitials as appropriate. URL syntax validation is not content safety validation. The backend does not fetch the destination URL, so it does not implement any URL preview or SSRF-prone server-side fetch.

The local demo does not provide infrastructure DDoS/redirect rate controls, distributed click deduplication, queues, database migrations, database backups, production observability, data retention/erasure automation, or verified high-scale capacity. The schema is initialized by Hibernate's update mode for convenience. For production switch to Flyway/Liquibase migrations and validate schema; run Redis/PostgreSQL on private authenticated networks; design a load-balancer and deployment strategy; and benchmark under representative concurrent load.

### Future improvements

1. Publish click events asynchronously via a durable queue; idempotent consumers aggregate them into daily counters.
2. Use a load balancer with multiple API replicas and shared Redis/PostgreSQL; verify failover under load.
3. Add configurable abuse controls, per-tenant quotas, authenticated link ownership, and explicit deactivation.
4. Introduce retention/partitioning for analytics data, rollups, monitoring and automated backups.
5. Load-test with a defined workload (e.g., cache-hit and cache-miss redirect latency, p50/p95/p99, throughput and error rate). Report only measured data along with environment and test parameters.

## Testing strategy

The JUnit suite covers Base62 boundaries, link creation and redirection, analytics, authorization, invalid URLs, unknown and expired links, duplicate alias protection including concurrent requests, and local rate limiting. It uses H2 and the in-memory cache. PostgreSQL and Redis are included in Compose, but production-profile integration and distributed load tests should be run separately.
