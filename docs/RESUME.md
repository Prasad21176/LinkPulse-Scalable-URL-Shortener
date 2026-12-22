# Resume and interview preparation

**Project name:** Scalable URL Shortener with Real-Time Analytics (LinkPulse)

**Tech stack:** Java, Spring Boot, REST APIs, PostgreSQL, Redis, React, Docker, JUnit

Once you have built, run and understood the system yourself, tailor these suggested bullets to the exact features you verified:

- Developed a URL shortening service using Base62 identifiers, database-backed uniqueness, custom aliases and expiry-aware redirects.
- Designed REST APIs integrated with PostgreSQL and Redis caching, including a fixed-window rate limiter and indexed click-event queries.
- Built a React analytics dashboard with per-link metrics and five-second refresh, containerized the stack using Docker Compose, and tested core API flows with JUnit.

Do not claim an AWS deployment, a particular latency/throughput improvement, or production traffic if you did not measure it. To strengthen the project, run a reproducible load test and record response-time percentiles, request throughput, error rate, machine specs, and cache configuration.

## Interview questions you should be ready to answer

1. Why use Base62? How do we avoid duplicate codes?
2. Why is a database primary key essential even with random identifiers?
3. How does the cache TTL handle expiration?
4. What happens when Redis goes down? What guarantees are lost?
5. Why return 302 instead of 301? Why set no-store?
6. Why does asynchronous click processing improve scalability, and what reliability challenges does it introduce?
7. How would you implement multi-user ownership, deletion and abuse prevention?
8. How can you measure a p95 latency improvement fairly?
9. What causes fixed-window rate-limit boundary bursts?
10. What tests establish correctness under concurrent alias creation?

Use the architecture notes and source code to reason through these questions rather than memorizing answers.
