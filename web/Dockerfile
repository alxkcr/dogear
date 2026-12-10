# syntax=docker/dockerfile:1

FROM node:26-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
COPY web/package.json web/
COPY packages/api-client/package.json packages/api-client/
COPY packages/design-tokens/package.json packages/design-tokens/
RUN --mount=type=cache,target=/root/.npm npm ci --workspace web --include-workspace-root=false
COPY packages packages
COPY web web
RUN npm run build --workspace web

FROM node:26-alpine
WORKDIR /app
COPY --from=build --chown=node:node /workspace/web/dist ./dist
USER node
ENV HOST=0.0.0.0 PORT=4321 NODE_ENV=production
EXPOSE 4321
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=5 \
    CMD wget -qO- http://127.0.0.1:4321/favicon.svg > /dev/null || exit 1
CMD ["node", "dist/server/entry.mjs"]
