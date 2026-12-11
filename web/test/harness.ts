import { spawn, type ChildProcess } from "node:child_process";
import { createServer, type IncomingMessage, type Server, type ServerResponse } from "node:http";
import type { AddressInfo } from "node:net";
import { fileURLToPath } from "node:url";

type Route = (request: IncomingMessage, response: ServerResponse) => void;

export interface FakeApi {
  url: string;
  requests: string[];
  respond(path: string, route: Route): void;
  respondJson(path: string, body: unknown, status?: number): void;
  reset(): void;
  close(): Promise<void>;
}

export async function startFakeApi(): Promise<FakeApi> {
  const routes = new Map<string, Route>();
  const requests: string[] = [];
  const server = createServer((request, response) => {
    const url = request.url ?? "/";
    requests.push(url);
    const route = routes.get(new URL(url, "http://fake").pathname);
    if (route) {
      route(request, response);
      return;
    }
    response.writeHead(404, { "Content-Type": "application/problem+json" });
    response.end(JSON.stringify({ status: 404, title: "Not Found" }));
  });
  const url = await listen(server);
  return {
    url,
    requests,
    respond(path, route) {
      routes.set(path, route);
    },
    respondJson(path, body, status = 200) {
      routes.set(path, (_, response) => {
        response.writeHead(status, { "Content-Type": "application/json" });
        response.end(JSON.stringify(body));
      });
    },
    reset() {
      routes.clear();
      requests.length = 0;
    },
    close: () => close(server),
  };
}

export interface Site {
  get(path: string, headers?: Record<string, string>): Promise<Response>;
  close(): Promise<void>;
}

const serverEntry = fileURLToPath(new URL("../dist/server/entry.mjs", import.meta.url));

export async function startSite(env: Record<string, string>): Promise<Site> {
  const port = await freePort();
  const child = spawn(process.execPath, [serverEntry], {
    env: { ...process.env, ...env, HOST: "127.0.0.1", PORT: String(port), ASTRO_NODE_LOGGING: "disabled" },
    stdio: ["ignore", "ignore", "inherit"],
  });
  const origin = `http://127.0.0.1:${port}`;
  await waitUntilServing(origin, child);
  return {
    get: (path, headers = {}) => fetch(origin + path, { headers, redirect: "manual" }),
    close: () => stop(child),
  };
}

async function waitUntilServing(origin: string, child: ChildProcess) {
  const deadline = Date.now() + 10_000;
  while (Date.now() < deadline) {
    if (child.exitCode !== null) {
      throw new Error(`The site exited with code ${child.exitCode}. Run "npm run build" first.`);
    }
    try {
      await fetch(origin + "/favicon.svg");
      return;
    } catch {
      await new Promise((resolve) => setTimeout(resolve, 50));
    }
  }
  child.kill();
  throw new Error(`The site did not start on ${origin}.`);
}

function stop(child: ChildProcess) {
  return new Promise<void>((resolve) => {
    if (child.exitCode !== null) {
      resolve();
      return;
    }
    child.once("exit", () => resolve());
    child.kill();
  });
}

async function freePort() {
  const server = createServer();
  const url = await listen(server);
  await close(server);
  return Number(new URL(url).port);
}

function listen(server: Server) {
  return new Promise<string>((resolve) => {
    server.listen(0, "127.0.0.1", () => {
      const { port } = server.address() as AddressInfo;
      resolve(`http://127.0.0.1:${port}`);
    });
  });
}

function close(server: Server) {
  return new Promise<void>((resolve, reject) => {
    server.closeAllConnections();
    server.close((error) => (error ? reject(error) : resolve()));
  });
}
