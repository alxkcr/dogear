import { readFileSync, writeFileSync } from "node:fs";
import { toCss } from "./css.ts";

const target = new URL("../tokens.css", import.meta.url);
const css = toCss();

if (process.argv.includes("--check")) {
  const committed = readFileSync(target, "utf8");
  if (committed !== css) {
    console.error("tokens.css is out of date. Run `npm run generate --workspace @dogear/design-tokens`.");
    process.exit(1);
  }
} else {
  writeFileSync(target, css);
}
