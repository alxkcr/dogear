# API contract

`openapi.json` at the repository root is the contract between the API and the JavaScript clients ([ADR 0015](adr/0015-monorepo.md)). The server checks that it still describes the live API, and `packages/api-client` generates its TypeScript types from it, so a breaking API change shows up as a diff in the same pull request.

## How it is checked

| Check | Fails when | Where |
|---|---|---|
| `OpenApiContractApiTest` | The live spec at `/v3/api-docs` differs from `openapi.json`. The failure prints a unified diff. | `./mvnw verify` in `server/` |
| `check:generated` | `packages/api-client/src/schema.ts` was not regenerated after `openapi.json` changed | `api-client` job in CI |

The committed file is normalized: keys are sorted and the generated `servers` entry is dropped, because it holds the random test port. Test-only endpoints are hidden from the spec.

## Changing the API

After a deliberate API change, regenerate both files and commit them with the change:

```sh
cd server && ./mvnw test -Dtest=OpenApiContractApiTest -Ddogear.openapi.update=true
cd .. && npm run generate
```

The first command needs Java 25 and Docker, the second Node from `.nvmrc` and `npm ci` at the root.

## Using the client

The npm workspaces live in the root `package.json`: `mobile`, `web` and the shared `packages/*`. `@dogear/api-client` wraps [`openapi-fetch`](https://openapi-ts.dev/openapi-fetch/) with the generated types:

```ts
import { createDogearClient } from "@dogear/api-client";

const api = createDogearClient({
  baseUrl: "https://api.usedogear.com",
  accessToken: () => tokens.access,
});

const { data, error } = await api.GET("/api/v1/books/{id}", { params: { path: { id } } });
```

- `baseUrl` is the API origin; paths already start with `/api/v1`.
- `accessToken` is called before each request and its result is sent as `Authorization: Bearer …`. It is skipped for `/api/v1/auth/*`, which never take an access token: the API rejects an expired token with 401 even on public endpoints, so sending one there would break refresh.
- Further behavior, such as refreshing on 401, plugs in with `api.use(middleware)`.
