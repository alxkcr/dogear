/// <reference types="node" />
import { existsSync, readFileSync, writeFileSync } from "node:fs";

type Manifest = { license?: string | { type?: string }; dependencies?: Record<string, string> };

const target = new URL("../src/settings/licenses.json", import.meta.url);
const roots = [new URL("../node_modules/", import.meta.url), new URL("../../node_modules/", import.meta.url)];

function read(url: URL): Manifest {
  return JSON.parse(readFileSync(url, "utf8"));
}

function licenseOf(name: string): string {
  const manifest = roots.map((root) => new URL(`${name}/package.json`, root)).find((url) => existsSync(url));
  if (!manifest) {
    throw new Error(`${name} is not installed. Run \`npm ci\` first.`);
  }
  const { license } = read(manifest);
  const id = typeof license === "string" ? license : license?.type;
  if (!id) {
    throw new Error(`${name} declares no license.`);
  }
  return id;
}

const packages = Object.keys(read(new URL("../package.json", import.meta.url)).dependencies ?? {})
  .filter((name) => !name.startsWith("@dogear/"))
  .sort()
  .map((name) => ({ name, license: licenseOf(name) }));
const json = `${JSON.stringify(packages, null, 2)}\n`;

if (process.argv.includes("--check")) {
  if (readFileSync(target, "utf8") !== json) {
    console.error("licenses.json is out of date. Run `npm run generate --workspace @dogear/mobile`.");
    process.exit(1);
  }
} else {
  writeFileSync(target, json);
}
