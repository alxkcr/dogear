# Dogear

An open-source REST API for tracking what you read, finding books, writing reviews and getting recommendations based on what you actually enjoyed. The catalog is seeded from [Open Library](https://openlibrary.org).

## Stack

Java 25 · Spring Boot 4.2 · Spring Modulith · PostgreSQL + Flyway · Elasticsearch · Spring Security · HashiCorp Vault · Cloudflare R2 · Testcontainers · RestAssured · Docker Compose · GitHub Actions

## Quick start

Requires Java 25 and Docker.

```sh
./mvnw spring-boot:test-run
```

This starts the API on `http://localhost:8080` with a throwaway PostgreSQL container. Open `http://localhost:8080/swagger-ui/index.html` to try the API.

Run the tests with `./mvnw verify`.

For the full local stack (Postgres, Elasticsearch, S3, Mailpit and Vault), run `docker compose up -d --build --wait`. See [`docs/local-setup.md`](docs/local-setup.md).

## Docs

Architecture decisions live in [`docs/adr/`](docs/adr/README.md).

## License

[Apache-2.0](LICENSE)
