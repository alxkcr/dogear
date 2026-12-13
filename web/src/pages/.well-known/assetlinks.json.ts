import type { APIRoute } from "astro";
import { assetLinks, associationFile } from "../../lib/appLinks";

export const GET: APIRoute = () => associationFile(assetLinks());
