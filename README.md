# realtime-virtual-tabletop

A real-time virtual tabletop for playing tabletop RPGs over the internet, built end-to-end from database to 3D map. The full build is documented as a multi-part guide; this repo is the tested reference implementation.

## Why this exists

Existing VTTs are closed-source subscription products. Building one from scratch was the fastest way to learn how real-time state synchronization, permissioned multiplayer, and a polyglot service architecture actually work.

## Architecture

Three services, one compose file:

- **server/** — Java 25 / Spring Boot 4 API. Domain packages per bounded context: `account`, `campaign`, `scene`, `table`, `asset`, `dice`. WebSocket (STOMP) broadcasts ordered state to every connected session; server-side validation on every mutation; GM-only endpoints for table-control tooling (token hit points / conditions).
- **worker/** — Python FastAPI sidecar for image processing (upload normalization, WebP transcoding). Private network only — never exposed to the internet.
- **client/** — React 19 + TypeScript + three.js (react-three-fiber) for the 3D battle map, Mantine for UI, STOMP client for live updates.

Postgres for persistence; Docker Compose for dev and prod. Live deployment: Proxmox VM behind a Caddy reverse proxy on a public DuckDNS domain.

## Skills demonstrated

- Full-stack ownership: schema design, REST + WebSocket APIs, real-time client rendering
- Java/Spring: JPA/Hibernate, Spring Security, messaging with STOMP, 22-test suite on embedded Postgres
- Python/FastAPI: focused microservice with image pipeline, pytest coverage
- TypeScript/React: react-three-fiber 3D scene, race-condition-safe state sync
- DevOps: multi-service Docker Compose deployment behind a reverse proxy

## Lessons learned

- Client state should update only from ordered server broadcasts, never from its own request responses — this fixed a real stale-grid race
- Spring's broadcast-to-user semantics silently dropped messages across sessions; explicit `broadcast = false` on errors fixed it
- E2E browser tests (Playwright, two real users) caught sync bugs no unit test could see

## Running it

See each service's README; `docker compose up` brings the whole stack up locally.
