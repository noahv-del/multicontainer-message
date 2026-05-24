# Multi-Container application - Infrastructure 3

**Student:** Noah van Leemput - ACS201

**Domain:** https://multiappnv2.duckdns.org

## Architecture
![Untitled Diagram.drawio.png](Untitled%20Diagram.drawio.png)

### TLS Certificates

All certificate material is generated automatically, no pre-existing key files are required in the project directory.

- **Let's Encrypt (external):** Caddy obtains a certificate for `multiappnv2.duckdns.org` at startup via DuckDNS DNS-01 challenge.
- **Internal TLS:** Caddy to Spring Boot uses a self-signed PKCS12 keystore generated during the Docker build via `keytool`. Caddy skips verification for this internal hop.

## Deviations from Class

- Reverse proxy: Caddy instead of Nginx 
- Client tool: Caddy ACME instead of Certbot.

## Bonus Features

| Bonus                            | Implementation |
|----------------------------------|----------------|
| Markdown documentation           | This file |
| Small image sizes (FROM scratch) | Caddy uses `scratch` final stage |
| Non-relational persistence       | Redis for visit counter alongside PostgreSQL |
| Internal TLS (RP to containers)  | Caddy proxies to Spring Boot via HTTPS with self-signed cert |

## Components

| Component | Image | Role | Origin                                                             |
|-----------|-------|------|--------------------------------------------------------------------|
| **nv-caddy-1** | Custom (Dockerfile.caddy) | Reverse proxy with SSL termination | Built from `caddy:builder` + DuckDNS module: `scratch` final stage |
| **nv-api-1** | Custom (Dockerfile) | Spring Boot web app with JPA + Redis + Thymeleaf | Self-developed (multi-stage build)                                 |
| **nv-db-1** | `postgres:16-alpine` | PostgreSQL database | Docker Hub                                                         |
| **nv-redis-1** | `redis:7-alpine` | Redis in-memory cache (visit counter) | Docker Hub                                                         |
| **nv-httpbin-1** | `mccutchen/go-httpbin` | HTTP request testing service (existing app) | Docker Hub                                                         |

### Naming Convention

All Docker objects (containers, networks, volumes) use the prefix `nv-` (Noah Van Leemput).

## Setup

### 1. Prerequisites

- Docker Engine with Compose

### 2. Run

```bash
docker compose up -d --build
```


### 3. Access

On first startup, Caddy needs ~30 seconds to obtain a Let's Encrypt certificate via DuckDNS DNS-01 challenge. Wait before accessing.

Open https://multiappnv2.duckdns.org in your browser:

- `/` — landing page (Bootstrap HTML)
- `/api/health` — health check (Bootstrap HTML)
- `/api/messages` — post and view messages (Bootstrap HTML)
- `/api/visits` — total API requests counter (Bootstrap HTML)
- `/bin/get` — request details (JSON, from httpbin)
- `/bin/ip` — your IP address (JSON, from httpbin)

To stop and clean up all data:

```bash
docker compose down -v
```

## Endpoints

| Path | Target | Description |
|------|--------|-------------|
| `https://multiappnv2.duckdns.org/` | Caddy (static) | Landing page |
| `https://multiappnv2.duckdns.org/api/health` | Spring Boot | Health check |
| `https://multiappnv2.duckdns.org/api/messages` | Spring Boot | List and create messages (GET, POST form) |
| `https://multiappnv2.duckdns.org/api/visits` | Spring Boot + Redis | Total API requests handled (read-only counter) |
| `https://multiappnv2.duckdns.org/bin/get` | nv-httpbin-1 | Show request details (JSON) |
| `https://multiappnv2.duckdns.org/bin/ip` | nv-httpbin-1 | Show your IP address (JSON) |

## Design Choices

### Caddy as Reverse Proxy + FROM scratch

Caddy was chosen over Nginx for its automatic HTTPS and simpler configuration syntax. The image uses a multi-stage build: `caddy:builder` compiles Caddy with the DuckDNS DNS-01 module via xcaddy, then only the binary and CA certificates are copied to a `scratch` final stage. The resulting image is about 48 MB with no shell or package manager.

### httpbin as Existing Application

`nv-httpbin-1` (`mccutchen/go-httpbin`) is the existing third-party container required by the assignment. It is reused and accessible through Caddy at `/bin/*`. httpbin returns JSON responses for request inspection (`/bin/get`) and IP lookup (`/bin/ip`). No modifications were made to the httpbin image.

### Bootstrap HTML Views

Spring Boot endpoints return HTML pages styled with Bootstrap 5 (loaded from CDN). The controllers use `@Controller` with Thymeleaf templates instead of `@RestController` with JSON responses. The Spring Boot app has `server.forward-headers-strategy=framework` so that redirects use the external domain name rather than the internal Docker hostname.

### Internal SSL/TLS

A self-signed PKCS12 keystore is generated during the Docker build with `keytool -genkeypair`. Spring Boot serves HTTPS on port 8443. Caddy proxies to the API using `https://nv-api-1:8443` with `tls_insecure_skip_verify` since the cert is self-signed for internal use only.

### Redis for Non-relational Persistence

Redis 7 Alpine provides in-memory key-value storage alongside PostgreSQL. A servlet filter increments a Redis counter on every API request. The `/api/visits` endpoint reads and displays this counter.

### Multi-stage Build

The Spring Boot Dockerfile has two stages. Stage 1 (builder) uses `gradle:8.5-jdk21` to compile the JAR and generate the TLS keystore. Stage 2 (runtime) uses `eclipse-temurin:21-jre-alpine` and runs the JAR as a non-root user.

The Caddy Dockerfile also uses multiple stages: `caddy:builder` compiles the binary with the DuckDNS module, then only the binary and CA certificates are copied to a `scratch` final stage.

### Network Isolation

Two bridge networks separate external-facing and internal traffic:
- **nv-net-frontend-1**: Caddy connects here. Ports 80/443 are published to the host.
- **nv-net-backend-1**: All backend containers (API, DB, Redis, httpbin) connect here. None expose ports to the host; they are only reachable through Caddy.

### Database

PostgreSQL 16 Alpine stores messages via JPA/Hibernate with `ddl-auto=update`. Redis stores the visit counter as a non-relational complement.

## Testing

The project was tested by running `docker compose up -d --build` and verifying each endpoint:

| Endpoint | Expected | Result |
|---|---|---|
| `https://multiappnv2.duckdns.org/` | 200, Bootstrap HTML | Pass |
| `https://multiappnv2.duckdns.org/api/health` | 200, Bootstrap HTML | Pass |
| `https://multiappnv2.duckdns.org/api/messages` | GET 200, POST 200 (HTMX) / 302 (no JS) | Pass |
| `https://multiappnv2.duckdns.org/api/visits` | 200, counter increments with each API request | Pass |
| `https://multiappnv2.duckdns.org/bin/get` | 200, JSON request details | Pass |
| `https://multiappnv2.duckdns.org/bin/ip` | 200, JSON IP address | Pass |

SSL certificate is verified via `openssl s_client` to confirm LE issueing, correct CN, and valid SAN. Internal TLS between Caddy and the API is verified by connecting directly to `nv-api-1:8443` from within the backend network.

## Troubleshooting

`SSL error:` Clear HSTS for the domain in Chrome:

Go to chrome://net-internals/#hsts, type multiappnv2.duckdns.org in "Delete domain security policies" and click Delete.


Restart Caddy so it loads the cert it already fetched:
```bash
docker compose restart nv-caddy-1
```

