# Verification

## Executed in the build workspace

- Java compilation to Java 17 bytecode using Java 21 (source/target 17 override because the workspace's stripped Java runtime did not include its release symbol archive). The supplied Maven project targets Java 17 in a regular JDK.
- JUnit / Spring Boot MockMvc integration suite using H2 and local cache: **7 tests passed, 0 failures, 0 errors**.
- Vite production build completed successfully.
- Executable JAR HTTP smoke test passed (health, creation, redirection, click analytics and duplicate alias protection), with an in-memory H2 database.
- Confirmed the JAR serves the React index page and compiled JavaScript/CSS assets over HTTP.

The JUnit tests cover Base62 encoding, creation and redirect, click/referrer analytics, duplicate alias rejection, concurrent alias collision, authorization, invalid URLs, expired/unknown links and local rate limiting.

## Not verified here

Docker, PostgreSQL and Redis services were not available in the build workspace, so the Compose stack, distributed cache and distributed rate limiting have not been executed here. A browser executable was unavailable for the visual browser test; the React compilation was verified but a manual visual check is recommended. No throughput or latency claims have been measured.

## Reproduce

From backend: `mvn test`. From frontend: `npm ci && npm run build`. Start the demo or full Docker stack and run `python scripts/smoke-test.py` from the project root to test real HTTP requests. Open the dashboard in a browser and follow the walkthrough in README.
