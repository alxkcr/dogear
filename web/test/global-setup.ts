import { execFileSync } from "node:child_process";

export default function buildSite() {
  if (process.env.WEB_TEST_SKIP_BUILD === "true") {
    return;
  }
  execFileSync("npx", ["astro", "build", "--silent"], { stdio: "inherit" });
}
