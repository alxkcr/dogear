# Dogear API

The Dogear API: Java 25, Spring Boot 4.2, modular monolith. Run every command from this folder.

## Local stack

Requires Docker with Compose v2 and about 4 GB of memory for containers. Java is not needed.

```sh
docker compose up -d --build --wait   # build the image, start everything, wait until healthy
docker compose down                   # stop, keep data
docker compose down -v                # stop and delete all data volumes
```

Swagger UI runs at http://localhost:8080/swagger-ui/index.html and Mailpit at http://localhost:8025. Services, credentials and first requests: [local setup](../docs/local-setup.md).

## Build and test

Requires Java 25 and Docker; the tests start their own containers with Testcontainers.

```sh
./mvnw verify                       # build, unit and API tests, coverage report in target/site/jacoco/
./mvnw spring-boot:test-run         # run the API against a throwaway Postgres, without Compose
```

The build fails when the live OpenAPI spec differs from the committed `../openapi.json`. After a deliberate API change, regenerate it with `./mvnw test -Dtest=OpenApiContractApiTest -Ddogear.openapi.update=true`, then `npm run generate` at the root: [API contract](../docs/api-contract.md).

## Layout

| Path | What |
|---|---|
| `src/` | Application code and tests, one package per module |
| `compose.yaml`, `Dockerfile` | Local stack and the app image |
| `docker/` | Custom images, such as Elasticsearch with the phonetic plugin |
| `deploy/` | Production setup files, such as the Vault AppRole |
| `scripts/` | Vault seed for Compose and the Open Library fixture generator |

Feature guides and runbooks live in [`docs/`](../docs/README.md), architecture decisions in [`docs/adr/`](../docs/adr/README.md).
