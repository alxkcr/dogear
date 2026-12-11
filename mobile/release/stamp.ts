/// <reference types="node" />
import { readFileSync, writeFileSync } from "node:fs";
import { type Release, releaseFromTag } from "./version.ts";

function releaseOrExit(tag: string | undefined): Release {
  if (!tag) {
    console.error("Usage: node mobile/release/stamp.ts mobile-v1.2.3");
    process.exit(2);
  }
  try {
    return releaseFromTag(tag);
  } catch (error) {
    console.error((error as Error).message);
    process.exit(1);
  }
}

const release = releaseOrExit(process.argv[2]);

const packageJson = new URL("../package.json", import.meta.url);
const manifest = JSON.parse(readFileSync(packageJson, "utf8"));
writeFileSync(packageJson, `${JSON.stringify({ ...manifest, version: release.version }, null, 2)}\n`);

console.log(`version=${release.version}`);
console.log(`build-number=${release.buildNumber}`);
