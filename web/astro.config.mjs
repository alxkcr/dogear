import node from "@astrojs/node";
import { defineConfig } from "astro/config";

const site = "https://usedogear.com";

export default defineConfig({
  site,
  output: "server",
  adapter: node({ mode: "standalone" }),
  trailingSlash: "ignore",
  security: { checkOrigin: true, allowedDomains: [{ hostname: new URL(site).hostname }] },
  vite: {
    ssr: { noExternal: true },
  },
});
