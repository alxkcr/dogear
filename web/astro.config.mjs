import node from "@astrojs/node";
import { defineConfig } from "astro/config";

export default defineConfig({
  site: "https://usedogear.com",
  output: "server",
  adapter: node({ mode: "standalone" }),
  trailingSlash: "ignore",
  security: { checkOrigin: true },
  vite: {
    ssr: { noExternal: true },
  },
});
